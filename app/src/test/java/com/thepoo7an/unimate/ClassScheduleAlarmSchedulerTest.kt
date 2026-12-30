package com.thepoo7an.unimate

import com.thepoo7an.unimate.data.notification.ClassScheduleAlarmScheduler
import com.thepoo7an.unimate.domain.model.WeekType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ClassScheduleAlarmSchedulerTest {

    private val zone = ZoneId.of("UTC")

    @Test
    fun `saturday-first index 0 schedules on upcoming Saturday`() {
        // 2026-09-19 is a Saturday
        val semesterStart = LocalDate.of(2026, 9, 19)
        val now = ZonedDateTime.of(LocalDate.of(2026, 9, 20), LocalTime.of(10, 0), zone).toInstant().toEpochMilli()

        val window = ClassScheduleAlarmScheduler.nextSessionWindowMillis(
            dayOfWeekIndex = 0, // Saturday
            startMinutes = 8 * 60,
            endMinutes = 10 * 60,
            weekType = WeekType.EVERY,
            semesterStartDate = semesterStart,
            nowMillis = now,
            zone = zone
        )

        assertNotNull(window)
        val start = Instant.ofEpochMilli(window!!.startMillis).atZone(zone)
        assertEquals(DayOfWeek.SATURDAY, start.dayOfWeek)
        assertEquals(LocalDate.of(2026, 9, 26), start.toLocalDate())
        assertEquals(8, start.hour)
    }

    @Test
    fun `odd and even weeks respect semester start parity`() {
        // Week 0 (odd): Sat Sep 19 - Fri Sep 25, 2026
        // Week 1 (even): Sat Sep 26 - Fri Oct 2, 2026
        val semesterStart = LocalDate.of(2026, 9, 19)
        val now = ZonedDateTime.of(LocalDate.of(2026, 9, 19), LocalTime.of(7, 0), zone).toInstant().toEpochMilli()

        val oddWindow = ClassScheduleAlarmScheduler.nextSessionWindowMillis(
            dayOfWeekIndex = 1, // Sunday
            startMinutes = 9 * 60,
            endMinutes = 11 * 60,
            weekType = WeekType.ODD,
            semesterStartDate = semesterStart,
            nowMillis = now,
            zone = zone
        )
        val evenWindow = ClassScheduleAlarmScheduler.nextSessionWindowMillis(
            dayOfWeekIndex = 1, // Sunday
            startMinutes = 9 * 60,
            endMinutes = 11 * 60,
            weekType = WeekType.EVEN,
            semesterStartDate = semesterStart,
            nowMillis = now,
            zone = zone
        )

        assertEquals(LocalDate.of(2026, 9, 20), Instant.ofEpochMilli(oddWindow!!.startMillis).atZone(zone).toLocalDate())
        assertEquals(LocalDate.of(2026, 9, 27), Instant.ofEpochMilli(evenWindow!!.startMillis).atZone(zone).toLocalDate())
    }
}
