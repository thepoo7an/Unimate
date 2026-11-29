package com.thepoo7an.unimate.domain.usecase

import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.WeekType
import javax.inject.Inject

sealed interface ConflictCheckResult {
    data object NoConflict : ConflictCheckResult
    data object InvalidTimeRange : ConflictCheckResult
    data class Conflict(val conflictingSessions: List<ClassSession>) : ConflictCheckResult
}

/**
 * Detects timetable collisions while respecting Saturday-first days and odd/even week parity.
 *
 * Parity overlap rules:
 * - EVERY overlaps with EVERY, ODD, and EVEN.
 * - ODD overlaps with EVERY and ODD (never EVEN).
 * - EVEN overlaps with EVERY and EVEN (never ODD).
 */
class DetectClassConflictUseCase @Inject constructor() {

    operator fun invoke(
        dayOfWeek: Int,
        startTime: Int,
        endTime: Int,
        weekType: WeekType,
        existingSessions: List<ClassSession>,
        editingSessionId: String? = null
    ): ConflictCheckResult {
        if (dayOfWeek !in 0..6 || startTime < 0 || endTime > 1440 || endTime <= startTime) {
            return ConflictCheckResult.InvalidTimeRange
        }

        val conflicts = existingSessions.filter { existing ->
            existing.deletedAt == null &&
                existing.id != editingSessionId &&
                existing.dayOfWeek == dayOfWeek &&
                weeksOverlap(weekType, existing.weekType) &&
                timesOverlap(startTime, endTime, existing.startTime, existing.endTime)
        }

        return if (conflicts.isEmpty()) {
            ConflictCheckResult.NoConflict
        } else {
            ConflictCheckResult.Conflict(conflicts)
        }
    }

    fun weeksOverlap(first: WeekType, second: WeekType): Boolean {
        return first == WeekType.EVERY ||
            second == WeekType.EVERY ||
            first == second
    }

    fun timesOverlap(
        firstStart: Int,
        firstEnd: Int,
        secondStart: Int,
        secondEnd: Int
    ): Boolean {
        return firstStart < secondEnd && firstEnd > secondStart
    }
}
