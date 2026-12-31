package com.thepoo7an.unimate.domain.planning

import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.Course
import kotlinx.serialization.Serializable
import kotlin.math.ceil
import kotlin.math.max

@Serializable
data class ExamTopicItem(
    val id: String,
    val title: String,
    val isDone: Boolean = false
)

data class ExamSurvivalPlan(
    val exam: Assessment,
    val courseName: String,
    val courseUnits: Int,
    val examStartMillis: Long,
    val hoursRemaining: Int,
    val daysRemaining: Int,
    val isUrgent: Boolean,
    val isBackToBack: Boolean,
    val recommendedPomodoros: Int,
    val topics: List<ExamTopicItem>,
    val masteryFraction: Float
)

/**
 * Pure planner for Exam Cram / Survival Mode: sorts upcoming exams chronologically, flags
 * back-to-back exams (<= 36h apart), and recommends realistic daily Pomodoro blocks.
 */
object ExamSurvivalCalculator {

    private const val HOUR_MS = 3_600_000L
    private const val DAY_MS = 86_400_000L
    private const val BACK_TO_BACK_WINDOW_MS = 36L * HOUR_MS

    fun buildPlans(
        assessments: List<Assessment>,
        courses: List<Course>,
        topicsByExamId: Map<String, List<ExamTopicItem>>,
        nowMillis: Long
    ): List<ExamSurvivalPlan> {
        val courseById = courses.associateBy { it.id }

        val upcomingExams = assessments
            .filter {
                it.deletedAt == null &&
                    (it.type == AssessmentType.FINAL || it.type == AssessmentType.MIDTERM || it.type == AssessmentType.QUIZ)
            }
            .map { exam ->
                val startMillis = exam.date + (exam.startTime.coerceAtLeast(0) * 60_000L)
                exam to startMillis
            }
            .filter { (_, startMillis) -> startMillis >= nowMillis - 3L * HOUR_MS }
            .sortedBy { it.second }

        return upcomingExams.mapIndexed { index, (exam, startMillis) ->
            val diffMs = max(0L, startMillis - nowMillis)
            val hoursLeft = ceil(diffMs.toDouble() / HOUR_MS.toDouble()).toInt()
            val daysLeft = (diffMs / DAY_MS).toInt()
            val prevDelta = if (index > 0) startMillis - upcomingExams[index - 1].second else Long.MAX_VALUE
            val nextDelta = if (index < upcomingExams.lastIndex) upcomingExams[index + 1].second - startMillis else Long.MAX_VALUE
            val isBackToBack = prevDelta <= BACK_TO_BACK_WINDOW_MS || nextDelta <= BACK_TO_BACK_WINDOW_MS

            val course = courseById[exam.courseId]
            val units = course?.units ?: 2
            val topics = topicsByExamId[exam.id].orEmpty()
            val doneCount = topics.count { it.isDone }
            val mastery = if (topics.isEmpty()) 0f else (doneCount.toFloat() / topics.size.toFloat()).coerceIn(0f, 1f)
            val unfinishedFactor = if (topics.isEmpty()) 1f else (1f - mastery).coerceAtLeast(0.25f)

            // Baseline study load scaled by course credits and remaining unchecked chapters.
            val basePomodoros = (units * 4 * unfinishedFactor).toInt().coerceAtLeast(2)
            val recommended = when {
                hoursLeft <= 24 -> basePomodoros.coerceAtMost(10)
                daysLeft <= 3 -> basePomodoros.coerceAtMost(16)
                else -> basePomodoros
            }

            ExamSurvivalPlan(
                exam = exam,
                courseName = course?.name ?: exam.title,
                courseUnits = units,
                examStartMillis = startMillis,
                hoursRemaining = hoursLeft,
                daysRemaining = daysLeft,
                isUrgent = hoursLeft <= 48,
                isBackToBack = isBackToBack,
                recommendedPomodoros = recommended,
                topics = topics,
                masteryFraction = mastery
            )
        }
    }
}

data class DailyCramTask(
    val examId: String,
    val courseName: String,
    val pomodoros: Int,
    val focusTopicTitle: String?
)

data class DailyCramPlan(
    val dayOffset: Int, // 0 = today, 1 = tomorrow, ...
    val dateMillis: Long,
    val totalPomodoros: Int,
    val tasks: List<DailyCramTask>
)

/**
 * Distributes remaining Pomodoro blocks and unchecked chapters across the actual days
 * leading up to each upcoming exam, prioritizing urgent exams and keeping daily load realistic.
 */
object AutoCramScheduleBuilder {

    private const val DAY_MS = 86_400_000L

    fun buildDailySchedule(
        plans: List<ExamSurvivalPlan>,
        nowMillis: Long,
        maxDailyPomodoros: Int = 8,
        maxHorizonDays: Int = 10
    ): List<DailyCramPlan> {
        if (plans.isEmpty()) return emptyList()
        val cap = maxDailyPomodoros.coerceIn(2, 16)
        val dayBuckets = Array(maxHorizonDays) { mutableListOf<DailyCramTask>() }
        val dayLoads = IntArray(maxHorizonDays)

        val sorted = plans.sortedBy { it.examStartMillis }
        for (plan in sorted) {
            val usableDays = (plan.daysRemaining + 1).coerceIn(1, maxHorizonDays)
            val remainingTopics = plan.topics.filter { !it.isDone }.map { it.title }
            var remainingPoms = plan.recommendedPomodoros.coerceAtLeast(1)
            var topicIndex = 0

            val perDayTarget = ceil(remainingPoms.toDouble() / usableDays.toDouble()).toInt().coerceAtLeast(1)
            for (day in 0 until usableDays) {
                if (remainingPoms <= 0) break
                val availableSlot = (cap - dayLoads[day]).coerceAtLeast(0)
                val assign = when {
                    day == usableDays - 1 -> remainingPoms
                    availableSlot == 0 -> continue
                    else -> minOf(perDayTarget, availableSlot, remainingPoms)
                }
                if (assign <= 0) continue
                val topicLabel = remainingTopics.getOrNull(topicIndex)
                if (topicLabel != null) topicIndex++
                dayBuckets[day].add(
                    DailyCramTask(
                        examId = plan.exam.id,
                        courseName = plan.courseName,
                        pomodoros = assign,
                        focusTopicTitle = topicLabel
                    )
                )
                dayLoads[day] += assign
                remainingPoms -= assign
            }
        }

        return dayBuckets.mapIndexedNotNull { dayOffset, tasks ->
            if (tasks.isEmpty()) null
            else DailyCramPlan(
                dayOffset = dayOffset,
                dateMillis = nowMillis + dayOffset * DAY_MS,
                totalPomodoros = tasks.sumOf { it.pomodoros },
                tasks = tasks
            )
        }
    }
}
