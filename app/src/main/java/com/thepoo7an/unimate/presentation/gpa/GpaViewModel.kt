package com.thepoo7an.unimate.presentation.gpa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.model.Semester
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import com.thepoo7an.unimate.domain.repository.SettingsRepository
import com.thepoo7an.unimate.domain.usecase.CalculateGpaUseCase
import com.thepoo7an.unimate.domain.usecase.GpaCalculationSummary
import com.thepoo7an.unimate.domain.usecase.TargetGpaResult
import com.thepoo7an.unimate.domain.planning.AcademicStanding
import com.thepoo7an.unimate.domain.planning.NextTermPlannerCalculator
import com.thepoo7an.unimate.domain.usecase.TargetGpaStatus
import com.thepoo7an.unimate.presentation.components.GpaTrendPoint
import com.thepoo7an.unimate.presentation.util.PersianDigits
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import kotlin.math.roundToInt

data class GpaCourseBreakdownItem(
    val course: Course,
    val hypotheticalGrade: Double?,
    val semesterImpact: Double?
)

sealed interface GpaUiState {
    data class Ready(
        val semesters: List<Semester> = emptyList(),
        val selectedSemester: Semester? = null,
        val semesterCourses: List<Course> = emptyList(),
        val breakdownItems: List<GpaCourseBreakdownItem> = emptyList(),
        val officialSemester: GpaCalculationSummary = GpaCalculationSummary(null, 0, 0, false),
        val officialCumulative: GpaCalculationSummary = GpaCalculationSummary(null, 0, 0, false),
        val predictedSemester: GpaCalculationSummary = GpaCalculationSummary(null, 0, 0, false),
        val predictedCumulative: GpaCalculationSummary = GpaCalculationSummary(null, 0, 0, false),
        val semesterTrendPoints: List<GpaTrendPoint> = emptyList(),
        val hasActiveSimulation: Boolean = false,
        val simulatedDroppedIds: Set<String> = emptySet(),
        val creditCeilingBefore: Int = 20,
        val creditCeilingAfter: Int = 20,
        val standingBefore: AcademicStanding = AcademicStanding.REGULAR,
        val standingAfter: AcademicStanding = AcademicStanding.REGULAR,
        val targetGpaInput: String = "",
        val targetGpaResult: TargetGpaResult? = null,
        val gradingRules: GradingRules = GradingRules()
    ) : GpaUiState
}

@HiltViewModel
class GpaViewModel @Inject constructor(
    semesterRepository: SemesterRepository,
    courseRepository: CourseRepository,
    settingsRepository: SettingsRepository,
    private val calculateGpa: CalculateGpaUseCase
) : ViewModel() {

    private val selectedSemesterId = MutableStateFlow<String?>(null)
    private val hypotheticalGrades = MutableStateFlow<Map<String, Double>>(emptyMap())
    private val simulatedDroppedIds = MutableStateFlow<Set<String>>(emptySet())
    private val targetGpaInput = MutableStateFlow("")

    private val baseDataFlow = combine(
        semesterRepository.observeSemesters(),
        courseRepository.observeAllCourses(),
        settingsRepository.preferences
    ) { semesters, allCourses, prefs ->
        Triple(semesters, allCourses, prefs)
    }

    val uiState: StateFlow<GpaUiState.Ready> = combine(
        baseDataFlow,
        selectedSemesterId,
        hypotheticalGrades,
        simulatedDroppedIds,
        targetGpaInput
    ) { (semesters, allCourses, prefs), requestedSemesterId, simGrades, droppedIds, rawTargetInput ->
        val selectedSemester = semesters.firstOrNull { it.id == requestedSemesterId }
            ?: semesters.firstOrNull { it.isActive }
            ?: semesters.firstOrNull()

        val semesterCourses = if (selectedSemester != null) {
            allCourses.filter { it.semesterId == selectedSemester.id }
        } else {
            emptyList()
        }

        val clampedSimGrades = simGrades.mapValues { (_, grade) ->
            grade.coerceIn(0.0, prefs.gradingRules.maxGrade)
        }

        val officialOverview = calculateGpa.calculateFullOverview(
            semesters = semesters,
            allCourses = allCourses,
            selectedSemesterId = selectedSemester?.id,
            gradingRules = prefs.gradingRules,
            hypotheticalGradesByCourseId = clampedSimGrades
        )

        val effectiveCoursesAfterDrop = if (droppedIds.isEmpty()) {
            allCourses
        } else {
            allCourses.map { c ->
                if (c.id in droppedIds && c.status == CourseStatus.IN_PROGRESS) {
                    c.copy(status = CourseStatus.DROPPED)
                } else {
                    c
                }
            }
        }
        val overview = if (droppedIds.isEmpty()) {
            officialOverview
        } else {
            calculateGpa.calculateFullOverview(
                semesters = semesters,
                allCourses = effectiveCoursesAfterDrop,
                selectedSemesterId = selectedSemester?.id,
                gradingRules = prefs.gradingRules,
                hypotheticalGradesByCourseId = clampedSimGrades.filterKeys { it !in droppedIds }
            )
        }

        val (ceilingBefore, standingBefore) = NextTermPlannerCalculator.creditLimitForGpa(
            gpa = officialOverview.officialSemester.gpa ?: officialOverview.officialCumulative.gpa,
            isFinalTerm = false,
            probationThreshold = prefs.gradingRules.probationThreshold
        )
        val (ceilingAfter, standingAfter) = NextTermPlannerCalculator.creditLimitForGpa(
            gpa = overview.predictedSemester.gpa ?: overview.predictedCumulative.gpa,
            isFinalTerm = false,
            probationThreshold = prefs.gradingRules.probationThreshold
        )

        val breakdown = semesterCourses.map { course ->
            GpaCourseBreakdownItem(
                course = course,
                hypotheticalGrade = clampedSimGrades[course.id],
                semesterImpact = overview.semesterImpactByCourseId[course.id]
            )
        }

        val hasSimulation = droppedIds.any { id -> semesterCourses.any { it.id == id } } ||
            semesterCourses.any { course ->
                course.status == CourseStatus.IN_PROGRESS &&
                    course.countInGpa &&
                    clampedSimGrades.containsKey(course.id)
            }

        val trimmedTarget = rawTargetInput.trim()
        val parsedTarget = if (trimmedTarget.isEmpty()) {
            null
        } else {
            PersianDigits.normalizeToAscii(trimmedTarget).toDoubleOrNull()
        }
        val targetResult = when {
            trimmedTarget.isEmpty() -> null
            parsedTarget == null -> TargetGpaResult(
                status = TargetGpaStatus.INVALID_TARGET,
                targetGpa = Double.NaN,
                requiredAverageGrade = null,
                maxAchievableGpa = null,
                remainingUnits = 0,
                completedUnits = 0
            )
            else -> calculateGpa.calculateTargetSemesterGpa(
                courses = semesterCourses,
                targetGpa = parsedTarget,
                gradingRules = prefs.gradingRules
            )
        }

        val trendPoints = semesters
            .filter { it.deletedAt == null }
            .sortedBy { it.startDate }
            .mapNotNull { sem ->
                val semCourses = allCourses.filter { it.semesterId == sem.id && it.deletedAt == null }
                val simForSem = if (sem.id == selectedSemester?.id) clampedSimGrades else emptyMap()
                val summary = calculateGpa.calculateSemesterGpa(semCourses, prefs.gradingRules, simForSem)
                summary.gpa?.let { gpaValue ->
                    GpaTrendPoint(
                        semesterId = sem.id,
                        label = sem.title,
                        gpa = gpaValue
                    )
                }
            }

        GpaUiState.Ready(
            semesters = semesters,
            selectedSemester = selectedSemester,
            semesterCourses = semesterCourses,
            breakdownItems = breakdown,
            officialSemester = overview.officialSemester,
            officialCumulative = overview.officialCumulative,
            predictedSemester = overview.predictedSemester,
            predictedCumulative = overview.predictedCumulative,
            semesterTrendPoints = trendPoints,
            hasActiveSimulation = hasSimulation,
            simulatedDroppedIds = droppedIds,
            creditCeilingBefore = ceilingBefore,
            creditCeilingAfter = ceilingAfter,
            standingBefore = standingBefore,
            standingAfter = standingAfter,
            targetGpaInput = rawTargetInput,
            targetGpaResult = targetResult,
            gradingRules = prefs.gradingRules
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GpaUiState.Ready()
    )

    fun selectSemester(semesterId: String) {
        if (selectedSemesterId.value != semesterId) {
            hypotheticalGrades.value = emptyMap()
            simulatedDroppedIds.value = emptySet()
        }
        selectedSemesterId.value = semesterId
    }

    fun updateTargetGpaInput(input: String) {
        targetGpaInput.value = input
    }

    fun selectTargetPreset(target: Double) {
        val raw = if (target % 1.0 == 0.0) target.toInt().toString() else "%.2f".format(java.util.Locale.US, target)
        targetGpaInput.value = raw
    }

    fun setHypotheticalGrade(courseId: String, grade: Double, maxGrade: Double) {
        val snapped = ((grade.coerceIn(0.0, maxGrade) * 4.0).roundToInt() / 4.0)
        hypotheticalGrades.update { current ->
            current + (courseId to snapped)
        }
    }

    fun clearHypotheticalGrade(courseId: String) {
        hypotheticalGrades.update { current ->
            current - courseId
        }
    }

    fun toggleSimulateDrop(courseId: String) {
        simulatedDroppedIds.update { current ->
            if (courseId in current) current - courseId else current + courseId
        }
    }

    fun clearDropSimulation() {
        simulatedDroppedIds.value = emptySet()
    }

    fun resetSimulation() {
        hypotheticalGrades.value = emptyMap()
        simulatedDroppedIds.value = emptySet()
    }
}
