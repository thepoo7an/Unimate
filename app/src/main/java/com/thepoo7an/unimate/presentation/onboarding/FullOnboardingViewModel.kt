package com.thepoo7an.unimate.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.data.catalog.MajorCatalogRepository
import com.thepoo7an.unimate.data.preferences.DegreeLevel
import com.thepoo7an.unimate.data.preferences.DegreeRoadmapStore
import com.thepoo7an.unimate.data.preferences.StudentProfile
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.planning.DegreeCategory
import com.thepoo7an.unimate.domain.planning.MajorCatalogHelper
import com.thepoo7an.unimate.domain.planning.OnboardingAnalysis
import com.thepoo7an.unimate.domain.planning.OnboardingAnalyzer
import com.thepoo7an.unimate.domain.planning.ResolvedMajorChart
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import com.thepoo7an.unimate.domain.search.GlobalSearch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class OnboardingGateState {
    LOADING,
    REQUIRED,
    COMPLETED
}

data class FullOnboardingUiState(
    val gateState: OnboardingGateState = OnboardingGateState.LOADING,
    val step: Int = 0, // 0 = name & major, 1 = term & units/courses, 2 = analysis & plan
    val majors: List<ResolvedMajorChart> = emptyList(),
    val fullName: String = "",
    val universityName: String = "",
    val degreeLevel: DegreeLevel = DegreeLevel.BACHELOR,
    val majorQuery: String = "",
    val selectedMajorId: String? = null,
    val isCustomMajor: Boolean = false,
    val customMajorName: String = "",
    val selectedTerm: Int = 1,
    val selectedCurrentCourseCodes: Set<String> = emptySet(),
    val markedPassedCourseCodes: Set<String> = emptySet(),
    val manualCurrentUnits: Int = 16,
    val manualPassedUnitsInput: String = "",
    val priorGpaInput: String = "",
    val isFinalTerm: Boolean = false,
    val isAnalyzing: Boolean = false,
    val analysis: OnboardingAnalysis? = null,
    val isSaving: Boolean = false
) {
    val selectedMajor: ResolvedMajorChart?
        get() = if (isCustomMajor) null else majors.firstOrNull { it.id == selectedMajorId }

    val effectiveMajorNameReady: Boolean
        get() = (!isCustomMajor && selectedMajor != null) || (isCustomMajor && customMajorName.trim().isNotEmpty())

    val canProceedFromStep0: Boolean
        get() = fullName.trim().isNotEmpty() && effectiveMajorNameReady

    val currentTermUnits: Int
        get() {
            val major = selectedMajor
            return if (major != null) {
                major.courses.filter { it.code in selectedCurrentCourseCodes }.sumOf { it.units }
            } else {
                manualCurrentUnits.coerceIn(0, 30)
            }
        }

    val passedUnits: Int
        get() {
            val major = selectedMajor
            val manual = manualPassedUnitsInput.toNormalizedInt()
            return if (major != null && markedPassedCourseCodes.isNotEmpty()) {
                major.courses.filter { it.code in markedPassedCourseCodes }.sumOf { it.units }
            } else {
                manual ?: 0
            }
        }

    val canProceedFromStep1: Boolean
        get() = selectedTerm in 1..12 && currentTermUnits > 0

    private fun String.toNormalizedInt(): Int? {
        val normalized = trim().map { ch ->
            when (ch) {
                in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                else -> ch
            }
        }.joinToString("")
        return normalized.toIntOrNull()?.coerceAtLeast(0)
    }
}

@HiltViewModel
class FullOnboardingViewModel @Inject constructor(
    private val degreeRoadmapStore: DegreeRoadmapStore,
    private val majorCatalogRepository: MajorCatalogRepository,
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FullOnboardingUiState())
    val uiState: StateFlow<FullOnboardingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val completed = degreeRoadmapStore.onboardingCompleted.first()
            val profile = degreeRoadmapStore.studentProfile.first()
            val existingCourses = courseRepository.observeAllCourses().first()
            val majors = majorCatalogRepository.getMajors()

            // Respect existing users upgrading from an earlier build who already populated courses
            if (!completed && existingCourses.isNotEmpty()) {
                degreeRoadmapStore.setOnboardingCompleted(true)
                _uiState.update { it.copy(gateState = OnboardingGateState.COMPLETED, majors = majors) }
                return@launch
            }

            val initialGate = if (completed) OnboardingGateState.COMPLETED else OnboardingGateState.REQUIRED
            _uiState.update { state ->
                val savedTerm = (profile.currentTerm ?: 1).coerceIn(1, 10)
                val savedMajor = majors.firstOrNull { m -> m.id == profile.selectedMajorId }
                val defaultCurrent = savedMajor?.courses
                    ?.filter { c -> c.recommendedTerm == savedTerm }
                    ?.map { c -> c.code }
                    ?.toSet()
                    ?: emptySet()
                state.copy(
                    gateState = initialGate,
                    majors = majors,
                    fullName = profile.fullName,
                    universityName = profile.universityName,
                    degreeLevel = profile.degreeLevel,
                    selectedMajorId = profile.selectedMajorId,
                    isCustomMajor = profile.selectedMajorId == null && profile.customMajorName.isNotBlank(),
                    customMajorName = profile.customMajorName,
                    selectedTerm = savedTerm,
                    selectedCurrentCourseCodes = defaultCurrent
                )
            }
        }
    }

    fun onFullNameChanged(value: String) {
        _uiState.update { it.copy(fullName = value) }
    }

    fun onUniversityChanged(value: String) {
        _uiState.update { it.copy(universityName = value) }
    }

    fun onDegreeLevelSelected(level: DegreeLevel) {
        _uiState.update { it.copy(degreeLevel = level) }
    }

    fun onMajorQueryChanged(value: String) {
        _uiState.update { it.copy(majorQuery = value) }
    }

    fun selectCatalogMajor(majorId: String) {
        _uiState.update { state ->
            val major = state.majors.firstOrNull { it.id == majorId }
            val termCourses = major?.courses
                ?.filter { it.recommendedTerm == state.selectedTerm }
                ?.map { it.code }
                ?.toSet()
                ?: emptySet()
            state.copy(
                selectedMajorId = majorId,
                isCustomMajor = false,
                customMajorName = "",
                selectedCurrentCourseCodes = termCourses,
                markedPassedCourseCodes = emptySet()
            )
        }
    }

    fun selectCustomMajorMode() {
        _uiState.update {
            it.copy(
                isCustomMajor = true,
                selectedMajorId = null,
                selectedCurrentCourseCodes = emptySet(),
                markedPassedCourseCodes = emptySet()
            )
        }
    }

    fun onCustomMajorNameChanged(value: String) {
        _uiState.update { it.copy(customMajorName = value) }
    }

    fun goToStep1() {
        if (!_uiState.value.canProceedFromStep0) return
        _uiState.update { it.copy(step = 1) }
    }

    fun backToStep0() {
        _uiState.update { it.copy(step = 0, isAnalyzing = false) }
    }

    fun backToStep1() {
        _uiState.update { it.copy(step = 1, isAnalyzing = false) }
    }

    fun selectTerm(term: Int) {
        val safeTerm = term.coerceIn(1, 10)
        _uiState.update { state ->
            val major = state.selectedMajor
            val preselectedCurrent = major?.courses
                ?.filter { it.recommendedTerm == safeTerm }
                ?.map { it.code }
                ?.toSet()
                ?: emptySet()
            val cleanedPassed = state.markedPassedCourseCodes.filter { code ->
                val c = major?.courseByCode(code)
                c != null && c.recommendedTerm < safeTerm
            }.toSet()
            state.copy(
                selectedTerm = safeTerm,
                selectedCurrentCourseCodes = preselectedCurrent,
                markedPassedCourseCodes = cleanedPassed,
                isFinalTerm = safeTerm >= 8 && state.degreeLevel == DegreeLevel.BACHELOR
            )
        }
    }

    fun toggleCurrentCourse(code: String) {
        _uiState.update { state ->
            val nextCurrent = if (code in state.selectedCurrentCourseCodes) {
                state.selectedCurrentCourseCodes - code
            } else {
                state.selectedCurrentCourseCodes + code
            }
            state.copy(
                selectedCurrentCourseCodes = nextCurrent,
                markedPassedCourseCodes = state.markedPassedCourseCodes - code
            )
        }
    }

    fun markAllPriorTermsPassed() {
        _uiState.update { state ->
            val major = state.selectedMajor ?: return@update state
            val priorCodes = major.courses
                .filter { it.recommendedTerm < state.selectedTerm && it.code !in state.selectedCurrentCourseCodes }
                .map { it.code }
                .toSet()
            state.copy(markedPassedCourseCodes = priorCodes)
        }
    }

    fun togglePriorCoursePassed(code: String) {
        _uiState.update { state ->
            val next = if (code in state.markedPassedCourseCodes) {
                state.markedPassedCourseCodes - code
            } else {
                state.markedPassedCourseCodes + code
            }
            state.copy(
                markedPassedCourseCodes = next,
                selectedCurrentCourseCodes = state.selectedCurrentCourseCodes - code
            )
        }
    }

    fun onManualUnitsChanged(delta: Int) {
        _uiState.update { state ->
            state.copy(manualCurrentUnits = (state.manualCurrentUnits + delta).coerceIn(1, 24))
        }
    }

    fun onManualPassedUnitsChanged(value: String) {
        _uiState.update { it.copy(manualPassedUnitsInput = value) }
    }

    fun onPriorGpaChanged(value: String) {
        _uiState.update { it.copy(priorGpaInput = value) }
    }

    fun onFinalTermChanged(enabled: Boolean) {
        _uiState.update { it.copy(isFinalTerm = enabled) }
    }

    fun runAnalysis(maxGrade: Double = 20.0) {
        val state = _uiState.value
        if (!state.canProceedFromStep1) return
        val parsedGpa = if (state.selectedTerm >= 2) {
            MajorCatalogHelper.parseFlexibleGrade(state.priorGpaInput, maxGrade)
        } else {
            null
        }
        val computed = OnboardingAnalyzer.analyze(
            degreeLevel = state.degreeLevel,
            major = state.selectedMajor,
            currentTerm = state.selectedTerm,
            currentTermUnits = state.currentTermUnits,
            passedUnits = state.passedUnits,
            priorGpa = parsedGpa,
            selectedCurrentCodes = state.selectedCurrentCourseCodes,
            markedPassedCodes = state.markedPassedCourseCodes,
            isFinalTerm = state.isFinalTerm
        )
        viewModelScope.launch {
            _uiState.update { it.copy(step = 2, isAnalyzing = true, analysis = null) }
            delay(900L)
            _uiState.update { it.copy(isAnalyzing = false, analysis = computed) }
        }
    }

    fun finishAndEnterApp(language: AppLanguage, maxGrade: Double = 20.0) {
        val state = _uiState.value
        val analysis = state.analysis ?: return
        if (state.isSaving) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L
            val term = state.selectedTerm
            val major = state.selectedMajor

            // 1. Save full local student profile
            degreeRoadmapStore.saveStudentProfile(
                StudentProfile(
                    fullName = state.fullName.trim(),
                    universityName = state.universityName.trim(),
                    degreeLevel = state.degreeLevel,
                    selectedMajorId = major?.id,
                    customMajorName = if (major == null) state.customMajorName.trim() else "",
                    currentTerm = term
                )
            )

            // 2. Save optional prior GPA
            if (term >= 2) {
                val parsedGpa = MajorCatalogHelper.parseFlexibleGrade(state.priorGpaInput, maxGrade)
                degreeRoadmapStore.savePriorCumulativeGpa(parsedGpa)
            }

            // 3. Apply roadmap targets & prerequisites for bundled major
            if (major != null) {
                degreeRoadmapStore.saveTargets(major.targets)
                val existingRules = degreeRoadmapStore.prerequisites.first()
                degreeRoadmapStore.savePrerequisites(
                    MajorCatalogHelper.mergePrerequisites(existingRules, major.buildPrerequisiteRules(language))
                )
            }

            // 4. Create active semester if none exists
            val semesters = semesterRepository.observeSemesters().first()
            val activeSemester = semesters.firstOrNull { it.isActive } ?: semesters.firstOrNull() ?: run {
                val title = if (language == AppLanguage.ENGLISH) "Term $term" else "ترم $term"
                semesterRepository.createSemester(
                    title = title,
                    startDate = now,
                    endDate = now + 120L * dayMs,
                    makeActive = true
                )
            }

            // 5. Import selected current-term and marked passed catalog courses
            if (major != null) {
                val existingCourses = courseRepository.observeAllCourses().first()
                val existingNames = MajorCatalogHelper.existingCourseNames(existingCourses).toMutableSet()
                val categoryUpdates = mutableMapOf<String, DegreeCategory>()

                val currentCourses = major.courses.filter {
                    it.code in state.selectedCurrentCourseCodes &&
                        !MajorCatalogHelper.isAlreadyAdded(it, existingNames)
                }
                for (course in currentCourses) {
                    val saved = courseRepository.upsertCourse(
                        semesterId = activeSemester.id,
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
                }

                val priorCourses = major.courses.filter {
                    it.code in state.markedPassedCourseCodes &&
                        it.recommendedTerm < term &&
                        !MajorCatalogHelper.isAlreadyAdded(it, existingNames)
                }
                if (priorCourses.isNotEmpty()) {
                    val archiveTitle = if (language == AppLanguage.ENGLISH) {
                        "Prior Terms (Before Term $term)"
                    } else {
                        "سوابق قبل از ترم $term"
                    }
                    val archiveSemester = semesterRepository.observeSemesters().first()
                        .firstOrNull { it.title == archiveTitle }
                        ?: semesterRepository.createSemester(
                            title = archiveTitle,
                            startDate = now - 365L * dayMs,
                            endDate = now - dayMs,
                            makeActive = false
                        )
                    for (course in priorCourses) {
                        val saved = courseRepository.upsertCourse(
                            semesterId = archiveSemester.id,
                            code = course.code,
                            name = course.displayName(language),
                            units = course.units,
                            type = course.type,
                            instructor = "",
                            status = CourseStatus.PASSED,
                            finalGrade = null,
                            countInGpa = false
                        )
                        categoryUpdates[saved.id] = course.category
                        existingNames.add(GlobalSearch.normalize(course.nameFa))
                        existingNames.add(GlobalSearch.normalize(course.nameEn))
                    }
                }
                if (categoryUpdates.isNotEmpty()) {
                    degreeRoadmapStore.setCourseCategories(categoryUpdates)
                }
            }

            // 6. Save analyzed snapshot & mark onboarding complete
            degreeRoadmapStore.saveOnboardingPlanSnapshot(analysis.toSnapshot())
            degreeRoadmapStore.setOnboardingCompleted(true)

            _uiState.update {
                it.copy(isSaving = false, gateState = OnboardingGateState.COMPLETED)
            }
        }
    }
}
