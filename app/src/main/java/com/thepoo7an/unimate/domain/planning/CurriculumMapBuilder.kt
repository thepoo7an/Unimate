package com.thepoo7an.unimate.domain.planning

import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.search.GlobalSearch

enum class CurriculumNodeStatus {
    PASSED,
    IN_PROGRESS,
    FAILED,
    AVAILABLE,
    LOCKED
}

data class CurriculumMapNode(
    val course: MajorCatalogCourse,
    val status: CurriculumNodeStatus,
    val missingPrerequisiteCodes: List<String>,
    val unlocksCodes: List<String>
) {
    val isBottleneck: Boolean
        get() = unlocksCodes.size >= 2 && status != CurriculumNodeStatus.PASSED
}

data class CurriculumMapTermColumn(
    val termNumber: Int,
    val nodes: List<CurriculumMapNode>
)

data class CurriculumMap(
    val major: ResolvedMajorChart,
    val terms: List<CurriculumMapTermColumn>,
    val passedCount: Int,
    val inProgressCount: Int,
    val availableCount: Int,
    val lockedCount: Int,
    val bottleneckCount: Int
)

/**
 * Resolves a bundled major chart into a term-by-term prerequisite dependency graph
 * with status classification and bottleneck detection.
 */
object CurriculumMapBuilder {

    fun build(major: ResolvedMajorChart, allCourses: List<Course>): CurriculumMap {
        val visible = allCourses.filter { it.deletedAt == null && it.status != CourseStatus.DROPPED }
        val statusByNormalizedName = mutableMapOf<String, CourseStatus>()
        for (course in visible) {
            val key = GlobalSearch.normalize(course.name)
            val prev = statusByNormalizedName[key]
            statusByNormalizedName[key] = pickHigherPriorityStatus(prev, course.status)
        }

        val passedCodes = major.courses.filter { c ->
            lookupStatus(c, statusByNormalizedName) == CourseStatus.PASSED
        }.map { it.code }.toSet()

        val unlocksMap = mutableMapOf<String, MutableList<String>>()
        for (course in major.courses) {
            for (prereqCode in course.prerequisiteCodes) {
                unlocksMap.getOrPut(prereqCode) { mutableListOf() }.add(course.code)
            }
        }

        val nodes = major.courses.map { course ->
            val recorded = lookupStatus(course, statusByNormalizedName)
            val missing = course.prerequisiteCodes.filter { it !in passedCodes }
            val resolvedStatus = when (recorded) {
                CourseStatus.PASSED -> CurriculumNodeStatus.PASSED
                CourseStatus.IN_PROGRESS -> CurriculumNodeStatus.IN_PROGRESS
                CourseStatus.FAILED -> CurriculumNodeStatus.FAILED
                CourseStatus.DROPPED, null -> {
                    if (missing.isEmpty()) CurriculumNodeStatus.AVAILABLE
                    else CurriculumNodeStatus.LOCKED
                }
            }
            CurriculumMapNode(
                course = course,
                status = resolvedStatus,
                missingPrerequisiteCodes = missing,
                unlocksCodes = unlocksMap[course.code].orEmpty().distinct()
            )
        }

        val terms = nodes
            .groupBy { it.course.recommendedTerm }
            .toSortedMap()
            .map { (termNumber, termNodes) ->
                CurriculumMapTermColumn(
                    termNumber = termNumber,
                    nodes = termNodes.sortedBy { it.course.code }
                )
            }

        return CurriculumMap(
            major = major,
            terms = terms,
            passedCount = nodes.count { it.status == CurriculumNodeStatus.PASSED },
            inProgressCount = nodes.count { it.status == CurriculumNodeStatus.IN_PROGRESS },
            availableCount = nodes.count { it.status == CurriculumNodeStatus.AVAILABLE || it.status == CurriculumNodeStatus.FAILED },
            lockedCount = nodes.count { it.status == CurriculumNodeStatus.LOCKED },
            bottleneckCount = nodes.count { it.isBottleneck }
        )
    }

    private fun lookupStatus(
        course: MajorCatalogCourse,
        statusByNormalizedName: Map<String, CourseStatus>
    ): CourseStatus? {
        val fa = statusByNormalizedName[GlobalSearch.normalize(course.nameFa)]
        val en = statusByNormalizedName[GlobalSearch.normalize(course.nameEn)]
        return when {
            fa == null -> en
            en == null -> fa
            else -> pickHigherPriorityStatus(fa, en)
        }
    }

    private fun pickHigherPriorityStatus(prev: CourseStatus?, next: CourseStatus): CourseStatus {
        if (prev == null) return next
        val rank = { s: CourseStatus ->
            when (s) {
                CourseStatus.PASSED -> 4
                CourseStatus.IN_PROGRESS -> 3
                CourseStatus.FAILED -> 2
                CourseStatus.DROPPED -> 1
            }
        }
        return if (rank(next) >= rank(prev)) next else prev
    }
}
