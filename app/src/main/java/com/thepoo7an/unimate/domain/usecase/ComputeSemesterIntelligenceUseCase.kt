package com.thepoo7an.unimate.domain.usecase

import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.Semester
import com.thepoo7an.unimate.domain.model.StudyTask
import com.thepoo7an.unimate.domain.model.WeekType
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt

enum class TimelineItemType {
    CLASS,
    EXAM,
    TASK
}

data class ExamClusterAlert(
    val firstCourseName: String,
    val secondCourseName: String,
    val hoursBetween: Int,
    val clusteredPairCount: Int
)

data class SmartTimelineItem(
    val id: String,
    val type: TimelineItemType,
    val title: String,
    val courseName: String?,
    val sortTimestampMillis: Long,
    val minuteOfDay: Int?,
    val isToday: Boolean,
    val isOverdue: Boolean,
    val location: String? = null,
    val seatNumber: String? = null,
    val weekType: WeekType? = null,
    val taskId: String? = null
)

data class SemesterIntelligenceResult(
    val academicWeekNumber: Int? = null,
    val academicWeekParity: WeekType? = null,
    val semesterProgressFraction: Float = 0f,
    val examClusterAlert: ExamClusterAlert? = null,
    val smartTimeline: List<SmartTimelineItem> = emptyList()
)

/**
 * Pure domain intelligence engine for active semester progress, week parity (odd/even),
 * tight exam cluster warnings (<= 48h apart), and unified Smart Academic Timeline.
 */
class ComputeSemesterIntelligenceUseCase @Inject constructor() {

    fun compute(
        activeSemester: Semester?,
        allCourses: List<Course>,
        sessions: List<ClassSession>,
        assessments: List<Assessment>,
        tasks: List<StudyTask>,
        nowMillis: Long,
        todayStartMillis: Long,
        todayDayIndex: Int,
        semesterStartDayMillis: Long? = null
    ): SemesterIntelligenceResult {
        val allCourseMap = allCourses.filter { it.deletedAt == null }.associateBy { it.id }
        val activeNonDropped = if (activeSemester != null) {
            allCourses.filter {
                it.deletedAt == null &&
                    it.semesterId == activeSemester.id &&
                    it.status != CourseStatus.DROPPED
            }
        } else {
            emptyList()
        }
        val activeCourseMap = activeNonDropped.associateBy { it.id }

        val weekNumber: Int?
        val weekParity: WeekType?
        val progressFraction: Float

        if (activeSemester != null && activeSemester.deletedAt == null) {
            val effectiveStartDay = semesterStartDayMillis ?: activeSemester.startDate
            if (todayStartMillis >= effectiveStartDay) {
                val daysElapsed = ((todayStartMillis - effectiveStartDay) / DAY_MILLIS).toInt()
                val wk = (daysElapsed / 7) + 1
                weekNumber = wk
                weekParity = if (wk % 2 == 1) WeekType.ODD else WeekType.EVEN
            } else {
                weekNumber = null
                weekParity = null
            }

            val duration = activeSemester.endDate - activeSemester.startDate
            progressFraction = if (duration > 0L) {
                ((nowMillis - activeSemester.startDate).toDouble() / duration.toDouble())
                    .toFloat()
                    .coerceIn(0f, 1f)
            } else {
                0f
            }
        } else {
            weekNumber = null
            weekParity = null
            progressFraction = 0f
        }

        // Detect tight exam clusters (consecutive upcoming exams <= 48 hours apart)
        val upcomingActiveExams = assessments
            .filter { it.deletedAt == null && it.date >= todayStartMillis && activeCourseMap.containsKey(it.courseId) }
            .map { exam ->
                val timestamp = exam.date + (exam.startTime.coerceIn(0, 1439) * MINUTE_MILLIS)
                exam to timestamp
            }
            .sortedBy { it.second }

        var clusterAlert: ExamClusterAlert? = null
        var clusterPairs = 0
        for (i in 0 until upcomingActiveExams.size - 1) {
            val (firstExam, firstTs) = upcomingActiveExams[i]
            val (secondExam, secondTs) = upcomingActiveExams[i + 1]
            val diffMillis = secondTs - firstTs
            if (diffMillis in 0L..CLUSTER_THRESHOLD_MILLIS) {
                clusterPairs += 1
                if (clusterAlert == null) {
                    val firstCourse = activeCourseMap[firstExam.courseId]?.name ?: firstExam.title
                    val secondCourse = activeCourseMap[secondExam.courseId]?.name ?: secondExam.title
                    val hours = max(1, (diffMillis.toDouble() / HOUR_MILLIS.toDouble()).roundToInt())
                    clusterAlert = ExamClusterAlert(
                        firstCourseName = firstCourse,
                        secondCourseName = secondCourse,
                        hoursBetween = hours,
                        clusteredPairCount = 1
                    )
                }
            }
        }
        if (clusterAlert != null && clusterPairs > 1) {
            clusterAlert = clusterAlert.copy(clusteredPairCount = clusterPairs)
        }

        // Build unified Smart Academic Timeline (Today classes + upcoming 7-day exams + pending 7-day/overdue tasks)
        val windowEndMillis = todayStartMillis + TIMELINE_WINDOW_DAYS * DAY_MILLIS
        val tomorrowStartMillis = todayStartMillis + DAY_MILLIS
        val timelineItems = mutableListOf<SmartTimelineItem>()

        sessions
            .filter { session ->
                session.deletedAt == null &&
                    session.dayOfWeek == todayDayIndex &&
                    activeCourseMap.containsKey(session.courseId) &&
                    (weekParity == null || session.weekType == WeekType.EVERY || session.weekType == weekParity)
            }
            .forEach { session ->
                val course = activeCourseMap[session.courseId] ?: return@forEach
                val startTs = todayStartMillis + session.startTime.coerceIn(0, 1439) * MINUTE_MILLIS
                timelineItems.add(
                    SmartTimelineItem(
                        id = "class_${session.id}",
                        type = TimelineItemType.CLASS,
                        title = course.name,
                        courseName = course.name,
                        sortTimestampMillis = startTs,
                        minuteOfDay = session.startTime,
                        isToday = true,
                        isOverdue = false,
                        location = session.location.takeIf { it.isNotBlank() },
                        weekType = session.weekType
                    )
                )
            }

        upcomingActiveExams
            .filter { (_, ts) -> ts < windowEndMillis }
            .forEach { (exam, ts) ->
                val course = activeCourseMap[exam.courseId]
                timelineItems.add(
                    SmartTimelineItem(
                        id = "exam_${exam.id}",
                        type = TimelineItemType.EXAM,
                        title = exam.title,
                        courseName = course?.name,
                        sortTimestampMillis = ts,
                        minuteOfDay = exam.startTime,
                        isToday = exam.date in todayStartMillis until tomorrowStartMillis,
                        isOverdue = ts < nowMillis,
                        location = exam.location.takeIf { it.isNotBlank() },
                        seatNumber = exam.seatNumber.takeIf { it.isNotBlank() }
                    )
                )
            }

        tasks
            .filter { task ->
                task.deletedAt == null &&
                    !task.isDone &&
                    task.deadline != null &&
                    task.deadline < windowEndMillis
            }
            .forEach { task ->
                val deadline = task.deadline ?: return@forEach
                val course = task.courseId?.let { allCourseMap[it] }
                timelineItems.add(
                    SmartTimelineItem(
                        id = "task_${task.id}",
                        type = TimelineItemType.TASK,
                        title = task.title,
                        courseName = course?.name,
                        sortTimestampMillis = deadline,
                        minuteOfDay = null,
                        isToday = deadline in todayStartMillis until tomorrowStartMillis,
                        isOverdue = deadline < nowMillis,
                        taskId = task.id
                    )
                )
            }

        val sortedTimeline = timelineItems
            .sortedBy { it.sortTimestampMillis }
            .take(6)

        return SemesterIntelligenceResult(
            academicWeekNumber = weekNumber,
            academicWeekParity = weekParity,
            semesterProgressFraction = progressFraction,
            examClusterAlert = clusterAlert,
            smartTimeline = sortedTimeline
        )
    }

    companion object {
        private const val MINUTE_MILLIS = 60_000L
        private const val HOUR_MILLIS = 60L * MINUTE_MILLIS
        const val DAY_MILLIS = 24L * HOUR_MILLIS
        private const val CLUSTER_THRESHOLD_MILLIS = 48L * HOUR_MILLIS
        private const val TIMELINE_WINDOW_DAYS = 7L
    }
}
