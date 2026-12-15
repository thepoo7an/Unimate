package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.planning.PlanExam
import com.thepoo7an.unimate.domain.planning.StudyPlanBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class StudyPlanBuilderTest {

    // Saturday 2026-12-05 10:00 UTC. Fixed zone keeps the test independent of the runner's zone.
    private val zone = ZoneOffset.UTC
    private val now = Instant.parse("2026-12-05T10:00:00Z").toEpochMilli()

    private fun day(y: Int, m: Int, d: Int): Long =
        LocalDate.of(y, m, d).atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun `days until counts calendar days in the zone`() {
        assertEquals(3L, StudyPlanBuilder.daysUntil(day(2026, 12, 8), now, zone))
        assertEquals(0L, StudyPlanBuilder.daysUntil(day(2026, 12, 5), now, zone))
        assertEquals(-1L, StudyPlanBuilder.daysUntil(day(2026, 12, 4), now, zone))
    }

    @Test
    fun `nearer exam gets more minutes and past exams are dropped`() {
        val exams = listOf(
            PlanExam("e1", "c1", day(2026, 12, 8)),   // 3 days away
            PlanExam("e2", "c2", day(2026, 12, 20)),  // 15 days away
            PlanExam("e3", "c3", day(2026, 12, 1)),   // past
        )
        val plan = StudyPlanBuilder.build(exams, now, zone, dailyMinutes = 60, days = 3)
        assertEquals(3, plan.size)
        val items = plan[0].items
        assertEquals(2, items.size)
        val c1 = items.first { it.courseId == "c1" }.minutes
        val c2 = items.first { it.courseId == "c2" }.minutes
        assertTrue("nearer exam should get more minutes", c1 > c2)
        assertTrue(items.all { it.minutes % 5 == 0 })
        assertTrue(items.none { it.courseId == "c3" })
    }

    @Test
    fun `no study on or after the exam day`() {
        val exams = listOf(PlanExam("e1", "c1", day(2026, 12, 6)))  // 1 day away
        val plan = StudyPlanBuilder.build(exams, now, zone, dailyMinutes = 60, days = 3)
        assertEquals(1, plan[0].items.size)
        assertTrue(plan[1].items.isEmpty())
        assertTrue(plan[2].items.isEmpty())
    }

    @Test
    fun `zero daily minutes or no exams gives empty days`() {
        val exams = listOf(PlanExam("e1", "c1", day(2026, 12, 20)))
        assertTrue(StudyPlanBuilder.build(exams, now, zone, dailyMinutes = 0, days = 2).all { it.items.isEmpty() })
        assertTrue(StudyPlanBuilder.build(emptyList(), now, zone, days = 2).all { it.items.isEmpty() })
    }
}
