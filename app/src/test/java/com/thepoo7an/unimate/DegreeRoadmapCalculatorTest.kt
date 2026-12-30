package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.planning.DegreeCategory
import com.thepoo7an.unimate.domain.planning.DegreeRoadmapCalculator
import com.thepoo7an.unimate.domain.planning.DegreeRoadmapTargets
import com.thepoo7an.unimate.domain.planning.PrerequisiteRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DegreeRoadmapCalculatorTest {

    private fun course(
        id: String,
        name: String,
        units: Int,
        status: CourseStatus
    ) = Course(
        id = id,
        semesterId = "sem-1",
        code = "",
        name = name,
        units = units,
        type = CourseType.THEORY,
        instructor = "",
        status = status,
        finalGrade = if (status == CourseStatus.PASSED) 16.0 else null,
        countInGpa = true,
        createdAt = 0L,
        updatedAt = 0L
    )

    @Test
    fun `computes passed in-progress remaining and deduplicates retakes`() {
        val courses = listOf(
            course("1", "ریاضی عمومی ۱", 3, CourseStatus.PASSED),
            course("2", "ریاضی عمومی ۱", 3, CourseStatus.PASSED), // Retake should not double-count
            course("3", "برنامه‌سازی پیشرفته", 3, CourseStatus.IN_PROGRESS),
            course("4", "فیزیک ۱", 3, CourseStatus.FAILED),
            course("5", "اندیشه اسلامی", 2, CourseStatus.DROPPED)
        )
        val assignments = mapOf(
            "1" to DegreeCategory.BASIC,
            "2" to DegreeCategory.BASIC,
            "3" to DegreeCategory.CORE,
            "4" to DegreeCategory.BASIC
        )
        val targets = DegreeRoadmapTargets(generalUnits = 10, basicUnits = 10, coreUnits = 10, specializedUnits = 10)
        val summary = DegreeRoadmapCalculator.compute(courses, assignments, targets, emptyList())

        assertEquals(3, summary.totalPassedUnits)
        assertEquals(3, summary.totalInProgressUnits)
        assertEquals(40, summary.totalTargetUnits)
        assertEquals(37, summary.totalRemainingUnits)
        assertEquals(2, summary.estimatedRemainingSemesters)
        assertEquals(3, summary.categories.first { it.category == DegreeCategory.BASIC }.passedUnits)
        assertEquals(7, summary.categories.first { it.category == DegreeCategory.BASIC }.remainingUnits)
        assertEquals(3, summary.categories.first { it.category == DegreeCategory.CORE }.inProgressUnits)
    }

    @Test
    fun `evaluates prerequisite rules using normalized Persian matching`() {
        val courses = listOf(
            course("1", "رياضي عمومي ١", 3, CourseStatus.PASSED), // Arabic yeh + Persian digit
            course("2", "ساختمان داده", 3, CourseStatus.IN_PROGRESS)
        )
        val rules = listOf(
            PrerequisiteRule("r1", "معادلات دیفرانسیل", "ریاضی عمومی 1"),
            PrerequisiteRule("r2", "طراحی الگوریتم", "ساختمان داده")
        )

        val summary = DegreeRoadmapCalculator.compute(
            courses,
            emptyMap(),
            DegreeRoadmapTargets.IAU_ENGINEERING,
            rules
        )

        assertTrue(summary.prerequisites.first { it.rule.id == "r1" }.isMet)
        assertFalse(summary.prerequisites.first { it.rule.id == "r2" }.isMet)
    }
}
