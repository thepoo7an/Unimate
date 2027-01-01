package com.thepoo7an.unimate.presentation.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.data.catalog.MajorCatalogRepository
import com.thepoo7an.unimate.data.preferences.DegreeRoadmapStore
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.Semester
import com.thepoo7an.unimate.domain.planning.DegreeCategory
import com.thepoo7an.unimate.domain.planning.MajorCatalogCourse
import com.thepoo7an.unimate.domain.planning.MajorCatalogHelper
import com.thepoo7an.unimate.domain.planning.MajorGroup
import com.thepoo7an.unimate.domain.planning.PastImportMode
import com.thepoo7an.unimate.domain.planning.ResolvedMajorChart
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import com.thepoo7an.unimate.domain.search.GlobalSearch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

sealed interface CatalogFeedback {
    data class RoadmapApplied(val majorName: String, val prereqCount: Int) : CatalogFeedback
    data class CoursesImported(val count: Int, val skipped: Int) : CatalogFeedback
    data class PastTermsImported(val count: Int, val termsCreated: Int, val overdueCount: Int) : CatalogFeedback
    data object NoActiveSemester : CatalogFeedback
}

data class MajorCatalogUiState(
    val isLoading: Boolean = true,
    val majors: List<ResolvedMajorChart> = emptyList(),
    val savedMajorId: String? = null,
    val activeMajorId: String? = null,
    val isPickingMajor: Boolean = true,
    val isPastTermsWizardOpen: Boolean = false,
    val wizardCurrentTerm: Int = 5,
    val wizardMode: PastImportMode = PastImportMode.ARCHIVE,
    val wizardCheckedCodes: Set<String> = emptySet(),
    val wizardGradeInputs: Map<String, String> = emptyMap(),
    val wizardPriorGpaInput: String = "",
    val majorGroupFilter: MajorGroup? = null,
    val majorQuery: String = "",
    val courseQuery: String = "",
    val termFilter: Int? = null,
    val selectedCourseCodes: Set<String> = emptySet(),
    val existingNormalizedCourseNames: Set<String> = emptySet(),
    val activeSemester: Semester? = null,
    val isBusy: Boolean = false,
    val feedback: CatalogFeedback? = null
) {
    val activeMajor: ResolvedMajorChart?
        get() = majors.firstOrNull { it.id == activeMajorId }
}

private data class CatalogLocalState(
    val isLoading: Boolean = true,
    val majors: List<ResolvedMajorChart> = emptyList(),
    val activeMajorId: String? = null,
    val isPickingMajor: Boolean = true,
    val isPastTermsWizardOpen: Boolean = false,
    val wizardCurrentTerm: Int = 5,
    val wizardMode: PastImportMode = PastImportMode.ARCHIVE,
    val wizardCheckedCodes: Set<String> = emptySet(),
    val wizardGradeInputs: Map<String, String> = emptyMap(),
    val wizardPriorGpaInput: String = "",
    val hasInitializedSelection: Boolean = false,
    val majorGroupFilter: MajorGroup? = null,
    val majorQuery: String = "",
    val courseQuery: String = "",
    val termFilter: Int? = null,
    val selectedCourseCodes: Set<String> = emptySet(),
    val isBusy: Boolean = false,
    val feedback: CatalogFeedback? = null
)

@HiltViewModel
class MajorCatalogViewModel @Inject constructor(
    private val majorCatalogRepository: MajorCatalogRepository,
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository,
    private val degreeRoadmapStore: DegreeRoadmapStore
) : ViewModel() {

    private val localState = MutableStateFlow(CatalogLocalState())

    val uiState: StateFlow<MajorCatalogUiState> = combine(
        localState,
        degreeRoadmapStore.selectedMajorId,
        courseRepository.observeAllCourses(),
        semesterRepository.observeActiveSemester()
    ) { local, savedMajorId, allCourses, activeSemester ->
        val existingNames = MajorCatalogHelper.existingCourseNames(allCourses)
        val effectiveMajorId = local.activeMajorId ?: savedMajorId
        val showPicker = if (!local.hasInitializedSelection) savedMajorId == null else local.isPickingMajor
        MajorCatalogUiState(
            isLoading = local.isLoading,
            majors = local.majors,
            savedMajorId = savedMajorId,
            activeMajorId = effectiveMajorId,
            isPickingMajor = showPicker || effectiveMajorId == null,
            isPastTermsWizardOpen = local.isPastTermsWizardOpen && effectiveMajorId != null,
            wizardCurrentTerm = local.wizardCurrentTerm,
            wizardMode = local.wizardMode,
            wizardCheckedCodes = local.wizardCheckedCodes,
            wizardGradeInputs = local.wizardGradeInputs,
            wizardPriorGpaInput = local.wizardPriorGpaInput,
            majorGroupFilter = local.majorGroupFilter,
            majorQuery = local.majorQuery,
            courseQuery = local.courseQuery,
            termFilter = local.termFilter,
            selectedCourseCodes = local.selectedCourseCodes,
            existingNormalizedCourseNames = existingNames,
            activeSemester = activeSemester,
            isBusy = local.isBusy,
            feedback = local.feedback
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MajorCatalogUiState())

    init {
        viewModelScope.launch {
            val loaded = majorCatalogRepository.getMajors()
            val savedId = degreeRoadmapStore.selectedMajorId.first()
            val savedTerm = degreeRoadmapStore.currentTerm.first()
            val savedGpa = degreeRoadmapStore.priorCumulativeGpa.first()
            localState.update {
                it.copy(
                    isLoading = false,
                    majors = loaded,
                    activeMajorId = savedId,
                    wizardCurrentTerm = (savedTerm ?: 5).coerceIn(2, 8),
                    wizardPriorGpaInput = savedGpa?.let { g -> String.format(Locale.US, "%.2f", g) }.orEmpty(),
                    isPickingMajor = savedId == null,
                    hasInitializedSelection = true
                )
            }
        }
    }

    fun openMajorPicker() {
        localState.update { it.copy(isPickingMajor = true, feedback = null) }
    }

    fun cancelMajorPickerIfSelected() {
        localState.update { state ->
            if (state.activeMajorId != null) state.copy(isPickingMajor = false) else state
        }
    }

    fun setMajorGroupFilter(group: MajorGroup?) {
        localState.update { it.copy(majorGroupFilter = group) }
    }

    fun setMajorQuery(query: String) {
        localState.update { it.copy(majorQuery = query) }
    }

    fun selectMajor(majorId: String) {
        localState.update {
            it.copy(
                activeMajorId = majorId,
                isPickingMajor = false,
                hasInitializedSelection = true,
                courseQuery = "",
                termFilter = null,
                selectedCourseCodes = emptySet(),
                feedback = null
            )
        }
    }

    fun setCourseQuery(query: String) {
        localState.update { it.copy(courseQuery = query) }
    }

    fun setTermFilter(term: Int?) {
        localState.update { it.copy(termFilter = term) }
    }

    fun toggleCourseSelection(code: String) {
        localState.update { state ->
            val updated = state.selectedCourseCodes.toMutableSet()
            if (!updated.add(code)) updated.remove(code)
            state.copy(selectedCourseCodes = updated, feedback = null)
        }
    }

    fun selectAllVisible(courses: List<MajorCatalogCourse>, existingNames: Set<String>) {
        localState.update { state ->
            val addable = courses
                .filterNot { MajorCatalogHelper.isAlreadyAdded(it, existingNames) }
                .map { it.code }
                .toSet()
            state.copy(selectedCourseCodes = state.selectedCourseCodes + addable, feedback = null)
        }
    }

    fun clearSelection() {
        localState.update { it.copy(selectedCourseCodes = emptySet(), feedback = null) }
    }

    fun clearFeedback() {
        localState.update { it.copy(feedback = null) }
    }

    fun openPastTermsWizard() {
        val snapshot = uiState.value
        val major = snapshot.activeMajor ?: return
        val term = snapshot.wizardCurrentTerm.coerceIn(2, 8)
        val prechecked = precheckPriorCourses(major, term, snapshot.existingNormalizedCourseNames)
        localState.update {
            it.copy(
                isPastTermsWizardOpen = true,
                wizardCurrentTerm = term,
                wizardCheckedCodes = prechecked,
                feedback = null
            )
        }
    }

    fun closePastTermsWizard() {
        localState.update { it.copy(isPastTermsWizardOpen = false) }
    }

    fun setWizardCurrentTerm(term: Int) {
        val clamped = term.coerceIn(2, 8)
        val snapshot = uiState.value
        val major = snapshot.activeMajor ?: return
        val prechecked = precheckPriorCourses(major, clamped, snapshot.existingNormalizedCourseNames)
        localState.update {
            it.copy(
                wizardCurrentTerm = clamped,
                wizardCheckedCodes = prechecked,
                feedback = null
            )
        }
    }

    fun setWizardMode(mode: PastImportMode) {
        localState.update { it.copy(wizardMode = mode, feedback = null) }
    }

    fun toggleWizardCourse(code: String) {
        localState.update { state ->
            val updated = state.wizardCheckedCodes.toMutableSet()
            if (!updated.add(code)) updated.remove(code)
            state.copy(wizardCheckedCodes = updated, feedback = null)
        }
    }

    fun setWizardGradeInput(code: String, value: String) {
        localState.update { state ->
            val updated = state.wizardGradeInputs.toMutableMap()
            if (value.isBlank()) updated.remove(code) else updated[code] = value.take(6)
            state.copy(wizardGradeInputs = updated)
        }
    }

    fun setWizardPriorGpaInput(value: String) {
        localState.update { it.copy(wizardPriorGpaInput = value.take(6)) }
    }

    private fun precheckPriorCourses(
        major: ResolvedMajorChart,
        currentTerm: Int,
        existingNames: Set<String>
    ): Set<String> = major.courses
        .filter { it.recommendedTerm < currentTerm && !MajorCatalogHelper.isAlreadyAdded(it, existingNames) }
        .map { it.code }
        .toSet()

    fun importPastTerms(
        language: AppLanguage,
        passingGrade: Double = 10.0,
        maxGrade: Double = 20.0
    ) {
        val snapshot = uiState.value
        val major = snapshot.activeMajor ?: return
        val currentTerm = snapshot.wizardCurrentTerm.coerceIn(2, 8)
        val mode = snapshot.wizardMode
        val checkedCodes = snapshot.wizardCheckedCodes
        val gradeInputs = snapshot.wizardGradeInputs
        val priorGpaInput = snapshot.wizardPriorGpaInput

        viewModelScope.launch {
            localState.update { it.copy(isBusy = true, feedback = null) }
            val now = System.currentTimeMillis()
            val dayMs = 86_400_000L

            // Ensure there is an active semester representing the student's current term first,
            // so archived past semesters never accidentally become the active semester.
            val existingSemesters = semesterRepository.observeSemesters().first().toMutableList()
            if (existingSemesters.none { it.isActive }) {
                val activeTitle = if (language == AppLanguage.ENGLISH) {
                    "Term $currentTerm"
                } else {
                    "ترم $currentTerm"
                }
                val createdActive = semesterRepository.createSemester(
                    title = activeTitle,
                    startDate = now,
                    endDate = now + 120L * dayMs,
                    makeActive = true
                )
                existingSemesters.add(createdActive)
            }

            suspend fun findOrCreatePastSemester(title: String, startDate: Long, endDate: Long): Pair<Semester, Boolean> {
                val normalized = GlobalSearch.normalize(title)
                val existing = existingSemesters.firstOrNull { GlobalSearch.normalize(it.title) == normalized }
                if (existing != null) return existing to false
                val created = semesterRepository.createSemester(
                    title = title,
                    startDate = startDate,
                    endDate = endDate,
                    makeActive = false
                )
                existingSemesters.add(created)
                return created to true
            }

            val allCoursesBefore = courseRepository.observeAllCourses().first()
            val existingNames = MajorCatalogHelper.existingCourseNames(allCoursesBefore).toMutableSet()
            val priorCoursesToSave = major.courses.filter {
                it.recommendedTerm < currentTerm &&
                    it.code in checkedCodes &&
                    !MajorCatalogHelper.isAlreadyAdded(it, existingNames)
            }

            val categoryUpdates = mutableMapOf<String, DegreeCategory>()
            var imported = 0
            var createdSemesters = 0

            if (mode == PastImportMode.ARCHIVE) {
                if (priorCoursesToSave.isNotEmpty()) {
                    val archiveTitle = if (language == AppLanguage.ENGLISH) {
                        "Prior Terms (Before Term $currentTerm)"
                    } else {
                        "سوابق قبل از ترم $currentTerm"
                    }
                    val (archiveSemester, wasCreated) = findOrCreatePastSemester(
                        title = archiveTitle,
                        startDate = now - 365L * dayMs,
                        endDate = now - dayMs
                    )
                    if (wasCreated) createdSemesters++

                    for (course in priorCoursesToSave) {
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
                        imported++
                    }
                }
                val parsedPriorGpa = MajorCatalogHelper.parseFlexibleGrade(priorGpaInput, maxGrade)
                degreeRoadmapStore.savePriorCumulativeGpa(parsedPriorGpa)
            } else {
                val groupedByTerm = priorCoursesToSave.groupBy { it.recommendedTerm }.toSortedMap()
                for ((termNumber, coursesInTerm) in groupedByTerm) {
                    val termTitle = if (language == AppLanguage.ENGLISH) {
                        "Term $termNumber"
                    } else {
                        "ترم $termNumber"
                    }
                    val offsetDays = (currentTerm - termNumber).coerceAtLeast(1) * 180L
                    val termStart = now - offsetDays * dayMs
                    val termEnd = termStart + 120L * dayMs
                    val (pastSemester, wasCreated) = findOrCreatePastSemester(
                        title = termTitle,
                        startDate = termStart,
                        endDate = termEnd
                    )
                    if (wasCreated) createdSemesters++

                    for (course in coursesInTerm) {
                        val parsedGrade = gradeInputs[course.code]
                            ?.let { MajorCatalogHelper.parseFlexibleGrade(it, maxGrade) }
                        val resolvedStatus = when {
                            parsedGrade == null -> CourseStatus.PASSED
                            parsedGrade >= passingGrade -> CourseStatus.PASSED
                            else -> CourseStatus.FAILED
                        }
                        val saved = courseRepository.upsertCourse(
                            semesterId = pastSemester.id,
                            code = course.code,
                            name = course.displayName(language),
                            units = course.units,
                            type = course.type,
                            instructor = "",
                            status = resolvedStatus,
                            finalGrade = parsedGrade,
                            countInGpa = parsedGrade != null
                        )
                        categoryUpdates[saved.id] = course.category
                        existingNames.add(GlobalSearch.normalize(course.nameFa))
                        existingNames.add(GlobalSearch.normalize(course.nameEn))
                        imported++
                    }
                }
            }

            degreeRoadmapStore.saveSelectedMajorId(major.id)
            degreeRoadmapStore.saveTargets(major.targets)
            degreeRoadmapStore.saveCurrentTerm(currentTerm)
            degreeRoadmapStore.setCourseCategories(categoryUpdates)
            val existingRules = degreeRoadmapStore.prerequisites.first()
            degreeRoadmapStore.savePrerequisites(
                MajorCatalogHelper.mergePrerequisites(existingRules, major.buildPrerequisiteRules(language))
            )

            val refreshedCourses = courseRepository.observeAllCourses().first()
            val overdueCount = MajorCatalogHelper.computeOverdueCourses(major, currentTerm, refreshedCourses).size

            localState.update {
                it.copy(
                    isBusy = false,
                    isPastTermsWizardOpen = false,
                    wizardCheckedCodes = emptySet(),
                    feedback = CatalogFeedback.PastTermsImported(
                        count = imported,
                        termsCreated = createdSemesters,
                        overdueCount = overdueCount
                    )
                )
            }
        }
    }

    fun applyMajorToRoadmap(language: AppLanguage) {
        val major = uiState.value.activeMajor ?: return
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true, feedback = null) }
            degreeRoadmapStore.saveSelectedMajorId(major.id)
            degreeRoadmapStore.saveTargets(major.targets)
            val existingRules = degreeRoadmapStore.prerequisites.first()
            val incoming = major.buildPrerequisiteRules(language)
            val merged = MajorCatalogHelper.mergePrerequisites(existingRules, incoming)
            degreeRoadmapStore.savePrerequisites(merged)
            localState.update {
                it.copy(
                    isBusy = false,
                    feedback = CatalogFeedback.RoadmapApplied(
                        majorName = major.displayName(language),
                        prereqCount = incoming.size
                    )
                )
            }
        }
    }

    fun importSelectedCourses(
        status: CourseStatus,
        language: AppLanguage,
        overrideSemesterId: String? = null
    ) {
        val snapshot = uiState.value
        val major = snapshot.activeMajor ?: return
        val selectedCodes = snapshot.selectedCourseCodes
        if (selectedCodes.isEmpty()) return

        viewModelScope.launch {
            val semesterId = overrideSemesterId
                ?: semesterRepository.observeActiveSemester().first()?.id
                ?: semesterRepository.observeSemesters().first().firstOrNull()?.id

            if (semesterId == null) {
                localState.update { it.copy(feedback = CatalogFeedback.NoActiveSemester) }
                return@launch
            }

            localState.update { it.copy(isBusy = true, feedback = null) }
            val existingNames = MajorCatalogHelper.existingCourseNames(
                courseRepository.observeAllCourses().first()
            ).toMutableSet()

            val categoryUpdates = mutableMapOf<String, DegreeCategory>()
            var imported = 0
            var skipped = 0

            val toImport = major.courses.filter { it.code in selectedCodes }
            for (course in toImport) {
                if (MajorCatalogHelper.isAlreadyAdded(course, existingNames)) {
                    skipped++
                    continue
                }
                val saved = courseRepository.upsertCourse(
                    semesterId = semesterId,
                    code = course.code,
                    name = course.displayName(language),
                    units = course.units,
                    type = course.type,
                    instructor = "",
                    status = status,
                    finalGrade = null,
                    countInGpa = true
                )
                categoryUpdates[saved.id] = course.category
                existingNames.add(GlobalSearch.normalize(course.nameFa))
                existingNames.add(GlobalSearch.normalize(course.nameEn))
                imported++
            }

            // Keep Degree Roadmap synchronized with the selected major and newly imported categories.
            degreeRoadmapStore.saveSelectedMajorId(major.id)
            degreeRoadmapStore.saveTargets(major.targets)
            degreeRoadmapStore.setCourseCategories(categoryUpdates)
            val existingRules = degreeRoadmapStore.prerequisites.first()
            val mergedRules = MajorCatalogHelper.mergePrerequisites(
                existingRules,
                major.buildPrerequisiteRules(language)
            )
            degreeRoadmapStore.savePrerequisites(mergedRules)

            localState.update {
                it.copy(
                    isBusy = false,
                    selectedCourseCodes = emptySet(),
                    feedback = CatalogFeedback.CoursesImported(count = imported, skipped = skipped)
                )
            }
        }
    }
}
