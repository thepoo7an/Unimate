package com.thepoo7an.unimate

import com.thepoo7an.unimate.data.export.IcsCalendarExporter
import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.Semester
import com.thepoo7an.unimate.domain.model.WeekType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class IcsCalendarExporterTest {

    @Test
    fun buildCalendar_emitsRecurringClassesExamsAndEscapesControlChars() {
        val startMillis = LocalDate.of(2026, 9, 26).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val endMillis = LocalDate.of(2027, 1, 20).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val examMillis = LocalDate.of(2027, 1, 10).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        val semester = Semester(
            id = "sem1",
            title = "پاییز ۱۴۰۵",
            startDate = startMillis,
            endDate = endMillis,
            isActive = true,
            createdAt = startMillis,
            updatedAt = startMillis
        )
        val course = Course(
            id = "c1",
            semesterId = "sem1",
            code = "CE101",
            name = "ساختمان داده\r\nو الگوریتم; بخش, اول",
            units = 3,
            type = CourseType.THEORY,
            instructor = "دکتر احمدی",
            status = CourseStatus.IN_PROGRESS,
            createdAt = startMillis,
            updatedAt = startMillis
        )
        val everySession = ClassSession(
            id = "s1",
            courseId = "c1",
            dayOfWeek = 0, // Saturday
            startTime = 8 * 60,
            endTime = 9 * 60 + 30,
            location = "کلاس ۱۰۱",
            weekType = WeekType.EVERY,
            createdAt = startMillis,
            updatedAt = startMillis
        )
        val oddSession = everySession.copy(id = "s2", dayOfWeek = 2, weekType = WeekType.ODD)
        val evenSession = everySession.copy(id = "s3", dayOfWeek = 4, weekType = WeekType.EVEN)
        val exam = Assessment(
            id = "e1",
            courseId = "c1",
            type = AssessmentType.FINAL,
            title = "پایان‌ترم",
            date = examMillis,
            startTime = 9 * 60,
            location = "تالار ابن‌سینا",
            seatNumber = "12",
            score = null,
            maxScore = 20.0,
            weight = 100.0,
            createdAt = startMillis,
            updatedAt = startMillis
        )

        val ics = IcsCalendarExporter.buildCalendar(
            semester = semester,
            courses = listOf(course),
            sessions = listOf(everySession, oddSession, evenSession),
            assessments = listOf(exam),
            zoneId = ZoneOffset.UTC,
            nowMillis = startMillis
        )

        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"))
        assertTrue(ics.contains("VERSION:2.0\r\n"))
        assertTrue(ics.contains("RRULE:FREQ=WEEKLY;INTERVAL=1;BYDAY=SA;UNTIL="))
        assertTrue(ics.contains("RRULE:FREQ=WEEKLY;INTERVAL=2;BYDAY=MO;UNTIL="))
        assertTrue(ics.contains("RRULE:FREQ=WEEKLY;INTERVAL=2;BYDAY=WE;UNTIL="))
        assertTrue(ics.contains("UID:unimate-exam-e1@unimate.local\r\n"))
        assertTrue(ics.contains("LOCATION:تالار ابن‌سینا\r\n"))
        assertTrue(ics.contains("DESCRIPTION:استاد: دکتر احمدی | کد درس: CE101\r\n"))
        // CR/LF injection prevention and RFC 5545 escaping
        assertTrue(ics.contains("SUMMARY:ساختمان داده\\nو الگوریتم\\; بخش\\, اول\r\n"))
        assertFalse(ics.contains("\r\nو الگوریتم"))
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"))
    }
}
