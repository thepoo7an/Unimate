package com.thepoo7an.unimate.domain.planning

import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.search.GlobalSearch

enum class AcademicStanding {
    PROBATION,   // GPA < 12 -> max 14 units
    REGULAR,     // 12 <= GPA < 17 -> max 20 units
    HONOR_ROLL,  // GPA >= 17 -> max 24 units
    FINAL_TERM   // Graduation term -> max 24 units
}

data class PlannerCandidateCourse(
    val course: MajorCatalogCourse,
    val isOverdue: Boolean,
    val isNextTerm: Boolean,
    val isUnlocked: Boolean,
    val missingPrerequisites: List<String>
)

data class NextTermPlanSummary(
    val creditLimit: Int,
    val standing: AcademicStanding,
    val selectedUnits: Int,
    val remainingUnits: Int,
    val isOverLimit: Boolean,
    val candidates: List<PlannerCandidateCourse>
)

/**
 * Next-Term Registration Planner enforcing Iranian university credit ceilings based on GPA
 * standing (14 probation / 20 regular / 24 honor roll or final term) and prerequisite checks.
 */
object NextTermPlannerCalculator {

    const val PROBATION_LIMIT = 14
    const val REGULAR_LIMIT = 20
    const val HONOR_LIMIT = 24

    fun creditLimitForGpa(
        gpa: Double?,
        isFinalTerm: Boolean,
        probationThreshold: Double = 12.0,
        honorThreshold: Double = 17.0
    ): Pair<Int, AcademicStanding> {
        if (isFinalTerm) return HONOR_LIMIT to AcademicStanding.FINAL_TERM
        if (gpa == null || !gpa.isFinite()) return REGULAR_LIMIT to AcademicStanding.REGULAR
        return when {
            gpa < probationThreshold -> PROBATION_LIMIT to AcademicStanding.PROBATION
            gpa >= honorThreshold -> HONOR_LIMIT to AcademicStanding.HONOR_ROLL
            else -> REGULAR_LIMIT to AcademicStanding.REGULAR
        }
    }

    fun buildCandidates(
        major: ResolvedMajorChart,
        currentTerm: Int,
        allCourses: List<Course>,
        language: AppLanguage
    ): List<PlannerCandidateCourse> {
        val nextTerm = (currentTerm + 1).coerceAtMost(8)
        val clearedNames = allCourses
            .filter {
                it.deletedAt == null &&
                    (it.status == CourseStatus.PASSED || it.status == CourseStatus.IN_PROGRESS)
            }
            .map { GlobalSearch.normalize(it.name) }
            .toSet()

        return major.courses
            .filterNot { MajorCatalogHelper.isAlreadyAdded(it, clearedNames) }
            .map { course ->
                val missing = course.prerequisiteCodes.mapNotNull { code ->
                    val req = major.courseByCode(code) ?: return@mapNotNull null
                    if (MajorCatalogHelper.isAlreadyAdded(req, clearedNames)) null
                    else req.displayName(language)
                }
                PlannerCandidateCourse(
                    course = course,
                    isOverdue = course.recommendedTerm <= currentTerm,
                    isNextTerm = course.recommendedTerm == nextTerm,
                    isUnlocked = missing.isEmpty(),
                    missingPrerequisites = missing
                )
            }
            .sortedWith(
                compareByDescending<PlannerCandidateCourse> { it.isOverdue }
                    .thenByDescending { it.isNextTerm }
                    .thenByDescending { it.isUnlocked }
                    .thenBy { it.course.recommendedTerm }
                    .thenBy { it.course.code }
            )
    }

    fun summarize(
        major: ResolvedMajorChart,
        currentTerm: Int,
        allCourses: List<Course>,
        selectedCodes: Set<String>,
        gpa: Double?,
        isFinalTerm: Boolean,
        language: AppLanguage,
        probationThreshold: Double = 12.0
    ): NextTermPlanSummary {
        val (limit, standing) = creditLimitForGpa(gpa, isFinalTerm, probationThreshold)
        val candidates = buildCandidates(major, currentTerm, allCourses, language)
        val selectedUnits = candidates
            .filter { it.course.code in selectedCodes }
            .sumOf { it.course.units }
        return NextTermPlanSummary(
            creditLimit = limit,
            standing = standing,
            selectedUnits = selectedUnits,
            remainingUnits = limit - selectedUnits,
            isOverLimit = selectedUnits > limit,
            candidates = candidates
        )
    }
}
