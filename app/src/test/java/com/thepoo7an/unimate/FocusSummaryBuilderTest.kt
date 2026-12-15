package com.thepoo7an.unimate

import com.thepoo7an.unimate.data.preferences.FocusSessionStore
import com.thepoo7an.unimate.domain.planning.FocusSession
import com.thepoo7an.unimate.domain.planning.FocusSummaryBuilder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class FocusSummaryBuilderTest {

    private val zone = ZoneOffset.UTC
    private val now = LocalDate.of(2026, 12, 5).atTime(10, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
    private val day = 24L * 60 * 60 * 1000

    @Test
    fun `summary aggregates today, week, and per course`() {
        // Mirrors the web test 'summarizeFocus aggregates today, week, and per course'.
        val sessions = listOf(
            FocusSession("a", 25, now - 1000),
            FocusSession("a", 50, now - 3 * day),
            FocusSession("b", 25, now - 10 * day),
            FocusSession("b", -5, now),
        )
        val s = FocusSummaryBuilder.summarize(sessions, now, zone)
        assertEquals(25, s.todayMinutes)
        assertEquals(75, s.weekMinutes)
        assertEquals(100, s.totalMinutes)
        assertEquals("a", s.perCourse[0].courseId)
        assertEquals(75, s.perCourse[0].minutes)
    }

    @Test
    fun `sessions without a course are grouped under null`() {
        val sessions = listOf(FocusSession(null, 10, now), FocusSession("", 5, now), FocusSession("x", 1, now))
        val s = FocusSummaryBuilder.summarize(sessions, now, zone)
        assertEquals(16, s.todayMinutes)
        assertEquals(15, s.perCourse.first { it.courseId == null }.minutes)
    }

    @Test
    fun `session storage round trips and skips malformed lines`() {
        val sessions = listOf(FocusSession("c1", 25, now), FocusSession(null, 5, now + 1))
        val raw = FocusSessionStore.encode(sessions)
        assertEquals(sessions, FocusSessionStore.decode(raw))
        assertEquals(listOf(FocusSession("c1", 25, now)), FocusSessionStore.decode("c1\t25\t$now\nbroken\nc2\tx\t1"))
    }
}
