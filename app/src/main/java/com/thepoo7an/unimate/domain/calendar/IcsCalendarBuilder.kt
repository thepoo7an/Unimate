package com.thepoo7an.unimate.domain.calendar

import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.StudyTask
import com.thepoo7an.unimate.domain.model.WeekType
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/**
 * Builds an iCalendar (.ics) document. Mirrors `buildIcs` in web/js/planning.js.
 *
 * - Classes repeat weekly for one semester (16 weeks; 8 for odd/even, with INTERVAL=2).
 *   Times are floating local time, so the phone's own zone applies on import.
 * - Exams are 2-hour events. Tasks with a deadline become VTODOs in UTC.
 * - Deleted items and items whose course is missing or deleted are skipped.
 */
object IcsCalendarBuilder {

    private const val SEMESTER_WEEKS = 16
    private const val EXAM_DURATION_MINUTES = 120L
    private const val PRODID = "-//UniMate//Android//FA"

    // Saturday-first academic index -> java.time day (0 = Saturday .. 6 = Friday).
    private val ACADEMIC_DAYS = listOf(
        DayOfWeek.SATURDAY,
        DayOfWeek.SUNDAY,
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )

    private val LOCAL_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
    private val UTC_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)

    fun build(
        sessions: List<ClassSession>,
        courses: List<Course>,
        assessments: List<Assessment>,
        tasks: List<StudyTask>,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): String {
        val activeCourses = courses.filter { it.deletedAt == null }.associateBy { it.id }
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val stamp = UTC_FORMAT.format(Instant.ofEpochMilli(nowMillis))
        val lines = mutableListOf(
            "BEGIN:VCALENDAR",
            "VERSION:2.0",
            "PRODID:$PRODID",
            "CALSCALE:GREGORIAN",
            "METHOD:PUBLISH",
        )

        for (s in sessions) {
            if (s.deletedAt != null) continue
            val course = activeCourses[s.courseId] ?: continue
            val day = ACADEMIC_DAYS.getOrNull(s.dayOfWeek) ?: continue
            val first = today.with(TemporalAdjusters.nextOrSame(day))
            val start = first.atStartOfDay().plusMinutes(s.startTime.toLong())
            val end = first.atStartOfDay().plusMinutes(s.endTime.toLong())
            val odd = s.weekType == WeekType.ODD || s.weekType == WeekType.EVEN
            val rule = if (odd) {
                "FREQ=WEEKLY;INTERVAL=2;COUNT=${SEMESTER_WEEKS / 2}"
            } else {
                "FREQ=WEEKLY;COUNT=$SEMESTER_WEEKS"
            }
            lines += "BEGIN:VEVENT"
            lines += "UID:class-${s.id}@unimate.android"
            lines += "DTSTAMP:$stamp"
            lines += "DTSTART:${LOCAL_FORMAT.format(start)}"
            lines += "DTEND:${LOCAL_FORMAT.format(end)}"
            lines += "RRULE:$rule"
            lines += "SUMMARY:${escapeText(course.name)}"
            if (s.location.isNotBlank()) lines += "LOCATION:${escapeText(s.location)}"
            lines += "END:VEVENT"
        }

        for (e in assessments) {
            if (e.deletedAt != null) continue
            val course = activeCourses[e.courseId] ?: continue
            val start = Instant.ofEpochMilli(e.date).atZone(zone).toLocalDate()
                .atStartOfDay()
                .plusMinutes(e.startTime.toLong())
            val end = start.plusMinutes(EXAM_DURATION_MINUTES)
            lines += "BEGIN:VEVENT"
            lines += "UID:exam-${e.id}@unimate.android"
            lines += "DTSTAMP:$stamp"
            lines += "DTSTART:${LOCAL_FORMAT.format(start)}"
            lines += "DTEND:${LOCAL_FORMAT.format(end)}"
            lines += "SUMMARY:${escapeText("${course.name}: ${e.title}")}"
            if (e.location.isNotBlank()) lines += "LOCATION:${escapeText(e.location)}"
            lines += "END:VEVENT"
        }

        for (t in tasks) {
            if (t.deletedAt != null) continue
            val deadline = t.deadline ?: continue
            lines += "BEGIN:VTODO"
            lines += "UID:task-${t.id}@unimate.android"
            lines += "DTSTAMP:$stamp"
            lines += "DUE:${UTC_FORMAT.format(Instant.ofEpochMilli(deadline))}"
            lines += "SUMMARY:${escapeText(t.title)}"
            if (t.notes.isNotBlank()) lines += "DESCRIPTION:${escapeText(t.notes)}"
            lines += "STATUS:${if (t.isDone) "COMPLETED" else "NEEDS-ACTION"}"
            lines += "END:VTODO"
        }

        lines += "END:VCALENDAR"
        return lines.joinToString(separator = "") { foldLine(it) + "\r\n" }
    }

    /** RFC 5545 TEXT escaping: backslash, semicolon, comma, newline. */
    internal fun escapeText(value: String): String =
        value.replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace(Regex("\r\n|\r|\n")) { "\\n" }

    /** Folds to at most 75 UTF-8 octets per line; continuation lines start with a space. */
    internal fun foldLine(line: String): String {
        val pieces = mutableListOf<StringBuilder>(StringBuilder())
        var bytes = 0
        var i = 0
        while (i < line.length) {
            val cp = line.codePointAt(i)
            val glyph = String(Character.toChars(cp))
            val size = glyph.toByteArray(Charsets.UTF_8).size
            val limit = if (pieces.size == 1) 75 else 74
            if (bytes + size > limit) {
                pieces += StringBuilder()
                bytes = 0
            }
            pieces.last().append(glyph)
            bytes += size
            i += Character.charCount(cp)
        }
        return pieces.joinToString(separator = "\r\n ") { it.toString() }
    }
}
