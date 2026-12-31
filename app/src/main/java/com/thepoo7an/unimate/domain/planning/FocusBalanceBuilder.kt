package com.thepoo7an.unimate.domain.planning

import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus

data class CourseFocusBalance(
    val courseId: String,
    val courseName: String,
    val units: Int,
    val weekMinutes: Int,
    val shareFraction: Float,
    val expectedFraction: Float
) {
    val isNeglected: Boolean
        get() = weekMinutes == 0 || shareFraction < expectedFraction * 0.4f
}

data class FocusBalanceSnapshot(
    val totalWeekMinutes: Int,
    val topCourse: CourseFocusBalance?,
    val neglectedCourse: CourseFocusBalance?,
    val items: List<CourseFocusBalance>
) {
    companion object {
        val EMPTY = FocusBalanceSnapshot(0, null, null, emptyList())
    }
}

/**
 * Compares the student's last 7 days of Pomodoro focus minutes per course against
 * each active course's credit-unit weight so high-unit neglected courses surface early.
 */
object FocusBalanceBuilder {

    fun build(
        activeCourses: List<Course>,
        focusSummary: FocusSummary
    ): FocusBalanceSnapshot {
        val eligible = activeCourses.filter {
            it.deletedAt == null &&
                it.status == CourseStatus.IN_PROGRESS &&
                it.units > 0
        }
        if (eligible.isEmpty()) return FocusBalanceSnapshot.EMPTY

        val totalUnits = eligible.sumOf { it.units }.coerceAtLeast(1)
        val minutesByCourse = focusSummary.perCourse
            .filter { it.courseId != null }
            .associate { it.courseId!! to it.minutes }

        val totalWeekMinutes = focusSummary.weekMinutes.coerceAtLeast(0)
        val items = eligible.map { course ->
            val minutes = minutesByCourse[course.id] ?: 0
            val share = if (totalWeekMinutes > 0) minutes.toFloat() / totalWeekMinutes else 0f
            val expected = course.units.toFloat() / totalUnits
            CourseFocusBalance(
                courseId = course.id,
                courseName = course.name,
                units = course.units,
                weekMinutes = minutes,
                shareFraction = share,
                expectedFraction = expected
            )
        }.sortedWith(compareByDescending<CourseFocusBalance> { it.weekMinutes }.thenByDescending { it.units })

        val top = items.firstOrNull { it.weekMinutes > 0 }
        val neglected = items
            .filter { it.isNeglected }
            .maxWithOrNull(compareBy<CourseFocusBalance> { it.units }.thenBy { it.weekMinutes })

        return FocusBalanceSnapshot(
            totalWeekMinutes = totalWeekMinutes,
            topCourse = top,
            neglectedCourse = neglected,
            items = items
        )
    }
}
