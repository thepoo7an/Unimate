package com.thepoo7an.unimate.data.ai

import com.thepoo7an.unimate.domain.model.WeekType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

data class ScheduleSessionEntry(
    val id: String,
    val courseName: String,
    val dayOfWeek: Int,
    val startMinutes: Int,
    val endMinutes: Int,
    val weekType: WeekType
)

data class ScheduleExamEntry(
    val id: String,
    val courseName: String,
    val dateMillis: Long,
    val startMinutes: Int
)

data class SessionConflict(
    val first: ScheduleSessionEntry,
    val second: ScheduleSessionEntry
)

data class ExamConflict(
    val first: ScheduleExamEntry,
    val second: ScheduleExamEntry
)

data class ScheduleConflictReport(
    val sessionConflicts: List<SessionConflict> = emptyList(),
    val examConflicts: List<ExamConflict> = emptyList(),
    val conflictingSessionIds: Set<String> = emptySet(),
    val conflictingExamIds: Set<String> = emptySet()
) {
    val hasConflicts: Boolean get() = sessionConflicts.isNotEmpty() || examConflicts.isNotEmpty()
    val totalCount: Int get() = sessionConflicts.size + examConflicts.size
}

/**
 * Pure-Kotlin detector for overlapping weekly class sessions and close/simultaneous exams.
 * Respects odd/even week alternation so an ODD session and EVEN session in the same slot
 * do not trigger a false conflict.
 */
object ScheduleConflictDetector {

    /** Two exams on the same day within 2 hours of each other are flagged as conflicting. */
    const val EXAM_CONFLICT_WINDOW_MINUTES = 120

    fun detect(
        sessions: List<ScheduleSessionEntry>,
        exams: List<ScheduleExamEntry>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ScheduleConflictReport {
        val sessionConflicts = mutableListOf<SessionConflict>()
        val conflictingSessionIds = mutableSetOf<String>()

        for (i in sessions.indices) {
            val a = sessions[i]
            for (j in i + 1 until sessions.size) {
                val b = sessions[j]
                if (a.dayOfWeek == b.dayOfWeek &&
                    weeksOverlap(a.weekType, b.weekType) &&
                    intervalsOverlap(a.startMinutes, a.endMinutes, b.startMinutes, b.endMinutes)
                ) {
                    sessionConflicts += SessionConflict(a, b)
                    conflictingSessionIds += a.id
                    conflictingSessionIds += b.id
                }
            }
        }

        val examConflicts = mutableListOf<ExamConflict>()
        val conflictingExamIds = mutableSetOf<String>()
        val examDates: List<LocalDate> = exams.map {
            Instant.ofEpochMilli(it.dateMillis).atZone(zoneId).toLocalDate()
        }

        for (i in exams.indices) {
            for (j in i + 1 until exams.size) {
                if (examDates[i] == examDates[j] &&
                    abs(exams[i].startMinutes - exams[j].startMinutes) < EXAM_CONFLICT_WINDOW_MINUTES
                ) {
                    examConflicts += ExamConflict(exams[i], exams[j])
                    conflictingExamIds += exams[i].id
                    conflictingExamIds += exams[j].id
                }
            }
        }

        return ScheduleConflictReport(
            sessionConflicts = sessionConflicts,
            examConflicts = examConflicts,
            conflictingSessionIds = conflictingSessionIds,
            conflictingExamIds = conflictingExamIds
        )
    }

    private fun weeksOverlap(a: WeekType, b: WeekType): Boolean =
        a == WeekType.EVERY || b == WeekType.EVERY || a == b

    private fun intervalsOverlap(startA: Int, endA: Int, startB: Int, endB: Int): Boolean =
        startA < endB && startB < endA
}
