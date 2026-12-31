package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.share.SharedCourseDto
import com.thepoo7an.unimate.domain.share.SharedFreeTimeFinder
import com.thepoo7an.unimate.domain.share.SharedSchedulePayload
import com.thepoo7an.unimate.domain.share.SharedSessionDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedFreeTimeFinderTest {

    @Test
    fun `finds merged common free slots respecting min duration and week parity`() {
        val mySessions = listOf(
            ClassSession(
                id = "s1",
                courseId = "c1",
                dayOfWeek = 0, // Saturday
                startTime = 8 * 60,
                endTime = 10 * 60,
                location = "101",
                weekType = WeekType.EVERY,
                createdAt = 0L,
                updatedAt = 0L
            ),
            ClassSession(
                id = "s2",
                courseId = "c2",
                dayOfWeek = 0,
                startTime = 14 * 60,
                endTime = 16 * 60,
                location = "202",
                weekType = WeekType.ODD,
                createdAt = 0L,
                updatedAt = 0L
            )
        )

        val friend = SharedSchedulePayload(
            cs = listOf(
                SharedCourseDto(
                    n = "Physics",
                    u = 3,
                    ss = listOf(
                        SharedSessionDto(d = 0, s = 9 * 60 + 30, e = 12 * 60, w = WeekType.EVERY.name),
                        SharedSessionDto(d = 0, s = 12 * 60 + 30, e = 14 * 60, w = WeekType.EVERY.name)
                    )
                )
            )
        )

        val everySlots = SharedFreeTimeFinder.findCommonFreeSlots(
            mySessions = mySessions,
            friendPayload = friend,
            weekParity = WeekType.EVERY,
            days = listOf(0)
        )
        // Busy merged: 08:00-12:00, 12:30-16:00 -> only 16:00-20:00 meets 60-min minimum.
        assertEquals(1, everySlots.size)
        assertEquals(16 * 60, everySlots.first().startMinutes)
        assertEquals(20 * 60, everySlots.first().endMinutes)

        val evenSlots = SharedFreeTimeFinder.findCommonFreeSlots(
            mySessions = mySessions,
            friendPayload = friend,
            weekParity = WeekType.EVEN,
            days = listOf(0)
        )
        // In EVEN week, my 14:00-16:00 ODD class does not block -> 14:00-20:00 is free!
        assertEquals(1, evenSlots.size)
        assertEquals(14 * 60, evenSlots.first().startMinutes)
        assertEquals(20 * 60, evenSlots.first().endMinutes)
        assertTrue(evenSlots.first().durationMinutes == 360)
    }
}
