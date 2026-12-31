package com.thepoo7an.unimate.presentation.onboarding

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.data.ai.ExtractedCourseDto
import com.thepoo7an.unimate.data.ai.ExtractedExamDto
import com.thepoo7an.unimate.data.ai.ExtractedSchedulePayload
import com.thepoo7an.unimate.data.ai.ExtractedSessionDto
import com.thepoo7an.unimate.data.ai.JalaliDateParser
import com.thepoo7an.unimate.data.ai.SchedulePhotoParser
import com.thepoo7an.unimate.data.catalog.MajorCatalogRepository
import com.thepoo7an.unimate.data.preferences.DegreeLevel
import com.thepoo7an.unimate.data.preferences.DegreeRoadmapStore
import com.thepoo7an.unimate.data.preferences.StudentProfile
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.planning.DegreeCategory
import com.thepoo7an.unimate.domain.planning.MajorCatalogHelper
import com.thepoo7an.unimate.domain.planning.OnboardingAnalysis
import com.thepoo7an.unimate.domain.planning.OnboardingAnalyzer
import com.thepoo7an.unimate.domain.planning.ResolvedMajorChart
import com.thepoo7an.unimate.domain.repository.AssessmentRepository
import com.thepoo7an.unimate.domain.repository.ClassSessionRepository
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import com.thepoo7an.unimate.domain.search.GlobalSearch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "FullOnboardingVM"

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
    val isSaving: Boolean = false,
    val scannedSemesterTitle: String? = null,
    val scannedCourses: List<ExtractedCourseDto> = emptyList(),
    val scannedSessions: List<ExtractedSessionDto> = emptyList(),
    val scannedExams: List<ExtractedExamDto> = emptyList(),
    val scannedTotalCourseCount: Int = 0,
    val isScanningPhoto: Boolean = false,
    val photoScanError: String? = null,
    val photoScanEmpty: Boolean = false,
    val photoScanTimeout: Boolean = false
) {
    val hasScannedData: Boolean
        get() = scannedTotalCourseCount > 0 || scannedSessions.isNotEmpty() || scannedExams.isNotEmpty()

    val selectedMajor: ResolvedMajorChart?
        get() = if (isCustomMajor) null else majors.firstOrNull { it.id == selectedMajorId }

    val effectiveMajorNameReady: Boolean
        get() = (!isCustomMajor && selectedMajor != null) || (isCustomMajor && customMajorName.trim().isNotEmpty())

    val canProceedFromStep0: Boolean
        get() = fullName.trim().isNotEmpty() && effectiveMajorNameReady

    val currentTermUnits: Int
        get() {
            val major = selectedMajor
            val extraUnits = scannedCourses.sumOf { it.units.coerceIn(1, 6) }
            return if (major != null) {
                major.courses.filter { it.code in selectedCurrentCourseCodes }.sumOf { it.units } + extraUnits
            } else {
                if (extraUnits > 0) extraUnits.coerceIn(1, 30) else manualCurrentUnits.coerceIn(0, 30)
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
    private val courseRepository: CourseRepository,
    private val sessionRepository: ClassSessionRepository,
    private val assessmentRepository: AssessmentRepository,
    private val schedulePhotoParser: SchedulePhotoParser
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

    fun scanRegistrationPhotos(uris: List<Uri>) {
        if (uris.isEmpty() || _uiState.value.isScanningPhoto) return
        val safeUris = uris.distinct().take(3)
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanningPhoto = true,
                    photoScanError = null,
                    photoScanEmpty = false,
                    photoScanTimeout = false
                )
            }
            try {
                val payload = schedulePhotoParser.parseImages(safeUris)
                applyScannedRegistrationPayload(payload)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Onboarding photo scan timed out", e)
                _uiState.update {
                    it.copy(
                        isScanningPhoto = false,
                        photoScanTimeout = true,
                        photoScanEmpty = false,
                        photoScanError = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Onboarding photo scan failed", e)
                _uiState.update {
                    it.copy(
                        isScanningPhoto = false,
                        photoScanTimeout = false,
                        photoScanEmpty = false,
                        photoScanError = e.localizedMessage ?: e.javaClass.simpleName
                    )
                }
            }
        }
    }

    private fun applyScannedRegistrationPayload(payload: ExtractedSchedulePayload) {
        val cleanedCourses = payload.courses
            .mapNotNull { dto ->
                val cleanName = dto.name.trim()
                if (cleanName.isBlank()) return@mapNotNull null
                dto.copy(
                    name = cleanName,
                    code = dto.code.trim(),
                    units = dto.units.coerceIn(1, 6),
                    instructor = dto.instructor.trim()
                )
            }
            .distinctBy { GlobalSearch.normalize(it.name) }

        val sessions = payload.sessions.filter { it.courseName.isNotBlank() }
        val exams = payload.exams.filter { it.courseName.isNotBlank() }

        val knownKeys = cleanedCourses.map { GlobalSearch.normalize(it.name) }.toMutableSet()
        val allExtractedCourses = buildList {
            addAll(cleanedCourses)
            (sessions.map { it.courseName } + exams.map { it.courseName }).forEach { rawName ->
                val clean = rawName.trim()
                val key = GlobalSearch.normalize(clean)
                if (clean.isNotBlank() && knownKeys.add(key)) {
                    add(ExtractedCourseDto(name = clean, units = 3))
                }
            }
        }

        if (allExtractedCourses.isEmpty() && sessions.isEmpty() && exams.isEmpty()) {
            _uiState.update {
                it.copy(
                    isScanningPhoto = false,
                    photoScanEmpty = true,
                    photoScanTimeout = false,
                    photoScanError = null
                )
            }
            return
        }

        _uiState.update { state ->
            val major = state.selectedMajor
            val matchedCodes = mutableSetOf<String>()
            val unmatchedCourses = mutableListOf<ExtractedCourseDto>()

            if (major != null) {
                for (dto in allExtractedCourses) {
                    val norm = GlobalSearch.normalize(dto.name)
                    val matched = major.courses.firstOrNull {
                        GlobalSearch.normalize(it.nameFa) == norm ||
                            GlobalSearch.normalize(it.nameEn) == norm ||
                            (dto.code.isNotBlank() && it.code.equals(dto.code, ignoreCase = true))
                    }
                    if (matched != null) {
                        matchedCodes.add(matched.code)
                    } else {
                        unmatchedCourses.add(dto)
                    }
                }
            } else {
                unmatchedCourses.addAll(allExtractedCourses)
            }

            val totalUnits = allExtractedCourses.sumOf { it.units.coerceIn(1, 6) }.coerceIn(1, 30)
            val nextSelectedCodes = if (major != null && (matchedCodes.isNotEmpty() || unmatchedCourses.isNotEmpty())) {
                matchedCodes
            } else {
                state.selectedCurrentCourseCodes
            }

            state.copy(
                isScanningPhoto = false,
                photoScanError = null,
                photoScanEmpty = false,
                photoScanTimeout = false,
                scannedSemesterTitle = payload.semesterTitle?.trim()?.takeIf { it.isNotBlank() },
                selectedCurrentCourseCodes = nextSelectedCodes,
                markedPassedCourseCodes = state.markedPassedCourseCodes - nextSelectedCodes,
                scannedCourses = unmatchedCourses,
                scannedSessions = sessions,
                scannedExams = exams,
                scannedTotalCourseCount = allExtractedCourses.size,
                manualCurrentUnits = if (major == null) totalUnits else state.manualCurrentUnits
            )
        }
    }

    fun clearScannedRegistration() {
        _uiState.update { state ->
            val major = state.selectedMajor
            val defaultCurrent = major?.courses
                ?.filter { it.recommendedTerm == state.selectedTerm }
                ?.map { it.code }
                ?.toSet()
                ?: emptySet()
            state.copy(
                scannedSemesterTitle = null,
                scannedCourses = emptyList(),
                scannedSessions = emptyList(),
                scannedExams = emptyList(),
                scannedTotalCourseCount = 0,
                photoScanError = null,
                photoScanEmpty = false,
                photoScanTimeout = false,
                selectedCurrentCourseCodes = defaultCurrent
            )
        }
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
                val title = state.scannedSemesterTitle
                    ?: if (language == AppLanguage.ENGLISH) "Term $term" else "ترم $term"
                semesterRepository.createSemester(
                    title = title,
                    startDate = now,
                    endDate = now + 120L * dayMs,
                    makeActive = true
                )
            }

            // 5. Import selected current-term, marked passed catalog courses, and any AI-scanned registration items
            val existingAllCourses = courseRepository.observeAllCourses().first()
            val existingActiveCourses = existingAllCourses.filter { it.semesterId == activeSemester.id }
            val existingNames = MajorCatalogHelper.existingCourseNames(existingAllCourses).toMutableSet()
            val courseIdByKey = existingActiveCourses
                .associate { GlobalSearch.normalize(it.name) to it.id }
                .toMutableMap()
            val categoryUpdates = mutableMapOf<String, DegreeCategory>()

            if (major != null) {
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
                    val faKey = GlobalSearch.normalize(course.nameFa)
                    val enKey = GlobalSearch.normalize(course.nameEn)
                    existingNames.add(faKey)
                    existingNames.add(enKey)
                    courseIdByKey[faKey] = saved.id
                    courseIdByKey[enKey] = saved.id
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
            }

            // Persist unmatched AI-scanned courses (or all scanned courses for custom major)
            for (draft in state.scannedCourses) {
                val key = GlobalSearch.normalize(draft.name)
                if (key.isNotBlank() && !courseIdByKey.containsKey(key)) {
                    val saved = courseRepository.upsertCourse(
                        semesterId = activeSemester.id,
                        code = draft.code,
                        name = draft.name,
                        units = draft.units.coerceIn(1, 6),
                        type = if (draft.type.equals("PRACTICAL", ignoreCase = true)) {
                            CourseType.PRACTICAL
                        } else {
                            CourseType.THEORY
                        },
                        instructor = draft.instructor,
                        status = CourseStatus.IN_PROGRESS,
                        finalGrade = null,
                        countInGpa = true
                    )
                    courseIdByKey[key] = saved.id
                    existingNames.add(key)
                }
            }

            suspend fun resolveActiveCourseId(rawName: String): String {
                val clean = rawName.trim()
                val key = GlobalSearch.normalize(clean)
                courseIdByKey[key]?.let { return it }
                val matchedCatalog = major?.courses?.firstOrNull {
                    GlobalSearch.normalize(it.nameFa) == key || GlobalSearch.normalize(it.nameEn) == key
                }
                if (matchedCatalog != null) {
                    courseIdByKey[GlobalSearch.normalize(matchedCatalog.nameFa)]?.let { return it }
                    courseIdByKey[GlobalSearch.normalize(matchedCatalog.nameEn)]?.let { return it }
                }
                val created = courseRepository.upsertCourse(
                    semesterId = activeSemester.id,
                    code = matchedCatalog?.code ?: "",
                    name = clean,
                    units = matchedCatalog?.units ?: 3,
                    type = matchedCatalog?.type ?: CourseType.THEORY,
                    instructor = "",
                    status = CourseStatus.IN_PROGRESS,
                    finalGrade = null,
                    countInGpa = true
                )
                courseIdByKey[key] = created.id
                if (matchedCatalog != null) {
                    categoryUpdates[created.id] = matchedCatalog.category
                }
                return created.id
            }

            // Persist AI-scanned weekly sessions
            for (session in state.scannedSessions) {
                val cleanCourse = session.courseName.trim()
                if (cleanCourse.isBlank()) continue
                val startMin = (session.startHour.coerceIn(0, 23) * 60) + session.startMinute.coerceIn(0, 59)
                val rawEnd = (session.endHour.coerceIn(0, 23) * 60) + session.endMinute.coerceIn(0, 59)
                val endMin = if (rawEnd > startMin) rawEnd else (startMin + 90).coerceAtMost(23 * 60 + 59)
                val courseId = resolveActiveCourseId(cleanCourse)
                sessionRepository.upsertSession(
                    courseId = courseId,
                    dayOfWeek = session.dayOfWeek.coerceIn(0, 6),
                    startTime = startMin,
                    endTime = endMin,
                    location = session.location.trim(),
                    weekType = when (session.weekType.uppercase()) {
                        "ODD" -> WeekType.ODD
                        "EVEN" -> WeekType.EVEN
                        else -> WeekType.EVERY
                    }
                )
            }

            // Persist AI-scanned exams with valid parsed dates
            for (exam in state.scannedExams) {
                val cleanCourse = exam.courseName.trim()
                if (cleanCourse.isBlank()) continue
                val parsedDate = JalaliDateParser.parseToEpochMillis(
                    dateJalali = exam.dateJalali,
                    dateGregorian = exam.dateGregorian
                ) ?: continue
                val courseId = resolveActiveCourseId(cleanCourse)
                val assessmentType = when (exam.examType.uppercase()) {
                    "MIDTERM" -> AssessmentType.MIDTERM
                    "QUIZ" -> AssessmentType.QUIZ
                    "PROJECT" -> AssessmentType.PROJECT
                    "OTHER" -> AssessmentType.OTHER
                    else -> AssessmentType.FINAL
                }
                val titlePrefix = if (language == AppLanguage.ENGLISH) {
                    when (assessmentType) {
                        AssessmentType.FINAL -> "Final Exam"
                        AssessmentType.MIDTERM -> "Midterm Exam"
                        AssessmentType.QUIZ -> "Quiz"
                        AssessmentType.PROJECT -> "Project"
                        AssessmentType.OTHER -> "Assessment"
                    }
                } else {
                    when (assessmentType) {
                        AssessmentType.FINAL -> "امتحان پایان‌ترم"
                        AssessmentType.MIDTERM -> "امتحان میان‌ترم"
                        AssessmentType.QUIZ -> "کوییز"
                        AssessmentType.PROJECT -> "پروژه"
                        AssessmentType.OTHER -> "ارزیابی"
                    }
                }
                val startMin = (exam.startHour.coerceIn(0, 23) * 60) + exam.startMinute.coerceIn(0, 59)
                assessmentRepository.upsertAssessment(
                    courseId = courseId,
                    type = assessmentType,
                    title = "$titlePrefix $cleanCourse",
                    date = parsedDate,
                    startTime = startMin,
                    location = exam.location.trim(),
                    seatNumber = exam.seatNumber.trim(),
                    score = null,
                    maxScore = maxGrade,
                    weight = if (assessmentType == AssessmentType.FINAL) 100.0 else 0.0
                )
            }

            if (categoryUpdates.isNotEmpty()) {
                degreeRoadmapStore.setCourseCategories(categoryUpdates)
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
