package com.thepoo7an.unimate.domain.usecase

import com.thepoo7an.unimate.domain.model.AttendanceRecord
import com.thepoo7an.unimate.domain.model.AttendanceStatus
import com.thepoo7an.unimate.domain.model.GradingRules
import javax.inject.Inject

enum class AttendanceAlertLevel {
    SAFE,
    WARNING,
    EXCEEDED
}

data class CourseAttendanceSummary(
    val presentCount: Int,
    val absentCount: Int,
    val excusedCount: Int,
    val recordedSessions: Int,
    val maxAbsences: Int,
    val totalSessionsPerCourse: Int,
    val remainingAbsences: Int,
    val alertLevel: AttendanceAlertLevel
)

/**
 * Evaluates course attendance against university max-absence rules
 * and flags courses approaching or exceeding the allowed absence limit.
 */
class EvaluateAttendanceUseCase @Inject constructor() {

    operator fun invoke(
        records: List<AttendanceRecord>,
        gradingRules: GradingRules
    ): CourseAttendanceSummary {
        val active = records.filter { it.deletedAt == null }
        val presentCount = active.count { it.status == AttendanceStatus.PRESENT }
        val absentCount = active.count { it.status == AttendanceStatus.ABSENT }
        val excusedCount = active.count { it.status == AttendanceStatus.EXCUSED }

        val maxAbsences = gradingRules.maxAbsences.coerceAtLeast(0)
        val remainingAbsences = (maxAbsences - absentCount).coerceAtLeast(0)

        val alertLevel = when {
            maxAbsences == 0 -> {
                if (absentCount > 0) AttendanceAlertLevel.EXCEEDED else AttendanceAlertLevel.SAFE
            }
            absentCount > maxAbsences -> AttendanceAlertLevel.EXCEEDED
            absentCount == maxAbsences || (maxAbsences >= 2 && absentCount == maxAbsences - 1) -> {
                AttendanceAlertLevel.WARNING
            }
            else -> AttendanceAlertLevel.SAFE
        }

        return CourseAttendanceSummary(
            presentCount = presentCount,
            absentCount = absentCount,
            excusedCount = excusedCount,
            recordedSessions = active.size,
            maxAbsences = maxAbsences,
            totalSessionsPerCourse = gradingRules.totalSessionsPerCourse,
            remainingAbsences = remainingAbsences,
            alertLevel = alertLevel
        )
    }
}
