package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.Semester
import com.thepoo7an.unimate.domain.model.StudyTask
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.usecase.ComputeSemesterIntelligenceUseCase
import com.thepoo7an.unimate.domain.usecase.TimelineItemType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ComputeSemesterIntelligenceUseCaseTest {

    private val useCase = ComputeSemesterIntelligenceUseCase()
    private val dayMillis = ComputeSemesterIntelligenceUseCase.DAY_MILLIS

    @Test
    fun `detects academic odd and even week parity and progress`() {
        val start = 1_000_000_000L
        val semester = Semester(
            id = "s1",
            title = "پاییز ۱۴۰۵",
            startDate = start,
            endDate = start + 100 * dayMillis,
            isActive = true,
            createdAt = start,
            updatedAt = start
        )

        val week1 = useCase.compute(
            activeSemester = semester,
            allCourses = emptyList(),
            sessions = emptyList(),
            assessments = emptyList(),
            tasks = emptyList(),
            nowMillis = start + 2 * dayMillis,
            todayStartMillis = start + 2 * dayMillis,
            todayDayIndex = 2,
            semesterStartDayMillis = start
        )
        assertEquals(1, week1.academicWeekNumber)
        assertEquals(WeekType.ODD, week1.academicWeekParity)
        assertTrue(week1.semesterProgressFraction in 0.01f..0.05f)

        val week2 = useCase.compute(
            activeSemester = semester,
            allCourses = emptyList(),
            sessions = emptyList(),
            assessments = emptyList(),
            tasks = emptyList(),
            nowMillis = start + 8 * dayMillis,
            todayStartMillis = start + 8 * dayMillis,
            todayDayIndex = 1,
            semesterStartDayMillis = start
        )
        assertEquals(2, week2.academicWeekNumber)
        assertEquals(WeekType.EVEN, week2.academicWeekParity)
    }

    @Test
    fun `detects tight exam clusters within 48 hours and skips distant exams`() {
        val start = 10_000_000_000L
        val semester = Semester("s1", "1405-1", start, start + 100 * dayMillis, true, start, start)
        val c1 = Course("c1", "s1", "CS1", "ساختمان داده", 3, CourseType.THEORY, "", CourseStatus.IN_PROGRESS, null, true, start, start)
        val c2 = Course("c2", "s1", "CS2", "سیستم‌عامل", 3, CourseType.THEORY, "", CourseStatus.IN_PROGRESS, null, true, start, start)

        val closeExams = listOf(
            Assessment("e1", "c1", AssessmentType.FINAL, "پایان‌ترم ۱", start + 2 * dayMillis, 540, "سالن A", "12", null, 20.0, 100.0, start, start),
            Assessment("e2", "c2", AssessmentType.FINAL, "پایان‌ترم ۲", start + 3 * dayMillis, 540, "سالن B", "5", null, 20.0, 100.0, start, start)
        )

        val closeResult = useCase.compute(
            activeSemester = semester,
            allCourses = listOf(c1, c2),
            sessions = emptyList(),
            assessments = closeExams,
            tasks = emptyList(),
            nowMillis = start,
            todayStartMillis = start,
            todayDayIndex = 0,
            semesterStartDayMillis = start
        )
        assertNotNull(closeResult.examClusterAlert)
        assertEquals(24, closeResult.examClusterAlert!!.hoursBetween)
        assertEquals(1, closeResult.examClusterAlert!!.clusteredPairCount)

        val farExams = listOf(
            closeExams[0],
            closeExams[1].copy(date = start + 6 * dayMillis)
        )
        val farResult = useCase.compute(
            activeSemester = semester,
            allCourses = listOf(c1, c2),
            sessions = emptyList(),
            assessments = farExams,
            tasks = emptyList(),
            nowMillis = start,
            todayStartMillis = start,
            todayDayIndex = 0,
            semesterStartDayMillis = start
        )
        assertNull(farResult.examClusterAlert)
    }

    @Test
    fun `smart timeline unifies matching parity classes, upcoming exams, and pending tasks sorted chronologically`() {
        val todayStart = 50_000_000_000L
        val semesterStart = todayStart - 7 * dayMillis // Week 2 -> EVEN week
        val semester = Semester("s1", "1405-1", semesterStart, todayStart + 60 * dayMillis, true, semesterStart, semesterStart)
        val course = Course("c1", "s1", "CS1", "پایگاه داده", 3, CourseType.THEORY, "", CourseStatus.IN_PROGRESS, null, true, semesterStart, semesterStart)

        val sessions = listOf(
            ClassSession("s_even", "c1", 0, 480, 570, "کلاس ۲۰۱", WeekType.EVEN, semesterStart, semesterStart),
            ClassSession("s_odd", "c1", 0, 600, 690, "کلاس ۲۰۲", WeekType.ODD, semesterStart, semesterStart)
        )
        val exams = listOf(
            Assessment("e1", "c1", AssessmentType.QUIZ, "کوییز ۱", todayStart + dayMillis, 600, "آمفی‌تئاتر", "", null, 20.0, 20.0, semesterStart, semesterStart)
        )
        val tasks = listOf(
            StudyTask("t1", "c1", "تحویل پروژه", "", todayStart + 10 * 3_600_000L, isDone = false, reminderMinutesBefore = 60, semesterStart, semesterStart),
            StudyTask("t_done", "c1", "انجام‌شده", "", todayStart + 5 * 3_600_000L, isDone = true, reminderMinutesBefore = null, semesterStart, semesterStart)
        )

        val result = useCase.compute(
            activeSemester = semester,
            allCourses = listOf(course),
            sessions = sessions,
            assessments = exams,
            tasks = tasks,
            nowMillis = todayStart + 7 * 3_600_000L, // 07:00
            todayStartMillis = todayStart,
            todayDayIndex = 0,
            semesterStartDayMillis = semesterStart
        )

        assertEquals(WeekType.EVEN, result.academicWeekParity)
        assertEquals(3, result.smartTimeline.size)
        // 08:00 class -> 10:00 task -> tomorrow 10:00 exam (ODD class is filtered out on EVEN week)
        assertEquals(TimelineItemType.CLASS, result.smartTimeline[0].type)
        assertEquals(TimelineItemType.TASK, result.smartTimeline[1].type)
        assertEquals(TimelineItemType.EXAM, result.smartTimeline[2].type)
    }
}
