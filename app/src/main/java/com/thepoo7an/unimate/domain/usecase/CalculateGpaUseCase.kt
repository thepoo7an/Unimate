package com.thepoo7an.unimate.domain.usecase

import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.model.RepeatedCoursePolicy
import com.thepoo7an.unimate.domain.model.Semester
import javax.inject.Inject

data class GpaCalculationSummary(
    val gpa: Double?,
    val gradedUnits: Int,
    val gradedCourseCount: Int,
    val isProbation: Boolean
)

data class GpaPredictorResult(
    val officialSemester: GpaCalculationSummary,
    val officialCumulative: GpaCalculationSummary,
    val predictedSemester: GpaCalculationSummary,
    val predictedCumulative: GpaCalculationSummary,
    val semesterImpactByCourseId: Map<String, Double>
)

/**
 * Calculates semester GPA, cumulative GPA (applying repeated-course policy),
 * probation warning status, and interactive What-If grade predictions.
 */
class CalculateGpaUseCase @Inject constructor() {

    fun calculateSemesterGpa(
        courses: List<Course>,
        gradingRules: GradingRules,
        hypotheticalGradesByCourseId: Map<String, Double> = emptyMap()
    ): GpaCalculationSummary {
        val eligible = courses.mapNotNull { course ->
            resolveEffectiveGrade(course, hypotheticalGradesByCourseId)?.let { grade ->
                course to grade
            }
        }
        return summarize(eligible, gradingRules)
    }

    fun calculateCumulativeGpa(
        semesters: List<Semester>,
        allCourses: List<Course>,
        gradingRules: GradingRules,
        hypotheticalGradesByCourseId: Map<String, Double> = emptyMap()
    ): GpaCalculationSummary {
        val semesterStartById = semesters
            .filter { it.deletedAt == null }
            .associate { it.id to it.startDate }

        val eligibleEntries = allCourses.mapNotNull { course ->
            val effectiveGrade = resolveEffectiveGrade(course, hypotheticalGradesByCourseId)
                ?: return@mapNotNull null
            val semesterStart = semesterStartById[course.semesterId] ?: course.createdAt
            CourseGradeCandidate(
                course = course,
                effectiveGrade = effectiveGrade,
                semesterStart = semesterStart
            )
        }

        val resolved = eligibleEntries
            .groupBy { repeatGroupKey(it.course) }
            .values
            .map { group ->
                when (gradingRules.repeatedCoursePolicy) {
                    RepeatedCoursePolicy.LATEST -> group.maxWith(chronologicalComparator)
                    RepeatedCoursePolicy.BEST -> group.maxWith(
                        compareBy<CourseGradeCandidate> { it.effectiveGrade }
                            .then(chronologicalComparator)
                    )
                }
            }
            .map { it.course to it.effectiveGrade }

        return summarize(resolved, gradingRules)
    }

    fun calculateFullOverview(
        semesters: List<Semester>,
        allCourses: List<Course>,
        selectedSemesterId: String?,
        gradingRules: GradingRules,
        hypotheticalGradesByCourseId: Map<String, Double> = emptyMap()
    ): GpaPredictorResult {
        val semesterCourses = if (selectedSemesterId == null) {
            emptyList()
        } else {
            allCourses.filter { it.semesterId == selectedSemesterId && it.deletedAt == null }
        }

        val officialSemester = calculateSemesterGpa(semesterCourses, gradingRules)
        val officialCumulative = calculateCumulativeGpa(semesters, allCourses, gradingRules)

        val predictedSemester = calculateSemesterGpa(
            courses = semesterCourses,
            gradingRules = gradingRules,
            hypotheticalGradesByCourseId = hypotheticalGradesByCourseId
        )
        val predictedCumulative = calculateCumulativeGpa(
            semesters = semesters,
            allCourses = allCourses,
            gradingRules = gradingRules,
            hypotheticalGradesByCourseId = hypotheticalGradesByCourseId
        )

        val impactMap = buildMap<String, Double> {
            val basePredictedGpa = predictedSemester.gpa ?: return@buildMap
            for (course in semesterCourses) {
                val effective = resolveEffectiveGrade(course, hypotheticalGradesByCourseId) ?: continue
                val withoutThis = semesterCourses
                    .filter { it.id != course.id }
                    .mapNotNull { other ->
                        resolveEffectiveGrade(other, hypotheticalGradesByCourseId)?.let { other to it }
                    }
                val gpaWithout = summarize(withoutThis, gradingRules).gpa
                if (gpaWithout != null) {
                    put(course.id, basePredictedGpa - gpaWithout)
                } else {
                    // Only graded/simulated course in the semester; impact relative to 0 is omitted or 0.0
                    if (effective >= 0.0) {
                        put(course.id, 0.0)
                    }
                }
            }
        }

        return GpaPredictorResult(
            officialSemester = officialSemester,
            officialCumulative = officialCumulative,
            predictedSemester = predictedSemester,
            predictedCumulative = predictedCumulative,
            semesterImpactByCourseId = impactMap
        )
    }

    private fun resolveEffectiveGrade(
        course: Course,
        hypotheticalGradesByCourseId: Map<String, Double>
    ): Double? {
        if (course.deletedAt != null || !course.countInGpa || course.units <= 0) return null
        if (course.status == CourseStatus.DROPPED) return null

        val hypothetical = hypotheticalGradesByCourseId[course.id]
        if (hypothetical != null && hypothetical.isFinite()) {
            return hypothetical
        }

        if (course.status == CourseStatus.IN_PROGRESS) return null
        return course.finalGrade?.takeIf { it.isFinite() }
    }

    private fun summarize(
        gradedCourses: List<Pair<Course, Double>>,
        gradingRules: GradingRules
    ): GpaCalculationSummary {
        if (gradedCourses.isEmpty()) {
            return GpaCalculationSummary(
                gpa = null,
                gradedUnits = 0,
                gradedCourseCount = 0,
                isProbation = false
            )
        }
        var weightedSum = 0.0
        var totalUnits = 0
        for ((course, grade) in gradedCourses) {
            weightedSum += grade * course.units
            totalUnits += course.units
        }
        if (totalUnits <= 0) {
            return GpaCalculationSummary(
                gpa = null,
                gradedUnits = 0,
                gradedCourseCount = 0,
                isProbation = false
            )
        }
        val gpa = weightedSum / totalUnits.toDouble()
        return GpaCalculationSummary(
            gpa = gpa,
            gradedUnits = totalUnits,
            gradedCourseCount = gradedCourses.size,
            isProbation = gpa < gradingRules.probationThreshold
        )
    }

    private fun repeatGroupKey(course: Course): String {
        val normalizedCode = course.code.trim().uppercase()
        return if (normalizedCode.isNotEmpty()) {
            "CODE:$normalizedCode"
        } else {
            "NAME:${course.name.trim().lowercase()}"
        }
    }

    private data class CourseGradeCandidate(
        val course: Course,
        val effectiveGrade: Double,
        val semesterStart: Long
    )

    private val chronologicalComparator = compareBy<CourseGradeCandidate>(
        { it.semesterStart },
        { it.course.createdAt },
        { it.course.updatedAt }
    )
}
