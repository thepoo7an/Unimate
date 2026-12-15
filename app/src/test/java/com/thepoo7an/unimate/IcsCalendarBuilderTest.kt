package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.calendar.IcsCalendarBuilder
import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.StudyTask
import com.thepoo7an.unimate.domain.model.WeekType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class IcsCalendarBuilderTest {

    // Saturday 2026-12-05 10:00 UTC. Fixed zone keeps the test independent of the runner's time zone.
    private val zone = ZoneOffset.UTC
    private val now = Instant.parse("2026-12-05T10:00:00Z").toEpochMilli()

    private fun course(id: String, name: String, deletedAt: Long? = null) = Course(
        id = id,
        semesterId = "sem",
        code = "C$id",
        name = name,
        units = 3,
        type = CourseType.THEORY,
        instructor = "",
        status = CourseStatus.IN_PROGRESS,
        createdAt = 0L,
        updatedAt = 0L,
        deletedAt = deletedAt,
    )

    private fun session(
        id: String,
        courseId: String,
        day: Int,
        start: Int,
        end: Int,
        weekType: WeekType = WeekType.EVERY,
        location: String = "",
        deletedAt: Long? = null,
    ) = ClassSession(
        id = id,
        courseId = courseId,
        dayOfWeek = day,
        startTime = start,
        endTime = end,
        location = location,
        weekType = weekType,
        createdAt = 0L,
        updatedAt = 0L,
        deletedAt = deletedAt,
    )

    private fun exam(id: String, courseId: String, date: LocalDate, startTime: Int, location: String = "") = Assessment(
        id = id,
        courseId = courseId,
        type = AssessmentType.MIDTERM,
        title = "میان‌ترم",
        date = date.atStartOfDay(zone).toInstant().toEpochMilli(),
        startTime = startTime,
        location = location,
        seatNumber = "",
        score = null,
        maxScore = 20.0,
        weight = 40.0,
        createdAt = 0L,
        updatedAt = 0L,
    )

    private fun task(id: String, title: String, deadline: Long?, notes: String = "", done: Boolean = false) = StudyTask(
        id = id,
        title = title,
        notes = notes,
        deadline = deadline,
        isDone = done,
        createdAt = 0L,
        updatedAt = 0L,
    )

    @Test
    fun `class starts on the requested academic weekday and repeats weekly`() {
        val courses = listOf(course("c1", "ریاضی"))
        val ics = IcsCalendarBuilder.build(
            sessions = listOf(session("s1", "c1", day = 0, start = 540, end = 630, location = "A1")),
            courses = courses,
            assessments = emptyList(),
            tasks = emptyList(),
            nowMillis = now,
            zone = zone,
        )
        // Saturday (academic index 0) is today, so the first occurrence is today at 09:00.
        assertTrue(ics.contains("DTSTART:20261205T090000\r\n"))
        assertTrue(ics.contains("DTEND:20261205T103000\r\n"))
        assertTrue(ics.contains("RRULE:FREQ=WEEKLY;COUNT=16\r\n"))
        assertTrue(ics.contains("LOCATION:A1\r\n"))
    }

    @Test
    fun `sunday session starts the next day and odd weeks use interval 2`() {
        val ics = IcsCalendarBuilder.build(
            sessions = listOf(session("s2", "c1", day = 1, start = 600, end = 690, weekType = WeekType.ODD)),
            courses = listOf(course("c1", "x")),
            assessments = emptyList(),
            tasks = emptyList(),
            nowMillis = now,
            zone = zone,
        )
        assertTrue(ics.contains("DTSTART:20261206T100000\r\n"))
        assertTrue(ics.contains("RRULE:FREQ=WEEKLY;INTERVAL=2;COUNT=8\r\n"))
    }

    @Test
    fun `exams become two hour events and tasks become VTODOs with UTC due`() {
        val examDate = LocalDate.of(2026, 12, 20)
        val deadline = now + 24L * 60 * 60 * 1000
        val ics = IcsCalendarBuilder.build(
            sessions = emptyList(),
            courses = listOf(course("c1", "ریاضی")),
            assessments = listOf(exam("e1", "c1", examDate, startTime = 540, location = "Hall, 2")),
            tasks = listOf(task("t1", "تحویل پروژه", deadline, notes = "a;b")),
            nowMillis = now,
            zone = zone,
        )
        assertTrue(ics.contains("DTSTART:20261220T090000\r\n"))
        assertTrue(ics.contains("DTEND:20261220T110000\r\n"))
        assertTrue(ics.contains("LOCATION:Hall\\, 2\r\n"))
        assertTrue(ics.contains("BEGIN:VTODO"))
        assertTrue(ics.contains("DUE:20261206T100000Z\r\n"))
        assertTrue(ics.contains("DESCRIPTION:a\\;b\r\n"))
        assertTrue(ics.contains("STATUS:NEEDS-ACTION\r\n"))
    }

    @Test
    fun `deleted items, items of deleted courses and tasks without deadline are skipped`() {
        val ics = IcsCalendarBuilder.build(
            sessions = listOf(
                session("gone", "c1", day = 0, start = 540, end = 600, deletedAt = 5L),
                session("orphan", "missing", day = 0, start = 540, end = 600),
            ),
            courses = listOf(course("c1", "x"), course("c2", "y", deletedAt = 3L)),
            assessments = listOf(exam("e-old", "c2", LocalDate.of(2026, 12, 20), 540)),
            tasks = listOf(task("t-none", "بدون مهلت", deadline = null)),
            nowMillis = now,
            zone = zone,
        )
        assertFalse(ics.contains("BEGIN:VEVENT"))
        assertFalse(ics.contains("BEGIN:VTODO"))
        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"))
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"))
    }

    @Test
    fun `escaping and folding keep long multibyte lines within 75 octets`() {
        assertEquals("a\\,b\\;c\\\\d\\ne", IcsCalendarBuilder.escapeText("a,b;c\\d\ne"))

        val folded = IcsCalendarBuilder.foldLine("SUMMARY:" + "ا".repeat(80))
        for (part in folded.split("\r\n")) {
            assertTrue(part.toByteArray(Charsets.UTF_8).size <= 75)
        }
        assertEquals("SUMMARY:" + "ا".repeat(80), folded.replace("\r\n ", ""))
    }
}
