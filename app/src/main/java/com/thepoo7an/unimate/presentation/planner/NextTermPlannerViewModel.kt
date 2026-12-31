package com.thepoo7an.unimate.presentation.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.data.catalog.MajorCatalogRepository
import com.thepoo7an.unimate.data.preferences.DegreeRoadmapStore
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.planning.AcademicStanding
import com.thepoo7an.unimate.domain.planning.DegreeCategory
import com.thepoo7an.unimate.domain.planning.MajorCatalogHelper
import com.thepoo7an.unimate.domain.planning.NextTermPlanSummary
import com.thepoo7an.unimate.domain.planning.NextTermPlannerCalculator
import com.thepoo7an.unimate.domain.planning.ResolvedMajorChart
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import com.thepoo7an.unimate.domain.repository.SettingsRepository
import com.thepoo7an.unimate.domain.search.GlobalSearch
import com.thepoo7an.unimate.domain.usecase.CalculateGpaUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface PlannerFeedback {
    data class TermImported(val termNumber: Int, val courseCount: Int, val totalUnits: Int) : PlannerFeedback
}

data class NextTermPlannerUiState(
    val isLoading: Boolean = true,
    val major: ResolvedMajorChart? = null,
    val currentTerm: Int = 1,
    val nextTerm: Int = 2,
    val effectiveGpa: Double? = null,
    val isFinalTerm: Boolean = false,
    val activateNewTerm: Boolean = true,
    val selectedCodes: Set<String> = emptySet(),
    val summary: NextTermPlanSummary = NextTermPlanSummary(
        creditLimit = NextTermPlannerCalculator.REGULAR_LIMIT,
        standing = AcademicStanding.REGULAR,
        selectedUnits = 0,
        remainingUnits = NextTermPlannerCalculator.REGULAR_LIMIT,
        isOverLimit = false,
        candidates = emptyList()
    ),
    val isBusy: Boolean = false,
    val feedback: PlannerFeedback? = null
)

private data class PlannerLocalState(
    val isLoading: Boolean = true,
    val majors: List<ResolvedMajorChart> = emptyList(),
    val termOverride: Int? = null,
    val isFinalTerm: Boolean = false,
    val activateNewTerm: Boolean = true,
    val selectedCodes: Set<String> = emptySet(),
    val isBusy: Boolean = false,
    val feedback: PlannerFeedback? = null
)

@HiltViewModel
class NextTermPlannerViewModel @Inject constructor(
    private val majorCatalogRepository: MajorCatalogRepository,
    private val degreeRoadmapStore: DegreeRoadmapStore,
    private val courseRepository: CourseRepository,
    private val semesterRepository: SemesterRepository,
    private val calculateGpaUseCase: CalculateGpaUseCase,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val localState = MutableStateFlow(PlannerLocalState())

    private val profileFlow = combine(
        degreeRoadmapStore.selectedMajorId,
        degreeRoadmapStore.currentTerm,
        degreeRoadmapStore.priorCumulativeGpa,
        settingsRepository.preferences
    ) { majorId, savedTerm, priorGpa, prefs ->
        PlannerProfile(majorId, savedTerm, priorGpa, prefs.language, prefs.gradingRules)
    }

    val uiState: StateFlow<NextTermPlannerUiState> = combine(
        localState,
        profileFlow,
        courseRepository.observeAllCourses(),
        semesterRepository.observeSemesters()
    ) { local, profile, allCourses, semesters ->
        val major = local.majors.firstOrNull { it.id == profile.majorId }
        val currentTerm = (local.termOverride ?: profile.savedTerm ?: 1).coerceIn(1, 11)
        val nextTerm = (currentTerm + 1).coerceAtMost(12)
        val officialGpa = calculateGpaUseCase.calculateCumulativeGpa(
            semesters = semesters,
            allCourses = allCourses,
            gradingRules = profile.gradingRules
        ).gpa
        val effectiveGpa = officialGpa ?: profile.priorGpa

        val summary = if (major != null) {
            NextTermPlannerCalculator.summarize(
                major = major,
                currentTerm = currentTerm,
                allCourses = allCourses,
                selectedCodes = local.selectedCodes,
                gpa = effectiveGpa,
                isFinalTerm = local.isFinalTerm,
                language = profile.language,
                probationThreshold = profile.gradingRules.probationThreshold
            )
        } else {
            val (limit, standing) = NextTermPlannerCalculator.creditLimitForGpa(
                gpa = effectiveGpa,
                isFinalTerm = local.isFinalTerm,
                probationThreshold = profile.gradingRules.probationThreshold
            )
            NextTermPlanSummary(
                creditLimit = limit,
                standing = standing,
                selectedUnits = 0,
                remainingUnits = limit,
                isOverLimit = false,
                candidates = emptyList()
            )
        }

        NextTermPlannerUiState(
            isLoading = local.isLoading,
            major = major,
            currentTerm = currentTerm,
            nextTerm = nextTerm,
            effectiveGpa = effectiveGpa,
            isFinalTerm = local.isFinalTerm,
            activateNewTerm = local.activateNewTerm,
            selectedCodes = local.selectedCodes,
            summary = summary,
            isBusy = local.isBusy,
            feedback = local.feedback
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NextTermPlannerUiState())

    init {
        viewModelScope.launch {
            val majors = majorCatalogRepository.getMajors()
            localState.update { it.copy(isLoading = false, majors = majors) }
        }
    }

    fun setCurrentTerm(term: Int) {
        localState.update { it.copy(termOverride = term.coerceIn(1, 11), feedback = null) }
    }

    fun toggleFinalTerm(enabled: Boolean) {
        localState.update { it.copy(isFinalTerm = enabled, feedback = null) }
    }

    fun toggleActivateNewTerm(enabled: Boolean) {
        localState.update { it.copy(activateNewTerm = enabled) }
    }

    fun toggleCourse(code: String) {
        localState.update { state ->
            val updated = state.selectedCodes.toMutableSet()
            if (!updated.add(code)) updated.remove(code)
            state.copy(selectedCodes = updated, feedback = null)
        }
    }

    fun clearSelection() {
        localState.update { it.copy(selectedCodes = emptySet(), feedback = null) }
    }

    fun createNextTermAndImport(language: AppLanguage) {
        val snapshot = uiState.value
        val major = snapshot.major ?: return
        if (snapshot.selectedCodes.isEmpty() || snapshot.summary.isOverLimit || snapshot.isBusy) return

        val nextTerm = snapshot.nextTerm
        val activate = snapshot.activateNewTerm
        val chosenCandidates = snapshot.summary.candidates.filter { it.course.code in snapshot.selectedCodes }
        if (chosenCandidates.isEmpty()) return

        viewModelScope.launch {
            localState.update { it.copy(isBusy = true, feedback = null) }
            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L

            val existingSemesters = semesterRepository.observeSemesters().first().toMutableList()
            // Avoid SemesterRepositoryImpl accidentally activating the new term when activate == false
            if (!activate && existingSemesters.none { it.isActive }) {
                val activeTitle = if (language == AppLanguage.ENGLISH) {
                    "Term ${snapshot.currentTerm}"
                } else {
                    "ترم ${snapshot.currentTerm}"
                }
                val createdCurrent = semesterRepository.createSemester(
                    title = activeTitle,
                    startDate = now,
                    endDate = now + 120L * dayMs,
                    makeActive = true
                )
                existingSemesters.add(createdCurrent)
            }

            val targetTitle = if (language == AppLanguage.ENGLISH) "Term $nextTerm" else "ترم $nextTerm"
            val normalizedTarget = GlobalSearch.normalize(targetTitle)
            val existingNext = existingSemesters.firstOrNull { GlobalSearch.normalize(it.title) == normalizedTarget }
            val targetSemester = if (existingNext != null) {
                if (activate && !existingNext.isActive) {
                    semesterRepository.setActiveSemester(existingNext.id)
                }
                existingNext
            } else {
                semesterRepository.createSemester(
                    title = targetTitle,
                    startDate = now + 7L * dayMs,
                    endDate = now + 127L * dayMs,
                    makeActive = activate
                )
            }

            val existingNames = MajorCatalogHelper.existingCourseNames(
                courseRepository.observeAllCourses().first()
            ).toMutableSet()

            val categoryUpdates = mutableMapOf<String, DegreeCategory>()
            var importedCount = 0
            var importedUnits = 0

            for (candidate in chosenCandidates) {
                val course = candidate.course
                if (MajorCatalogHelper.isAlreadyAdded(course, existingNames)) continue
                val saved = courseRepository.upsertCourse(
                    semesterId = targetSemester.id,
                    code = course.code,
                    name = course.displayName(language),
                    units = course.units,
                    type = course.type,
                    instructor = "",
                    status = CourseStatus.IN_PROGRESS,
                    finalGrade = null,
                    countInGpa = true
                )
                categoryUpdates[saved.id] = course.category
                existingNames.add(GlobalSearch.normalize(course.nameFa))
                existingNames.add(GlobalSearch.normalize(course.nameEn))
                importedCount++
                importedUnits += course.units
            }

            degreeRoadmapStore.setCourseCategories(categoryUpdates)
            val existingRules = degreeRoadmapStore.prerequisites.first()
            degreeRoadmapStore.savePrerequisites(
                MajorCatalogHelper.mergePrerequisites(existingRules, major.buildPrerequisiteRules(language))
            )
            if (activate) {
                degreeRoadmapStore.saveCurrentTerm(nextTerm)
            }

            localState.update {
                it.copy(
                    isBusy = false,
                    selectedCodes = emptySet(),
                    termOverride = if (activate) nextTerm else it.termOverride,
                    feedback = PlannerFeedback.TermImported(
                        termNumber = nextTerm,
                        courseCount = importedCount,
                        totalUnits = importedUnits
                    )
                )
            }
        }
    }

    private data class PlannerProfile(
        val majorId: String?,
        val savedTerm: Int?,
        val priorGpa: Double?,
        val language: AppLanguage,
        val gradingRules: com.thepoo7an.unimate.domain.model.GradingRules
    )
}
