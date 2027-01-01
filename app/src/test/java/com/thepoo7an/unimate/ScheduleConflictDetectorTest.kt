package com.thepoo7an.unimate

import com.thepoo7an.unimate.data.ai.CourseCatalogMatcher
import com.thepoo7an.unimate.data.ai.ExtractedCourseDto
import com.thepoo7an.unimate.data.ai.ExtractedSchedulePayload
import com.thepoo7an.unimate.data.ai.ScheduleConflictDetector
import com.thepoo7an.unimate.data.ai.ScheduleExamEntry
import com.thepoo7an.unimate.data.ai.ScheduleSessionEntry
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.planning.MajorCatalogCourse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ScheduleConflictDetectorTest {

    private val zone = ZoneId.of("UTC")

    @Test
    fun detectsOverlappingWeeklySessionsAndRespectsOddEvenAlternation() {
        val sessions = listOf(
            ScheduleSessionEntry("a", "ریاضی ۱", dayOfWeek = 0, startMinutes = 8 * 60, endMinutes = 10 * 60, weekType = WeekType.EVERY),
            ScheduleSessionEntry("b", "فیزیک ۱", dayOfWeek = 0, startMinutes = 9 * 60, endMinutes = 11 * 60, weekType = WeekType.EVERY),
            // Back-to-back session should NOT conflict.
            ScheduleSessionEntry("c", "برنامه‌سازی", dayOfWeek = 0, startMinutes = 11 * 60, endMinutes = 12 * 60 + 30, weekType = WeekType.EVERY),
            // Opposite parity slots should NOT conflict with each other.
            ScheduleSessionEntry("d", "آز فیزیک", dayOfWeek = 2, startMinutes = 14 * 60, endMinutes = 16 * 60, weekType = WeekType.ODD),
            ScheduleSessionEntry("e", "آز مدار", dayOfWeek = 2, startMinutes = 14 * 60, endMinutes = 16 * 60, weekType = WeekType.EVEN)
        )

        val report = ScheduleConflictDetector.detect(sessions, emptyList(), zone)
        assertEquals(1, report.sessionConflicts.size)
        assertEquals(setOf("a", "b"), report.conflictingSessionIds)
        assertFalse("c" in report.conflictingSessionIds)
        assertFalse("d" in report.conflictingSessionIds)
        assertFalse("e" in report.conflictingSessionIds)
    }

    @Test
    fun detectsExamConflictsWithinTwoHoursOnSameDay() {
        val day1 = LocalDate.of(2027, 1, 15).atStartOfDay(zone).toInstant().toEpochMilli()
        val day2 = LocalDate.of(2027, 1, 16).atStartOfDay(zone).toInstant().toEpochMilli()

        val exams = listOf(
            ScheduleExamEntry("e1", "ساختمان داده‌ها", day1, 9 * 60),
            ScheduleExamEntry("e2", "مدار منطقی", day1, 10 * 60 + 30), // 90 min apart -> conflict
            ScheduleExamEntry("e3", "زبان تخصصی", day1, 14 * 60), // 3.5 hr after e2 -> ok
            ScheduleExamEntry("e4", "ریاضی مهندسی", day2, 9 * 60) // next day -> ok
        )

        val report = ScheduleConflictDetector.detect(emptyList(), exams, zone)
        assertEquals(1, report.examConflicts.size)
        assertEquals(setOf("e1", "e2"), report.conflictingExamIds)
        assertTrue(report.hasConflicts)
        assertFalse("e3" in report.conflictingExamIds)
        assertFalse("e4" in report.conflictingExamIds)
    }

    @Test
    fun catalogMatcherReportsExactMatchedIndices() {
        val catalog = listOf(
            MajorCatalogCourse(
                code = "40101",
                nameFa = "ساختمان داده‌ها",
                nameEn = "Data Structures",
                units = 3,
                type = CourseType.THEORY,
                recommendedTerm = 3
            )
        )
        val payload = ExtractedSchedulePayload(
            courses = listOf(
                ExtractedCourseDto(name = "ساختمان دادد", units = 2),
                ExtractedCourseDto(name = "کارگاه ناشناخته", units = 1)
            )
        )
        val aligned = CourseCatalogMatcher.alignPayload(payload, catalog)
        assertEquals(1, aligned.matchedCourseCount)
        assertEquals(setOf(0), aligned.matchedCourseIndices)
    }
}
