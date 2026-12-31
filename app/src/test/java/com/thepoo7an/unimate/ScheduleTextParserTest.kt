package com.thepoo7an.unimate

import com.thepoo7an.unimate.data.ai.ScheduleTextParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ScheduleTextParserTest {

    @Test
    fun parsesGolestanStyleRowsWithSessionsAndExam() {
        val text = """
            دانشگاه صنعتی نمونه
            نیمسال اول ۱۴۰۵-۱۴۰۶
            ۱۲۱۴۰۱۱_۰۱ ریاضی عمومی ۳ واحد دکتر احمدی
            درس(ت): شنبه ۱۰:۰۰-۱۲:۰۰ یک‌شنبه ۰۸:۰۰-۱۰:۰۰ ف امتحان(۱۴۰۵/۱۰/۲۰) ساعت : ۰۸:۳۰-۱۰:۳۰
            1214020_02 آز فیزیک عملی 1 واحد
            چهارشنبه 13:30-15:30 ز کلاس 204
        """.trimIndent()

        val result = ScheduleTextParser.parse(text)

        assertEquals("نیمسال اول 1405-1406", result.semesterTitle)
        val names = result.courses.map { it.name }
        assertTrue(names.toString(), names.contains("ریاضی عمومی"))
        assertTrue(names.toString(), names.contains("آز فیزیک"))

        val math = result.courses.first { it.name == "ریاضی عمومی" }
        assertEquals("1214011_01", math.code)
        assertEquals(3, math.units)
        assertEquals("احمدی", math.instructor)

        val mathSessions = result.sessions.filter { it.courseName == "ریاضی عمومی" }
        assertEquals(2, mathSessions.size)
        val sat = mathSessions.first { it.dayOfWeek == 0 }
        assertEquals(10, sat.startHour)
        assertEquals(12, sat.endHour)
        assertEquals("EVERY", sat.weekType)
        val sun = mathSessions.first { it.dayOfWeek == 1 }
        assertEquals("ODD", sun.weekType)

        val exam = result.exams.single()
        assertEquals("ریاضی عمومی", exam.courseName)
        assertEquals("1405/10/20", exam.dateJalali)
        assertEquals(8, exam.startHour)
        assertEquals(30, exam.startMinute)
        assertEquals("FINAL", exam.examType)

        val lab = result.courses.first { it.name == "آز فیزیک" }
        assertEquals("PRACTICAL", lab.type)
        assertEquals(1, lab.units)
        val labSession = result.sessions.single { it.courseName == "آز فیزیک" }
        assertEquals(4, labSession.dayOfWeek)
        assertEquals(13, labSession.startHour)
        assertEquals(30, labSession.startMinute)
        assertEquals("EVEN", labSession.weekType)
        assertEquals("کلاس 204", labSession.location)
    }

    @Test
    fun recognisesAllWeekdaysAndReversedTimeRange() {
        val days = listOf("شنبه", "یکشنبه", "دوشنبه", "سه شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
        days.forEachIndexed { index, day ->
            val sessions = ScheduleTextParser.extractSessions(ScheduleTextParser.normalize("$day 12:00-10:00"))
            assertEquals(day, 1, sessions.size)
            assertEquals(day, index, sessions[0].dayOfWeek)
            assertEquals(10, sessions[0].startHour)
            assertEquals(12, sessions[0].endHour)
        }
    }

    @Test
    fun parsesExamCardWithReversedDateAndMidterm() {
        val text = """
            کارت ورود به جلسه امتحان
            ساختمان داده‌ها
            میان‌ترم ۲۵/۰۸/۱۴۰۵ ساعت ۱۴:۰۰ صندلی ۴۵
        """.trimIndent()

        val result = ScheduleTextParser.parse(text)

        val exam = result.exams.single()
        assertEquals("ساختمان داده ها", exam.courseName)
        assertEquals("1405/08/25", exam.dateJalali)
        assertEquals("MIDTERM", exam.examType)
        assertEquals(14, exam.startHour)
        assertEquals("45", exam.seatNumber)
    }

    @Test
    fun returnsEmptyPayloadForUnrelatedText() {
        val result = ScheduleTextParser.parse("سلام دنیا\nhello world")
        assertTrue(result.courses.isEmpty())
        assertTrue(result.sessions.isEmpty())
        assertTrue(result.exams.isEmpty())
    }
}
