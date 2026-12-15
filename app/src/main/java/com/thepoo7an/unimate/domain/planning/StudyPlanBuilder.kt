package com.thepoo7an.unimate.domain.planning

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.max

data class PlanExam(val id: String, val courseId: String, val dateMillis: Long)

data class StudyPlanItem(val courseId: String, val examId: String, val minutes: Int, val daysLeft: Int)

data class StudyPlanDay(val offset: Int, val date: LocalDate, val items: List<StudyPlanItem>)

/**
 * Countdown and study plan for upcoming exams. Mirrors `buildStudyPlan` and `daysUntil` in
 * web/js/planning.js, so both platforms give the same plan.
 *
 * - About [dailyMinutes] a day is split across courses that still have an upcoming exam.
 * - A course with a nearer exam gets a larger share (weight = 1 / days left).
 * - Study is planned only on days strictly before the exam day.
 * - Each share is rounded to 5 minutes, with a minimum of 5.
 */
object StudyPlanBuilder {

    const val DEFAULT_DAILY_MINUTES = 60
    const val DEFAULT_DAYS = 7
    const val DEFAULT_HORIZON_DAYS = 21
    private const val STEP_MINUTES = 5

    /** Whole calendar days from [nowMillis] to [examMillis] in [zone]. Negative when past. */
    fun daysUntil(examMillis: Long, nowMillis: Long, zone: ZoneId): Long =
        ChronoUnit.DAYS.between(localDate(nowMillis, zone), localDate(examMillis, zone))

    fun build(
        exams: List<PlanExam>,
        nowMillis: Long,
        zone: ZoneId,
        dailyMinutes: Int = DEFAULT_DAILY_MINUTES,
        days: Int = DEFAULT_DAYS,
        horizonDays: Int = DEFAULT_HORIZON_DAYS
    ): List<StudyPlanDay> {
        val today = localDate(nowMillis, zone)
        val upcoming = exams.mapNotNull { exam ->
            val left = daysUntil(exam.dateMillis, nowMillis, zone)
            if (left in 1..horizonDays.toLong()) exam to left.toInt() else null
        }

        return (0 until days).map { offset ->
            val active = upcoming.filter { (_, left) -> left - offset >= 1 }

            // Nearest exam per course, in first-seen order.
            val nearest = LinkedHashMap<String, Pair<PlanExam, Int>>()
            for (entry in active) {
                val (exam, left) = entry
                val current = nearest[exam.courseId]
                if (current == null || left < current.second) nearest[exam.courseId] = entry
            }

            val items = if (dailyMinutes <= 0 || nearest.isEmpty()) {
                emptyList()
            } else {
                val weighted = nearest.values.map { (exam, left) ->
                    val daysLeft = left - offset
                    Triple(exam, daysLeft, 1.0 / daysLeft)
                }
                val totalWeight = weighted.sumOf { it.third }
                weighted.map { (exam, daysLeft, weight) ->
                    val raw = dailyMinutes * weight / totalWeight
                    val minutes = max(STEP_MINUTES, Math.round(raw / STEP_MINUTES).toInt() * STEP_MINUTES)
                    StudyPlanItem(
                        courseId = exam.courseId,
                        examId = exam.id,
                        minutes = minutes,
                        daysLeft = daysLeft
                    )
                }
            }
            StudyPlanDay(offset = offset, date = today.plusDays(offset.toLong()), items = items)
        }
    }

    private fun localDate(millis: Long, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
}
