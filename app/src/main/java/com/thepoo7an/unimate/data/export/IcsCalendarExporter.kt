package com.thepoo7an.unimate.data.export

import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.Semester
import com.thepoo7an.unimate.domain.model.WeekType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/**
 * Pure-Kotlin RFC 5545 iCalendar (`.ics`) exporter for university class sessions (including
 * EVERY / ODD / EVEN weekly recurrence) and scheduled exams/assessments.
 *
 * Compatible with Google Calendar, Android Calendar, Apple Calendar, and Outlook without any
 * cloud permissions or third-party dependencies.
 */
object IcsCalendarExporter {

    private val ICS_LOCAL_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
    private val ICS_UTC_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
    private val ICS_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd")

    fun buildCalendar(
        semester: Semester?,
        courses: List<Course>,
        sessions: List<ClassSession>,
        assessments: List<Assessment>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val courseMap = courses.associateBy { it.id }
        val dtStamp = ICS_UTC_FORMAT.format(Instant.ofEpochMilli(nowMillis).atOffset(ZoneOffset.UTC))

        val semesterStartDate = semester?.startDate?.let {
            Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate()
        } ?: LocalDate.now(zoneId)
        val semesterEndDate = semester?.endDate?.let {
            Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate()
        } ?: semesterStartDate.plusWeeks(16)

        val sb = StringBuilder()
        sb.appendLineCrlf("BEGIN:VCALENDAR")
        sb.appendLineCrlf("VERSION:2.0")
        sb.appendLineCrlf("PRODID:-//UniMate//University Schedule Exporter//FA")
        sb.appendLineCrlf("CALSCALE:GREGORIAN")
        sb.appendLineCrlf("METHOD:PUBLISH")
        if (semester != null && semester.title.isNotBlank()) {
            sb.appendLineCrlf("X-WR-CALNAME:${escapeText(semester.title)}")
        }
        sb.appendLineCrlf("X-WR-TIMEZONE:${zoneId.id}")

        // 1. Recurring class sessions
        for (session in sessions) {
            if (session.deletedAt != null) continue
            val course = courseMap[session.courseId] ?: continue
            val javaDay = academicDayToDayOfWeek(session.dayOfWeek)
            var firstOccurrence = semesterStartDate.with(TemporalAdjusters.nextOrSame(javaDay))
            if (session.weekType == WeekType.EVEN) {
                firstOccurrence = firstOccurrence.plusWeeks(1)
            }
            if (firstOccurrence.isAfter(semesterEndDate)) continue

            val startTime = LocalTime.of((session.startTime.coerceIn(0, 1439)) / 60, (session.startTime.coerceIn(0, 1439)) % 60)
            val endTime = LocalTime.of((session.endTime.coerceIn(0, 1439)) / 60, (session.endTime.coerceIn(0, 1439)) % 60)
            val dtStart = LocalDateTime.of(firstOccurrence, startTime)
            val dtEnd = if (endTime.isAfter(startTime)) LocalDateTime.of(firstOccurrence, endTime) else dtStart.plusMinutes(90)
            val untilUtc = ICS_UTC_FORMAT.format(
                semesterEndDate.atTime(23, 59, 59).atZone(zoneId).toInstant().atOffset(ZoneOffset.UTC)
            )
            val interval = if (session.weekType == WeekType.EVERY) 1 else 2

            val descParts = buildList {
                if (course.instructor.isNotBlank()) add("استاد: ${course.instructor}")
                if (course.code.isNotBlank()) add("کد درس: ${course.code}")
                when (session.weekType) {
                    WeekType.ODD -> add("هفته‌های فرد")
                    WeekType.EVEN -> add("هفته‌های زوج")
                    WeekType.EVERY -> Unit
                }
            }

            sb.appendLineCrlf("BEGIN:VEVENT")
            sb.appendLineCrlf("UID:unimate-class-${escapeText(session.id)}@unimate.local")
            sb.appendLineCrlf("DTSTAMP:$dtStamp")
            sb.appendLineCrlf("DTSTART:${ICS_LOCAL_FORMAT.format(dtStart)}")
            sb.appendLineCrlf("DTEND:${ICS_LOCAL_FORMAT.format(dtEnd)}")
            sb.appendLineCrlf("RRULE:FREQ=WEEKLY;INTERVAL=$interval;BYDAY=${toRruleDay(javaDay)};UNTIL=$untilUtc")
            sb.appendLineCrlf("SUMMARY:${escapeText(course.name)}")
            if (session.location.isNotBlank()) {
                sb.appendLineCrlf("LOCATION:${escapeText(session.location)}")
            }
            if (descParts.isNotEmpty()) {
                sb.appendLineCrlf("DESCRIPTION:${escapeText(descParts.joinToString(" | "))}")
            }
            sb.appendLineCrlf("END:VEVENT")
        }

        // 2. Scheduled exams / assessments
        for (assessment in assessments) {
            if (assessment.deletedAt != null) continue
            val course = courseMap[assessment.courseId] ?: continue
            val localDate = Instant.ofEpochMilli(assessment.date).atZone(zoneId).toLocalDate()
            val title = buildString {
                append(course.name)
                if (assessment.title.isNotBlank()) {
                    append(" — ")
                    append(assessment.title)
                }
            }

            sb.appendLineCrlf("BEGIN:VEVENT")
            sb.appendLineCrlf("UID:unimate-exam-${escapeText(assessment.id)}@unimate.local")
            sb.appendLineCrlf("DTSTAMP:$dtStamp")
            if (assessment.startTime >= 0) {
                val mins = assessment.startTime.coerceIn(0, 1439)
                val dtStart = LocalDateTime.of(localDate, LocalTime.of(mins / 60, mins % 60))
                val dtEnd = dtStart.plusHours(2)
                sb.appendLineCrlf("DTSTART:${ICS_LOCAL_FORMAT.format(dtStart)}")
                sb.appendLineCrlf("DTEND:${ICS_LOCAL_FORMAT.format(dtEnd)}")
            } else {
                sb.appendLineCrlf("DTSTART;VALUE=DATE:${ICS_DATE_FORMAT.format(localDate)}")
                sb.appendLineCrlf("DTEND;VALUE=DATE:${ICS_DATE_FORMAT.format(localDate.plusDays(1))}")
            }
            sb.appendLineCrlf("SUMMARY:${escapeText(title)}")
            if (assessment.location.isNotBlank()) {
                sb.appendLineCrlf("LOCATION:${escapeText(assessment.location)}")
            }
            sb.appendLineCrlf("DESCRIPTION:${escapeText("ارزیابی / امتحان — UniMate")}")
            sb.appendLineCrlf("END:VEVENT")
        }

        sb.appendLineCrlf("END:VCALENDAR")
        return sb.toString()
    }

    /** Maps Saturday-first academic weekday index (0 = Saturday .. 6 = Friday) to [DayOfWeek]. */
    internal fun academicDayToDayOfWeek(dayIndex: Int): DayOfWeek = when (dayIndex) {
        0 -> DayOfWeek.SATURDAY
        1 -> DayOfWeek.SUNDAY
        2 -> DayOfWeek.MONDAY
        3 -> DayOfWeek.TUESDAY
        4 -> DayOfWeek.WEDNESDAY
        5 -> DayOfWeek.THURSDAY
        6 -> DayOfWeek.FRIDAY
        else -> DayOfWeek.SATURDAY
    }

    private fun toRruleDay(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "MO"
        DayOfWeek.TUESDAY -> "TU"
        DayOfWeek.WEDNESDAY -> "WE"
        DayOfWeek.THURSDAY -> "TH"
        DayOfWeek.FRIDAY -> "FR"
        DayOfWeek.SATURDAY -> "SA"
        DayOfWeek.SUNDAY -> "SU"
    }

    /** Escapes RFC 5545 text fields and strips CR/LF to prevent calendar property injection. */
    internal fun escapeText(raw: String): String =
        raw.replace("\\", "\\\\")
            .replace("\r\n", "\\n")
            .replace("\r", "\\n")
            .replace("\n", "\\n")
            .replace(";", "\\;")
            .replace(",", "\\,")

    private fun StringBuilder.appendLineCrlf(line: String) {
        append(line).append("\r\n")
    }
}
