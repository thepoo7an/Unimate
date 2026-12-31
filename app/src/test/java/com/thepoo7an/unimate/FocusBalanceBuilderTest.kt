package com.thepoo7an.unimate

import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.planning.FocusBalanceBuilder
import com.thepoo7an.unimate.domain.planning.FocusCourseTotal
import com.thepoo7an.unimate.domain.planning.FocusSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class FocusBalanceBuilderTest {

    @Test
    fun `identifies top studied course and neglected high-unit course`() {
        val courses = listOf(
            Course(
                id = "c1", semesterId = "s1", code = "CE101", name = "Algorithms",
                units = 4, type = CourseType.THEORY, instructor = "",
                status = CourseStatus.IN_PROGRESS, finalGrade = null, countInGpa = true,
                createdAt = 0L, updatedAt = 0L
            ),
            Course(
                id = "c2", semesterId = "s1", code = "MATH101", name = "Calculus",
                units = 3, type = CourseType.THEORY, instructor = "",
                status = CourseStatus.IN_PROGRESS, finalGrade = null, countInGpa = true,
                createdAt = 0L, updatedAt = 0L
            ),
            Course(
                id = "c3", semesterId = "s1", code = "GEN101", name = "Literature",
                units = 2, type = CourseType.THEORY, instructor = "",
                status = CourseStatus.IN_PROGRESS, finalGrade = null, countInGpa = true,
                createdAt = 0L, updatedAt = 0L
            )
        )
        val summary = FocusSummary(
            todayMinutes = 60,
            weekMinutes = 120,
            totalMinutes = 240,
            perCourse = listOf(
                FocusCourseTotal("c2", 100),
                FocusCourseTotal("c3", 20)
            )
        )

        val balance = FocusBalanceBuilder.build(courses, summary)
        assertEquals("c2", balance.topCourse?.courseId)
        assertEquals("c1", balance.neglectedCourse?.courseId)
        assertEquals(120, balance.totalWeekMinutes)
    }
}
