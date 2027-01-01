package com.thepoo7an.unimate

import com.thepoo7an.unimate.data.ai.OcrRowReconstructor
import com.thepoo7an.unimate.data.ai.OcrWord
import com.thepoo7an.unimate.data.ai.ScheduleTextParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Locale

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
    fun parsesTenCourseRegistrationSheetWithoutCollapsing() {
        val text = """
            سامانه آموزشیار دانشگاه آزاد
            نیمسال اول ۱۴۰۵-۱۴۰۶
            100101 ریاضی عمومی 1 3.00 عادی دکتر رضایی شنبه 08:00-10:00 کلاس 101 دوشنبه 08:00-10:00 کلاس 102 امتحان 1405/10/12 ساعت 09:00 سالن امتحانات 3
            100102 ریاضی عمومی 2 3.00 تایید شده دکتر محمدی 1شنبه 10 تا 12 کلاس 205
            100103 فیزیک پایه 1 3 واحد استاد کریمی 2شنبه 08.00-10.00 کلاس 301
            100104 برنامه سازی پیشرفته 3 واحد دکتر احمدی یکشنبه 13:30-15:30 امتحان 1405/10/15 کلاس 204
            100105 ساختمان داده ها 3 واحد دکتر حسینی 3شنبه 10:00-12:00
            100106 مدار منطقی 3.00 دکتر مرادی 4شنبه 08:00-10:00
            100107 زبان تخصصی 2 واحد استاد نوری 5شنبه 10:00-11:30
            100108 مدیریت پروژه 3 واحد دکتر جعفری شنبه 14:00-16:00 امتحان 1405/10/22 ساعت 10:30
            100109 آزمایشگاه فیزیک 1 واحد عملی دوشنبه 13:30-15:30 ز
            100110 معادلات دیفرانسیل 3 واحد دکتر صادقی چهارشنبه 16:00-18:00
            100101 ریاضی عمومی 1 3.00 دکتر رضایی شنبه 08:00-10:00 کلاس 101
        """.trimIndent()

        val result = ScheduleTextParser.parse(text)

        assertEquals(result.courses.map { it.name }.toString(), 10, result.courses.size)
        assertTrue(result.courses.any { it.name == "ریاضی عمومی 1" && it.units == 3 })
        assertTrue(result.courses.any { it.name == "ریاضی عمومی 2" && it.units == 3 })
        assertTrue(result.courses.any { it.name == "زبان تخصصی" && it.units == 2 })
        assertTrue(result.courses.any { it.name == "آزمایشگاه فیزیک" && it.type == "PRACTICAL" && it.units == 1 })

        // Per-session locations must stay distinct on the same line.
        val math1Sessions = result.sessions.filter { it.courseName == "ریاضی عمومی 1" }
        assertEquals(2, math1Sessions.size)
        assertEquals("کلاس 101", math1Sessions.first { it.dayOfWeek == 0 }.location)
        assertEquals("کلاس 102", math1Sessions.first { it.dayOfWeek == 2 }.location)

        // Exam in classroom must be preserved, and "مدیریت پروژه" final exam stays FINAL.
        val progExam = result.exams.first { it.courseName == "برنامه سازی پیشرفته" }
        assertEquals("کلاس 204", progExam.location)

        val pmExam = result.exams.first { it.courseName == "مدیریت پروژه" }
        assertEquals("FINAL", pmExam.examType)

        val mathExam = result.exams.first { it.courseName == "ریاضی عمومی 1" }
        assertEquals("سالن امتحانات 3", mathExam.location)
    }

    @Test
    fun instructorDoesNotSwallowWeekdayAndDateUsesAsciiDigits() {
        val prevLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("fa-IR"))
            val text = """
                123456 فیزیک عمومی 3 واحد دکتر احمدی یکشنبه 10:00-12:00
                امتحان 1405/08/05 ساعت 09:00
            """.trimIndent()
            val result = ScheduleTextParser.parse(text)
            assertEquals("احمدی", result.courses.single().instructor)
            assertEquals("1405/08/05", result.exams.single().dateJalali)
            assertNull(ScheduleTextParser.extractDate("1405/07/31"))
            assertNull(ScheduleTextParser.extractDate("1405/12/31"))
        } finally {
            Locale.setDefault(prevLocale)
        }
    }

    @Test
    fun reconstructsRtlTableRowsFromColumnOrderedOcrWords() {
        // Simulates Tesseract reading a 2-row RTL Persian table column-by-column.
        val words = listOf(
            OcrWord("101", left = 40, top = 100, right = 90, bottom = 130),
            OcrWord("102", left = 40, top = 160, right = 90, bottom = 190),
            OcrWord("ریاضی", left = 250, top = 102, right = 340, bottom = 132),
            OcrWord("فیزیک", left = 250, top = 162, right = 340, bottom = 192),
            OcrWord("121401", left = 450, top = 100, right = 540, bottom = 130),
            OcrWord("121402", left = 450, top = 160, right = 540, bottom = 190),
            OcrWord("|", left = 400, top = 100, right = 405, bottom = 130)
        )

        val lines = OcrRowReconstructor.reconstructLines(words)
        assertEquals(2, lines.size)
        assertTrue(lines[0], lines[0].startsWith("121401") && lines[0].contains("ریاضی") && lines[0].endsWith("101"))
        assertTrue(lines[1], lines[1].startsWith("121402") && lines[1].contains("فیزیک") && lines[1].endsWith("102"))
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
