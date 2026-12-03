package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.model.RepeatedCoursePolicy
import com.thepoo7an.unimate.domain.model.Semester
import com.thepoo7an.unimate.domain.usecase.CalculateGpaUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculateGpaUseCaseTest {

    private val useCase = CalculateGpaUseCase()

    private fun semester(id: String, startDate: Long) = Semester(
        id = id,
        title = id,
        startDate = startDate,
        endDate = startDate + 10_000_000L,
        isActive = false,
        createdAt = startDate,
        updatedAt = startDate
    )

    private fun course(
        id: String,
        semesterId: String,
        code: String,
        name: String,
        units: Int,
        status: CourseStatus,
        grade: Double?,
        countInGpa: Boolean = true,
        createdAt: Long = 1_000L
    ) = Course(
        id = id,
        semesterId = semesterId,
        code = code,
        name = name,
        units = units,
        type = CourseType.THEORY,
        instructor = "",
        status = status,
        finalGrade = grade,
        countInGpa = countInGpa,
        createdAt = createdAt,
        updatedAt = createdAt
    )

    @Test
    fun `semester gpa excludes in-progress, dropped, and countInGpa false courses`() {
        val rules = GradingRules(probationThreshold = 12.0)
        val courses = listOf(
            course("c1", "s1", "CS101", "برنامه‌سازی", 3, CourseStatus.PASSED, 18.0),
            course("c2", "s1", "MATH101", "ریاضی", 3, CourseStatus.FAILED, 8.0),
            course("c3", "s1", "PHYS101", "فیزیک", 3, CourseStatus.IN_PROGRESS, 20.0),
            course("c4", "s1", "CHEM101", "شیمی", 3, CourseStatus.DROPPED, 19.0),
            course("c5", "s1", "PE101", "تربیت بدنی", 1, CourseStatus.PASSED, 20.0, countInGpa = false)
        )

        val summary = useCase.calculateSemesterGpa(courses, rules)
        assertEquals(13.0, summary.gpa!!, 0.0001)
        assertEquals(6, summary.gradedUnits)
        assertEquals(2, summary.gradedCourseCount)
        assertFalse(summary.isProbation)
    }

    @Test
    fun `probation warning triggers when semester gpa is below threshold`() {
        val rules = GradingRules(probationThreshold = 12.0)
        val courses = listOf(
            course("c1", "s1", "CS101", "ساختمان داده", 3, CourseStatus.PASSED, 11.5),
            course("c2", "s1", "CS102", "مدار منطقی", 3, CourseStatus.FAILED, 9.5)
        )
        val summary = useCase.calculateSemesterGpa(courses, rules)
        assertEquals(10.5, summary.gpa!!, 0.0001)
        assertTrue(summary.isProbation)
    }

    @Test
    fun `empty or ungraded courses produce null gpa and no probation`() {
        val summary = useCase.calculateSemesterGpa(
            courses = listOf(
                course("c1", "s1", "CS101", "الگوریتم", 3, CourseStatus.IN_PROGRESS, null)
            ),
            gradingRules = GradingRules()
        )
        assertNull(summary.gpa)
        assertEquals(0, summary.gradedUnits)
        assertFalse(summary.isProbation)
    }

    @Test
    fun `cumulative gpa applies latest vs best policy for repeated courses`() {
        val sem1 = semester("s1", startDate = 100L)
        val sem2 = semester("s2", startDate = 200L)
        val allCourses = listOf(
            // Taken in sem1 with 18.0, retaken in sem2 with 14.0 (e.g. different grade scenario)
            course("c1", "s1", "MATH101", "ریاضی ۱", 3, CourseStatus.PASSED, 18.0, createdAt = 100L),
            course("c2", "s2", "math101", "ریاضی ۱", 3, CourseStatus.PASSED, 14.0, createdAt = 200L),
            // Another course by name only
            course("c3", "s1", "", "اندیشه اسلامی", 2, CourseStatus.FAILED, 8.0, createdAt = 110L),
            course("c4", "s2", "", "اندیشه اسلامی", 2, CourseStatus.PASSED, 16.0, createdAt = 210L)
        )

        val latestSummary = useCase.calculateCumulativeGpa(
            semesters = listOf(sem1, sem2),
            allCourses = allCourses,
            gradingRules = GradingRules(repeatedCoursePolicy = RepeatedCoursePolicy.LATEST)
        )
        // Latest: 14.0 * 3 + 16.0 * 2 = 74 / 5 = 14.8
        assertEquals(14.8, latestSummary.gpa!!, 0.0001)
        assertEquals(5, latestSummary.gradedUnits)

        val bestSummary = useCase.calculateCumulativeGpa(
            semesters = listOf(sem1, sem2),
            allCourses = allCourses,
            gradingRules = GradingRules(repeatedCoursePolicy = RepeatedCoursePolicy.BEST)
        )
        // Best: 18.0 * 3 + 16.0 * 2 = 86 / 5 = 17.2
        assertEquals(17.2, bestSummary.gpa!!, 0.0001)
        assertEquals(5, bestSummary.gradedUnits)
    }

    @Test
    fun `what-if predictor computes predicted semester gpa and course impact`() {
        val sem1 = semester("s1", startDate = 100L)
        val courses = listOf(
            course("c1", "s1", "CS101", "شبکه", 3, CourseStatus.PASSED, 14.0),
            course("c2", "s1", "CS102", "هوش مصنوعی", 3, CourseStatus.IN_PROGRESS, null)
        )

        val overview = useCase.calculateFullOverview(
            semesters = listOf(sem1),
            allCourses = courses,
            selectedSemesterId = "s1",
            gradingRules = GradingRules(),
            hypotheticalGradesByCourseId = mapOf("c2" to 18.0)
        )

        assertEquals(14.0, overview.officialSemester.gpa!!, 0.0001)
        assertEquals(16.0, overview.predictedSemester.gpa!!, 0.0001)
        // Adding c2 (18.0) raised semester GPA from 14.0 to 16.0 -> +2.0 impact
        assertEquals(2.0, overview.semesterImpactByCourseId["c2"]!!, 0.0001)
    }

    @Test
    fun `target gpa solver computes achievable, already achieved, and unachievable targets`() {
        val courses = listOf(
            course("c1", "s1", "CS101", "شبکه", 3, CourseStatus.PASSED, 14.0),
            course("c2", "s1", "CS102", "هوش مصنوعی", 3, CourseStatus.IN_PROGRESS, null)
        )

        val achievable = useCase.calculateTargetSemesterGpa(courses, 16.0, GradingRules())
        assertEquals(com.thepoo7an.unimate.domain.usecase.TargetGpaStatus.ACHIEVABLE, achievable.status)
        assertEquals(18.0, achievable.requiredAverageGrade!!, 0.0001)
        assertEquals(17.0, achievable.maxAchievableGpa!!, 0.0001)

        val unachievable = useCase.calculateTargetSemesterGpa(courses, 18.0, GradingRules())
        assertEquals(com.thepoo7an.unimate.domain.usecase.TargetGpaStatus.UNACHIEVABLE, unachievable.status)
        assertEquals(22.0, unachievable.requiredAverageGrade!!, 0.0001)

        val highCompleted = listOf(
            course("c1", "s1", "CS101", "شبکه", 4, CourseStatus.PASSED, 20.0),
            course("c2", "s1", "CS102", "هوش مصنوعی", 2, CourseStatus.IN_PROGRESS, null)
        )
        val alreadyMet = useCase.calculateTargetSemesterGpa(highCompleted, 12.0, GradingRules())
        assertEquals(com.thepoo7an.unimate.domain.usecase.TargetGpaStatus.ALREADY_ACHIEVED, alreadyMet.status)
        assertEquals(0.0, alreadyMet.requiredAverageGrade!!, 0.0001)

        val noRemaining = useCase.calculateTargetSemesterGpa(
            courses = listOf(course("c1", "s1", "CS101", "شبکه", 3, CourseStatus.PASSED, 15.0)),
            targetGpa = 16.0,
            gradingRules = GradingRules()
        )
        assertEquals(com.thepoo7an.unimate.domain.usecase.TargetGpaStatus.NO_REMAINING_COURSES, noRemaining.status)
    }
}
