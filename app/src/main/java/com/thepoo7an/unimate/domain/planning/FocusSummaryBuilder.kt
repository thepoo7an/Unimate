package com.thepoo7an.unimate.domain.planning

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class FocusSession(val courseId: String?, val minutes: Int, val endedAtMillis: Long)

data class FocusCourseTotal(val courseId: String?, val minutes: Int)

data class FocusSummary(
    val todayMinutes: Int,
    val weekMinutes: Int,
    val totalMinutes: Int,
    val perCourse: List<FocusCourseTotal>
) {
    companion object {
        val EMPTY = FocusSummary(0, 0, 0, emptyList())
    }
}

/**
 * Focus totals for today, the last 7 days, and all time, plus per-course totals.
 * Mirrors `summarizeFocus` in web/js/planning.js. Negative or invalid minutes count as 0.
 */
object FocusSummaryBuilder {

    fun summarize(sessions: List<FocusSession>, nowMillis: Long, zone: ZoneId): FocusSummary {
        val nowDate = localDate(nowMillis, zone)
        var today = 0
        var week = 0
        var total = 0
        val perCourse = LinkedHashMap<String?, Int>()
        for (session in sessions) {
            val minutes = if (session.minutes > 0) session.minutes else 0
            val courseId = session.courseId?.takeIf { it.isNotBlank() }
            val ago = ChronoUnit.DAYS.between(localDate(session.endedAtMillis, zone), nowDate)
            total += minutes
            if (ago == 0L) today += minutes
            if (ago in 0L until 7L) week += minutes
            perCourse[courseId] = (perCourse[courseId] ?: 0) + minutes
        }
        val list = perCourse.map { (courseId, minutes) -> FocusCourseTotal(courseId, minutes) }
            .sortedByDescending { it.minutes }
        return FocusSummary(today, week, total, list)
    }

    private fun localDate(millis: Long, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
}
