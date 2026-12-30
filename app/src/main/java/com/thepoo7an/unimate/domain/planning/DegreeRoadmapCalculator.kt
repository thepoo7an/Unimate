package com.thepoo7an.unimate.domain.planning

import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.search.GlobalSearch
import kotlinx.serialization.Serializable
import kotlin.math.ceil
import kotlin.math.max

@Serializable
enum class DegreeCategory {
    GENERAL,
    BASIC,
    CORE,
    SPECIALIZED
}

@Serializable
data class DegreeRoadmapTargets(
    val generalUnits: Int = 22,
    val basicUnits: Int = 22,
    val coreUnits: Int = 50,
    val specializedUnits: Int = 46
) {
    val totalUnits: Int get() = generalUnits + basicUnits + coreUnits + specializedUnits

    fun targetFor(category: DegreeCategory): Int = when (category) {
        DegreeCategory.GENERAL -> generalUnits
        DegreeCategory.BASIC -> basicUnits
        DegreeCategory.CORE -> coreUnits
        DegreeCategory.SPECIALIZED -> specializedUnits
    }

    companion object {
        val IAU_ENGINEERING = DegreeRoadmapTargets(22, 22, 50, 46)
        val HUMANITIES = DegreeRoadmapTargets(22, 16, 48, 44)
        val BASIC_SCIENCES = DegreeRoadmapTargets(22, 28, 46, 40)
    }
}

@Serializable
data class PrerequisiteRule(
    val id: String,
    val courseName: String,
    val requiredCourseName: String
)

data class CategoryProgress(
    val category: DegreeCategory,
    val passedUnits: Int,
    val inProgressUnits: Int,
    val targetUnits: Int
) {
    val remainingUnits: Int get() = max(0, targetUnits - passedUnits)
    val fraction: Float get() = if (targetUnits <= 0) 0f else (passedUnits.toFloat() / targetUnits).coerceIn(0f, 1f)
}

data class PrerequisiteStatus(
    val rule: PrerequisiteRule,
    val isMet: Boolean
)

data class DegreeRoadmapSummary(
    val totalPassedUnits: Int,
    val totalInProgressUnits: Int,
    val totalTargetUnits: Int,
    val totalRemainingUnits: Int,
    val completionFraction: Float,
    val estimatedRemainingSemesters: Int,
    val categories: List<CategoryProgress>,
    val prerequisites: List<PrerequisiteStatus>
)

/** Computes graduation progress across degree categories and prerequisite completion status. */
object DegreeRoadmapCalculator {

    private const val DEFAULT_UNITS_PER_SEMESTER = 17

    fun compute(
        allCourses: List<Course>,
        categoryAssignments: Map<String, DegreeCategory>,
        targets: DegreeRoadmapTargets,
        prerequisites: List<PrerequisiteRule>
    ): DegreeRoadmapSummary {
        val activeCourses = allCourses.filter { it.deletedAt == null && it.status != CourseStatus.DROPPED }

        // Deduplicate passed courses by normalized name so retaken courses aren't double-counted.
        val passedByKey = LinkedHashMap<String, Pair<DegreeCategory, Int>>()
        val inProgressByKey = LinkedHashMap<String, Pair<DegreeCategory, Int>>()
        val passedNames = HashSet<String>()

        for (course in activeCourses) {
            val normalizedName = GlobalSearch.normalize(course.name)
            val category = categoryAssignments[course.id] ?: DegreeCategory.SPECIALIZED
            when (course.status) {
                CourseStatus.PASSED -> {
                    passedByKey[normalizedName] = category to course.units
                    passedNames.add(normalizedName)
                }
                CourseStatus.IN_PROGRESS -> {
                    if (normalizedName !in passedNames) {
                        inProgressByKey[normalizedName] = category to course.units
                    }
                }
                CourseStatus.FAILED, CourseStatus.DROPPED -> Unit
            }
        }

        val categories = DegreeCategory.entries.map { category ->
            val passed = passedByKey.values.filter { it.first == category }.sumOf { it.second }
            val inProgress = inProgressByKey.values.filter { it.first == category }.sumOf { it.second }
            CategoryProgress(
                category = category,
                passedUnits = passed,
                inProgressUnits = inProgress,
                targetUnits = targets.targetFor(category)
            )
        }

        val totalPassed = passedByKey.values.sumOf { it.second }
        val totalInProgress = inProgressByKey.values.sumOf { it.second }
        val totalTarget = targets.totalUnits
        val totalRemaining = max(0, totalTarget - totalPassed)
        val fraction = if (totalTarget <= 0) 0f else (totalPassed.toFloat() / totalTarget).coerceIn(0f, 1f)
        val semesters = if (totalRemaining == 0) {
            0
        } else {
            val unitsLeftAfterCurrent = max(0, totalRemaining - totalInProgress)
            if (unitsLeftAfterCurrent == 0) 1
            else ceil(unitsLeftAfterCurrent.toDouble() / DEFAULT_UNITS_PER_SEMESTER).toInt()
        }

        val prereqStatuses = prerequisites.map { rule ->
            val reqNorm = GlobalSearch.normalize(rule.requiredCourseName)
            val isMet = passedNames.any { it == reqNorm || it.contains(reqNorm) || reqNorm.contains(it) }
            PrerequisiteStatus(rule = rule, isMet = isMet)
        }

        return DegreeRoadmapSummary(
            totalPassedUnits = totalPassed,
            totalInProgressUnits = totalInProgress,
            totalTargetUnits = totalTarget,
            totalRemainingUnits = totalRemaining,
            completionFraction = fraction,
            estimatedRemainingSemesters = semesters,
            categories = categories,
            prerequisites = prereqStatuses
        )
    }
}
