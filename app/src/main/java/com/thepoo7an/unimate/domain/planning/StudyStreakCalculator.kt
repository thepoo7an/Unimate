package com.thepoo7an.unimate.domain.planning

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class StudyBadgeKind {
    FIRST_FOCUS,
    STREAK_3_DAYS,
    STREAK_7_DAYS,
    TEN_SESSIONS,
    FIFTY_MINUTES,
    ACTIVE_TERM
}

data class StudyStreakSummary(
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val totalSessions: Int = 0,
    val totalMinutes: Int = 0,
    val studiedToday: Boolean = false,
    val earnedBadges: List<StudyBadgeKind> = emptyList()
)

/**
 * Computes consecutive daily Pomodoro streaks and lightweight motivational badges
 * strictly from local FocusSession history.
 */
object StudyStreakCalculator {

    fun compute(
        sessions: List<FocusSession>,
        activeCourseCount: Int,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): StudyStreakSummary {
        val valid = sessions.filter { it.minutes >= 1 && it.endedAtMillis > 0L }
        val totalMinutes = valid.sumOf { it.minutes }
        val totalSessions = valid.size

        val activeDays: List<LocalDate> = valid
            .map { Instant.ofEpochMilli(it.endedAtMillis).atZone(zone).toLocalDate() }
            .distinct()
            .sorted()

        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val studiedToday = today in activeDays
        val daySet = activeDays.toSet()

        // Current streak continues if user studied today or yesterday
        var currentStreak = 0
        var cursor = when {
            today in daySet -> today
            today.minusDays(1) in daySet -> today.minusDays(1)
            else -> null
        }
        while (cursor != null && cursor in daySet) {
            currentStreak++
            cursor = cursor.minusDays(1)
        }

        // Longest streak across all recorded history
        var longest = 0
        var run = 0
        var prevDay: LocalDate? = null
        for (day in activeDays) {
            run = if (prevDay != null && prevDay.plusDays(1) == day) run + 1 else 1
            if (run > longest) longest = run
            prevDay = day
        }

        val badges = buildList {
            if (totalSessions >= 1) add(StudyBadgeKind.FIRST_FOCUS)
            if (longest >= 3) add(StudyBadgeKind.STREAK_3_DAYS)
            if (longest >= 7) add(StudyBadgeKind.STREAK_7_DAYS)
            if (totalSessions >= 10) add(StudyBadgeKind.TEN_SESSIONS)
            if (totalMinutes >= 50) add(StudyBadgeKind.FIFTY_MINUTES)
            if (activeCourseCount >= 1) add(StudyBadgeKind.ACTIVE_TERM)
        }

        return StudyStreakSummary(
            currentStreakDays = currentStreak,
            longestStreakDays = longest,
            totalSessions = totalSessions,
            totalMinutes = totalMinutes,
            studiedToday = studiedToday,
            earnedBadges = badges
        )
    }
}
