package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.planning.DraftCourse
import com.thepoo7an.unimate.domain.planning.DraftSection
import com.thepoo7an.unimate.domain.planning.DraftSlot
import com.thepoo7an.unimate.domain.planning.ScheduleBuilder
import com.thepoo7an.unimate.domain.planning.SchedulePreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleBuilderTest {

    private fun slot(day: Int, startHour: Int, endHour: Int, week: WeekType = WeekType.EVERY) =
        DraftSlot(dayOfWeek = day, startTime = startHour * 60, endTime = endHour * 60, weekType = week)

    @Test
    fun `fewest days ranks single-day schedule above two-day schedule`() {
        val math = DraftCourse(
            id = "math",
            name = "ریاضی عمومی",
            options = listOf(DraftSection("m1", "گروه ۱", slots = listOf(slot(0, 8, 10))))
        )
        val physics = DraftCourse(
            id = "phys",
            name = "فیزیک",
            options = listOf(
                DraftSection("p1", "گروه ۱ (شنبه)", slots = listOf(slot(0, 10, 12))),
                DraftSection("p2", "گروه ۲ (یکشنبه)", slots = listOf(slot(1, 10, 12)))
            )
        )

        val results = ScheduleBuilder.generate(listOf(math, physics), SchedulePreference.FEWEST_DAYS)
        assertEquals(2, results.size)
        assertEquals(1, results.first().activeDaysCount)
        assertEquals("p1", results.first().selections.first { it.course.id == "phys" }.section.id)
    }

    @Test
    fun `no early morning avoids 8am section when afternoon option exists`() {
        val course = DraftCourse(
            id = "c1",
            name = "ساختمان داده",
            options = listOf(
                DraftSection("s-early", "صبح", slots = listOf(slot(0, 8, 10))),
                DraftSection("s-late", "ظهر", slots = listOf(slot(0, 14, 16)))
            )
        )

        val results = ScheduleBuilder.generate(listOf(course), SchedulePreference.NO_EARLY_MORNING)
        assertEquals("s-late", results.first().selections.first().section.id)
        assertEquals(0, results.first().earlyMorningCount)
    }

    @Test
    fun `compact gaps prefers back-to-back sessions over multi-hour break`() {
        val c1 = DraftCourse(
            id = "c1",
            name = "الگوریتم",
            options = listOf(DraftSection("a", "A", slots = listOf(slot(0, 10, 12))))
        )
        val c2 = DraftCourse(
            id = "c2",
            name = "پایگاه داده",
            options = listOf(
                DraftSection("b-gap", "با فاصله", slots = listOf(slot(0, 15, 17))),
                DraftSection("b-tight", "پیوسته", slots = listOf(slot(0, 12, 14)))
            )
        )

        val results = ScheduleBuilder.generate(listOf(c1, c2), SchedulePreference.COMPACT_GAPS)
        assertEquals(0, results.first().totalGapMinutes)
        assertEquals("b-tight", results.first().selections.first { it.course.id == "c2" }.section.id)
    }

    @Test
    fun `odd and even sessions at the same time do not conflict`() {
        val oddCourse = DraftCourse(
            id = "odd",
            name = "آزمایشگاه ۱",
            options = listOf(DraftSection("o1", "فرد", slots = listOf(slot(2, 10, 12, WeekType.ODD))))
        )
        val evenCourse = DraftCourse(
            id = "even",
            name = "آزمایشگاه ۲",
            options = listOf(DraftSection("e1", "زوج", slots = listOf(slot(2, 10, 12, WeekType.EVEN))))
        )

        val results = ScheduleBuilder.generate(listOf(oddCourse, evenCourse))
        assertEquals(1, results.size)
        assertEquals(2, results.first().selections.size)
    }

    @Test
    fun `overlapping every-week sessions yield zero valid combinations`() {
        val c1 = DraftCourse(
            id = "c1",
            name = "درس ۱",
            options = listOf(DraftSection("s1", "۱", slots = listOf(slot(0, 8, 10))))
        )
        val c2 = DraftCourse(
            id = "c2",
            name = "درس ۲",
            options = listOf(DraftSection("s2", "۲", slots = listOf(slot(0, 9, 11))))
        )

        val results = ScheduleBuilder.generate(listOf(c1, c2))
        assertTrue(results.isEmpty())
    }
}
