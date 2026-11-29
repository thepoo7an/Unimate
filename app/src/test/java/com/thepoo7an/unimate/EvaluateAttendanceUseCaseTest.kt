package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.AttendanceRecord
import com.thepoo7an.unimate.domain.model.AttendanceStatus
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.usecase.AttendanceAlertLevel
import com.thepoo7an.unimate.domain.usecase.EvaluateAttendanceUseCase
import org.junit.Assert.assertEquals
import org.junit.Test

class EvaluateAttendanceUseCaseTest {

    private val useCase = EvaluateAttendanceUseCase()

    private fun record(
        id: String,
        status: AttendanceStatus,
        deletedAt: Long? = null
    ) = AttendanceRecord(
        id = id,
        courseId = "c1",
        date = 1_700_000_000_000L,
        status = status,
        createdAt = 1_000L,
        updatedAt = 1_000L,
        deletedAt = deletedAt
    )

    @Test
    fun `safe state when absences are well below limit and excused absences do not count`() {
        val records = listOf(
            record("r1", AttendanceStatus.PRESENT),
            record("r2", AttendanceStatus.ABSENT),
            record("r3", AttendanceStatus.EXCUSED),
            record("r4", AttendanceStatus.ABSENT, deletedAt = 999L)
        )
        val summary = useCase(records, GradingRules(totalSessionsPerCourse = 16, maxAbsences = 3))

        assertEquals(1, summary.presentCount)
        assertEquals(1, summary.absentCount)
        assertEquals(1, summary.excusedCount)
        assertEquals(2, summary.remainingAbsences)
        assertEquals(AttendanceAlertLevel.SAFE, summary.alertLevel)
    }

    @Test
    fun `warning triggers when approaching or reaching max absences`() {
        val rules = GradingRules(totalSessionsPerCourse = 16, maxAbsences = 3)
        val twoAbsences = listOf(
            record("r1", AttendanceStatus.ABSENT),
            record("r2", AttendanceStatus.ABSENT)
        )
        val twoSummary = useCase(twoAbsences, rules)
        assertEquals(1, twoSummary.remainingAbsences)
        assertEquals(AttendanceAlertLevel.WARNING, twoSummary.alertLevel)

        val threeAbsences = twoAbsences + record("r3", AttendanceStatus.ABSENT)
        val threeSummary = useCase(threeAbsences, rules)
        assertEquals(0, threeSummary.remainingAbsences)
        assertEquals(AttendanceAlertLevel.WARNING, threeSummary.alertLevel)
    }

    @Test
    fun `exceeded triggers when absences surpass max absences`() {
        val rules = GradingRules(totalSessionsPerCourse = 16, maxAbsences = 3)
        val fourAbsences = (1..4).map { record("r$it", AttendanceStatus.ABSENT) }
        val summary = useCase(fourAbsences, rules)

        assertEquals(4, summary.absentCount)
        assertEquals(0, summary.remainingAbsences)
        assertEquals(AttendanceAlertLevel.EXCEEDED, summary.alertLevel)
    }
}
