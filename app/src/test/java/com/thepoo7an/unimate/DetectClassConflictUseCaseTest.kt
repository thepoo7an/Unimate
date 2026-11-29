package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.usecase.ConflictCheckResult
import com.thepoo7an.unimate.domain.usecase.DetectClassConflictUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectClassConflictUseCaseTest {

    private val useCase = DetectClassConflictUseCase()

    private fun session(
        id: String,
        day: Int,
        start: Int,
        end: Int,
        parity: WeekType
    ) = ClassSession(
        id = id,
        courseId = "course-1",
        dayOfWeek = day,
        startTime = start,
        endTime = end,
        location = "Room 101",
        weekType = parity,
        createdAt = 100L,
        updatedAt = 100L
    )

    @Test
    fun `odd and even weeks at same time do not conflict`() {
        val existing = listOf(session("s1", day = 0, start = 480, end = 570, parity = WeekType.ODD))

        val result = useCase(
            dayOfWeek = 0,
            startTime = 480,
            endTime = 570,
            weekType = WeekType.EVEN,
            existingSessions = existing
        )

        assertEquals(ConflictCheckResult.NoConflict, result)
    }

    @Test
    fun `every week conflicts with both odd and even weeks`() {
        val existingOdd = listOf(session("s1", day = 1, start = 600, end = 690, parity = WeekType.ODD))

        val result = useCase(
            dayOfWeek = 1,
            startTime = 630,
            endTime = 720,
            weekType = WeekType.EVERY,
            existingSessions = existingOdd
        )

        assertTrue(result is ConflictCheckResult.Conflict)
        assertEquals(1, (result as ConflictCheckResult.Conflict).conflictingSessions.size)
    }

    @Test
    fun `touching intervals like 10_00-12_00 and 12_00-14_00 do not conflict`() {
        val existing = listOf(session("s1", day = 2, start = 600, end = 720, parity = WeekType.EVERY))

        val result = useCase(
            dayOfWeek = 2,
            startTime = 720,
            endTime = 840,
            weekType = WeekType.EVERY,
            existingSessions = existing
        )

        assertEquals(ConflictCheckResult.NoConflict, result)
    }

    @Test
    fun `editing existing session ignores itself during conflict check`() {
        val existing = listOf(session("s1", day = 0, start = 480, end = 570, parity = WeekType.EVERY))

        val result = useCase(
            dayOfWeek = 0,
            startTime = 480,
            endTime = 570,
            weekType = WeekType.EVERY,
            existingSessions = existing,
            editingSessionId = "s1"
        )

        assertEquals(ConflictCheckResult.NoConflict, result)
    }

    @Test
    fun `invalid time range returns InvalidTimeRange`() {
        val result = useCase(
            dayOfWeek = 0,
            startTime = 600,
            endTime = 570,
            weekType = WeekType.EVERY,
            existingSessions = emptyList()
        )

        assertEquals(ConflictCheckResult.InvalidTimeRange, result)
    }
}
