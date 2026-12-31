package com.thepoo7an.unimate.domain.planning

import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.search.GlobalSearch
import kotlinx.serialization.Serializable

@Serializable
enum class MajorGroup {
    ENGINEERING,
    HUMANITIES,
    BASIC_SCIENCES
}

@Serializable
data class MajorCatalogCourse(
    val code: String,
    val nameFa: String,
    val nameEn: String,
    val units: Int,
    val type: CourseType = CourseType.THEORY,
    val category: DegreeCategory = DegreeCategory.SPECIALIZED,
    val recommendedTerm: Int = 1,
    val prerequisiteCodes: List<String> = emptyList()
) {
    fun displayName(language: AppLanguage): String =
        if (language == AppLanguage.ENGLISH) nameEn else nameFa
}

@Serializable
data class MajorChartDefinition(
    val id: String,
    val nameFa: String,
    val nameEn: String,
    val group: MajorGroup,
    val includeGeneralCourses: Boolean = true,
    val targets: DegreeRoadmapTargets,
    val courses: List<MajorCatalogCourse>
)

@Serializable
data class MajorCatalogPayload(
    val version: Int = 1,
    val generalCourses: List<MajorCatalogCourse> = emptyList(),
    val majors: List<MajorChartDefinition> = emptyList()
)

data class ResolvedMajorChart(
    val id: String,
    val nameFa: String,
    val nameEn: String,
    val group: MajorGroup,
    val targets: DegreeRoadmapTargets,
    val courses: List<MajorCatalogCourse>
) {
    private val coursesByCode: Map<String, MajorCatalogCourse> = courses.associateBy { it.code }

    fun displayName(language: AppLanguage): String =
        if (language == AppLanguage.ENGLISH) nameEn else nameFa

    fun courseByCode(code: String): MajorCatalogCourse? = coursesByCode[code]

    fun prerequisiteNames(course: MajorCatalogCourse, language: AppLanguage): List<String> =
        course.prerequisiteCodes.mapNotNull { code -> coursesByCode[code]?.displayName(language) }

    fun buildPrerequisiteRules(language: AppLanguage): List<PrerequisiteRule> =
        courses.flatMap { course ->
            val targetName = course.displayName(language)
            course.prerequisiteCodes.mapNotNull { reqCode ->
                val reqName = coursesByCode[reqCode]?.displayName(language) ?: return@mapNotNull null
                PrerequisiteRule(
                    id = "major_${id}_${course.code}_$reqCode",
                    courseName = targetName,
                    requiredCourseName = reqName
                )
            }
        }
}

object MajorCatalogHelper {

    fun resolveMajors(payload: MajorCatalogPayload): List<ResolvedMajorChart> =
        payload.majors.map { def ->
            val combined = if (def.includeGeneralCourses) {
                def.courses + payload.generalCourses
            } else {
                def.courses
            }
            ResolvedMajorChart(
                id = def.id,
                nameFa = def.nameFa,
                nameEn = def.nameEn,
                group = def.group,
                targets = def.targets,
                courses = combined.sortedWith(compareBy({ it.recommendedTerm }, { it.code }))
            )
        }

    /** Returns normalized names of existing non-deleted, non-dropped courses for duplicate checks. */
    fun existingCourseNames(courses: List<Course>): Set<String> =
        courses
            .filter { it.deletedAt == null && it.status != CourseStatus.DROPPED }
            .flatMap { listOf(GlobalSearch.normalize(it.name)) }
            .toSet()

    /** Checks whether a catalog course matches an existing course in either Persian or English. */
    fun isAlreadyAdded(course: MajorCatalogCourse, existingNormalizedNames: Set<String>): Boolean =
        GlobalSearch.normalize(course.nameFa) in existingNormalizedNames ||
            GlobalSearch.normalize(course.nameEn) in existingNormalizedNames

    /** Merges new prerequisite rules into existing ones without creating normalized duplicates. */
    fun mergePrerequisites(
        existing: List<PrerequisiteRule>,
        incoming: List<PrerequisiteRule>
    ): List<PrerequisiteRule> {
        val seenKeys = existing.mapTo(HashSet()) {
            GlobalSearch.normalize(it.courseName) to GlobalSearch.normalize(it.requiredCourseName)
        }
        val merged = existing.toMutableList()
        for (rule in incoming) {
            val key = GlobalSearch.normalize(rule.courseName) to GlobalSearch.normalize(rule.requiredCourseName)
            if (seenKeys.add(key)) {
                merged.add(rule)
            }
        }
        return merged
    }

    /**
     * Parses a user-entered grade string accepting Persian/Arabic digits and decimal separators
     * (., /, ٫). Returns null if blank, invalid, or outside [0.0, maxGrade].
     */
    fun parseFlexibleGrade(raw: String, maxGrade: Double = 20.0): Double? {
        val normalized = GlobalSearch.normalize(raw)
            .replace('\u066B', '.') // Arabic decimal separator
            .replace(',', '.')
            .replace('/', '.')
            .trim()
        if (normalized.isEmpty()) return null
        val parsed = normalized.toDoubleOrNull() ?: return null
        return parsed.takeIf { it.isFinite() && it in 0.0..maxGrade }
    }

    /**
     * Returns chart courses recommended strictly before [currentTerm] that the student has not
     * yet passed or enrolled in (IN_PROGRESS), ordered by term and code.
     */
    fun computeOverdueCourses(
        major: ResolvedMajorChart,
        currentTerm: Int,
        allCourses: List<Course>
    ): List<MajorCatalogCourse> {
        if (currentTerm <= 1) return emptyList()
        val clearedNames = allCourses
            .filter {
                it.deletedAt == null &&
                    (it.status == CourseStatus.PASSED || it.status == CourseStatus.IN_PROGRESS)
            }
            .map { GlobalSearch.normalize(it.name) }
            .toSet()

        return major.courses
            .filter { it.recommendedTerm < currentTerm && !isAlreadyAdded(it, clearedNames) }
            .sortedWith(compareBy({ it.recommendedTerm }, { it.code }))
    }
}

enum class PastImportMode {
    /** Single archived semester for Roadmap & prerequisites, with optional prior cumulative GPA. */
    ARCHIVE,

    /** Creates separate inactive semesters (Term 1 .. X-1) with optional inline grades per course. */
    PER_TERM
}
