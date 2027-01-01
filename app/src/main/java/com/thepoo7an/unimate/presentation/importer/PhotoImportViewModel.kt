package com.thepoo7an.unimate.presentation.importer

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.data.ai.CourseCatalogMatcher
import com.thepoo7an.unimate.data.ai.ExtractedSchedulePayload
import com.thepoo7an.unimate.data.ai.JalaliDateParser
import com.thepoo7an.unimate.data.ai.ScheduleConflictDetector
import com.thepoo7an.unimate.data.ai.ScheduleConflictReport
import com.thepoo7an.unimate.data.ai.ScheduleExamEntry
import com.thepoo7an.unimate.data.ai.SchedulePhotoParser
import com.thepoo7an.unimate.data.ai.ScheduleSessionEntry
import com.thepoo7an.unimate.data.ai.ScheduleTextParser
import com.thepoo7an.unimate.data.catalog.MajorCatalogRepository
import com.thepoo7an.unimate.data.preferences.DegreeRoadmapStore
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.repository.AssessmentRepository
import com.thepoo7an.unimate.domain.repository.ClassSessionRepository
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject

private const val TAG = "PhotoImportVM"
private const val MAX_IMAGES = 3
private const val MILLIS_PER_DAY = 86_400_000L

data class ImportCourseDraft(
    val id: String = UUID.randomUUID().toString(),
    val selected: Boolean = true,
    val name: String,
    val code: String = "",
    val units: Int = 3,
    val instructor: String = "",
    val type: CourseType = CourseType.THEORY,
    val matchedCatalog: Boolean = false
)

data class ImportSessionDraft(
    val id: String = UUID.randomUUID().toString(),
    val selected: Boolean = true,
    val courseName: String,
    val dayOfWeek: Int,
    val startMinutes: Int,
    val endMinutes: Int,
    val location: String,
    val weekType: WeekType
)

data class ImportExamDraft(
    val id: String = UUID.randomUUID().toString(),
    val selected: Boolean = true,
    val courseName: String,
    val type: AssessmentType,
    val dateJalali: String,
    val dateGregorian: String,
    val parsedDateMillis: Long?,
    val startMinutes: Int,
    val location: String,
    val seatNumber: String
)

enum class PhotoImportPhase {
    PICK,
    SCANNING,
    PREVIEW,
    SAVING,
    SUCCESS,
    ERROR
}

data class ImportResultSummary(
    val semesterTitle: String,
    val courseCount: Int,
    val sessionCount: Int,
    val examCount: Int
)

data class PhotoImportUiState(
    val phase: PhotoImportPhase = PhotoImportPhase.PICK,
    val selectedImageUris: List<Uri> = emptyList(),
    val semesterTitle: String? = null,
    val courses: List<ImportCourseDraft> = emptyList(),
    val sessions: List<ImportSessionDraft> = emptyList(),
    val exams: List<ImportExamDraft> = emptyList(),
    val errorMessage: String? = null,
    val isTimeoutError: Boolean = false,
    val isEmptyResultError: Boolean = false,
    val rawOcrText: String = "",
    val matchedCatalogCount: Int = 0,
    val hasCatalogLoaded: Boolean = false,
    val conflictReport: ScheduleConflictReport = ScheduleConflictReport(),
    val resultSummary: ImportResultSummary? = null
) {
    val selectedCourseCount: Int get() = courses.count { it.selected }
    val selectedSessionCount: Int get() = sessions.count { it.selected }
    val selectedExamCount: Int get() = exams.count { it.selected && it.parsedDateMillis != null }
    val canImport: Boolean
        get() = selectedCourseCount > 0 || selectedSessionCount > 0 || selectedExamCount > 0
}

@HiltViewModel
class PhotoImportViewModel @Inject constructor(
    private val parser: SchedulePhotoParser,
    private val majorCatalogRepository: MajorCatalogRepository,
    private val degreeRoadmapStore: DegreeRoadmapStore,
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository,
    private val sessionRepository: ClassSessionRepository,
    private val assessmentRepository: AssessmentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PhotoImportUiState())
    val uiState: StateFlow<PhotoImportUiState> = _uiState.asStateFlow()

    private var lastConsumedShareNonce: Long = -1L

    fun consumeSharedPayload(payload: SharedImportPayload) {
        if (payload.isEmpty || payload.nonce == lastConsumedShareNonce) return
        lastConsumedShareNonce = payload.nonce
        if (payload.uris.isNotEmpty()) {
            _uiState.update { current ->
                PhotoImportUiState(
                    phase = PhotoImportPhase.PICK,
                    selectedImageUris = payload.uris.distinct().take(MAX_IMAGES)
                )
            }
        } else if (!payload.sharedText.isNullOrBlank()) {
            parsePastedText(payload.sharedText)
        }
    }

    fun addImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _uiState.update { current ->
            val merged = (current.selectedImageUris + uris).distinct().take(MAX_IMAGES)
            current.copy(
                selectedImageUris = merged,
                errorMessage = null,
                isTimeoutError = false,
                isEmptyResultError = false,
                phase = if (current.phase == PhotoImportPhase.ERROR) PhotoImportPhase.PICK else current.phase
            )
        }
    }

    fun replaceImage(oldUri: Uri, newUri: Uri) {
        deleteTempCropIfOwned(oldUri)
        _uiState.update { current ->
            current.copy(
                selectedImageUris = current.selectedImageUris.map { if (it == oldUri) newUri else it },
                errorMessage = null,
                isTimeoutError = false,
                isEmptyResultError = false,
                phase = if (current.phase == PhotoImportPhase.ERROR) PhotoImportPhase.PICK else current.phase
            )
        }
    }

    fun removeImage(uri: Uri) {
        deleteTempCropIfOwned(uri)
        _uiState.update { current ->
            current.copy(
                selectedImageUris = current.selectedImageUris.filterNot { it == uri },
                phase = if (current.selectedImageUris.size <= 1 && current.phase == PhotoImportPhase.ERROR) {
                    PhotoImportPhase.PICK
                } else {
                    current.phase
                }
            )
        }
    }

    fun scanSelectedImages() {
        val uris = _uiState.value.selectedImageUris
        if (uris.isEmpty()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    phase = PhotoImportPhase.SCANNING,
                    errorMessage = null,
                    isTimeoutError = false,
                    isEmptyResultError = false
                )
            }
            try {
                val scanResult = parser.parseImagesWithDetails(uris)
                alignAndApplyPayload(scanResult.payload, scanResult.rawText)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Schedule photo scan timed out", e)
                _uiState.update {
                    it.copy(
                        phase = PhotoImportPhase.ERROR,
                        isTimeoutError = true,
                        isEmptyResultError = false,
                        errorMessage = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Schedule photo scan failed", e)
                _uiState.update {
                    it.copy(
                        phase = PhotoImportPhase.ERROR,
                        isTimeoutError = false,
                        isEmptyResultError = false,
                        errorMessage = e.localizedMessage ?: e.javaClass.simpleName
                    )
                }
            }
        }
    }

    fun parsePastedText(rawText: String) {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    phase = PhotoImportPhase.SCANNING,
                    errorMessage = null,
                    isTimeoutError = false,
                    isEmptyResultError = false
                )
            }
            val payload = ScheduleTextParser.parse(cleaned)
            alignAndApplyPayload(payload, cleaned)
        }
    }

    private suspend fun alignAndApplyPayload(payload: ExtractedSchedulePayload, rawText: String) {
        val selectedMajorId = runCatching { degreeRoadmapStore.selectedMajorId.first() }.getOrNull()
        val catalogCourses = runCatching {
            majorCatalogRepository.findById(selectedMajorId)?.courses.orEmpty()
        }.getOrDefault(emptyList())
        val aligned = CourseCatalogMatcher.alignPayload(payload, catalogCourses)
        applyExtractedPayload(
            payload = aligned.payload,
            rawText = rawText,
            matchedCatalogCount = aligned.matchedCourseCount,
            matchedCourseIndices = aligned.matchedCourseIndices,
            hasCatalogLoaded = catalogCourses.isNotEmpty()
        )
    }

    private fun applyExtractedPayload(
        payload: ExtractedSchedulePayload,
        rawText: String,
        matchedCatalogCount: Int,
        matchedCourseIndices: Set<Int>,
        hasCatalogLoaded: Boolean
    ) {
        val courses = payload.courses
            .mapIndexedNotNull { index, dto ->
                val cleanName = dto.name.trim()
                if (cleanName.isBlank()) return@mapIndexedNotNull null
                ImportCourseDraft(
                    name = cleanName,
                    code = dto.code.trim(),
                    units = dto.units.coerceIn(1, 6),
                    instructor = dto.instructor.trim(),
                    type = if (dto.type.equals("PRACTICAL", ignoreCase = true)) {
                        CourseType.PRACTICAL
                    } else {
                        CourseType.THEORY
                    },
                    matchedCatalog = index in matchedCourseIndices
                )
            }
            .distinctBy { normalizeKey(it.name) }

        val sessions = payload.sessions.mapNotNull { dto ->
            val cleanCourse = dto.courseName.trim()
            if (cleanCourse.isBlank()) return@mapNotNull null
            val start = (dto.startHour.coerceIn(0, 23) * 60) + dto.startMinute.coerceIn(0, 59)
            val rawEnd = (dto.endHour.coerceIn(0, 23) * 60) + dto.endMinute.coerceIn(0, 59)
            val end = if (rawEnd > start) rawEnd else (start + 90).coerceAtMost(23 * 60 + 59)
            ImportSessionDraft(
                courseName = cleanCourse,
                dayOfWeek = dto.dayOfWeek.coerceIn(0, 6),
                startMinutes = start,
                endMinutes = end,
                location = dto.location.trim(),
                weekType = when (dto.weekType.uppercase()) {
                    "ODD" -> WeekType.ODD
                    "EVEN" -> WeekType.EVEN
                    else -> WeekType.EVERY
                }
            )
        }

        val exams = payload.exams.mapNotNull { dto ->
            val cleanCourse = dto.courseName.trim()
            if (cleanCourse.isBlank()) return@mapNotNull null
            val parsedMillis = JalaliDateParser.parseToEpochMillis(
                dateJalali = dto.dateJalali,
                dateGregorian = dto.dateGregorian
            )
            ImportExamDraft(
                courseName = cleanCourse,
                type = when (dto.examType.uppercase()) {
                    "MIDTERM" -> AssessmentType.MIDTERM
                    "QUIZ" -> AssessmentType.QUIZ
                    "PROJECT" -> AssessmentType.PROJECT
                    "OTHER" -> AssessmentType.OTHER
                    else -> AssessmentType.FINAL
                },
                dateJalali = JalaliDateParser.normalizeDigits(dto.dateJalali.trim()),
                dateGregorian = dto.dateGregorian.trim(),
                parsedDateMillis = parsedMillis,
                startMinutes = (dto.startHour.coerceIn(0, 23) * 60) + dto.startMinute.coerceIn(0, 59),
                location = dto.location.trim(),
                seatNumber = dto.seatNumber.trim()
            )
        }

        if (courses.isEmpty() && sessions.isEmpty() && exams.isEmpty()) {
            _uiState.update {
                it.copy(
                    phase = PhotoImportPhase.ERROR,
                    isEmptyResultError = true,
                    isTimeoutError = false,
                    errorMessage = null,
                    rawOcrText = rawText,
                    matchedCatalogCount = 0,
                    hasCatalogLoaded = hasCatalogLoaded,
                    conflictReport = ScheduleConflictReport()
                )
            }
            return
        }

        // Ensure every session/exam course name has a course entry in preview.
        val knownKeys = courses.map { normalizeKey(it.name) }.toMutableSet()
        val synthesizedCourses = buildList {
            addAll(courses)
            (sessions.map { it.courseName } + exams.map { it.courseName }).forEach { name ->
                val key = normalizeKey(name)
                if (knownKeys.add(key)) {
                    add(ImportCourseDraft(name = name, units = 3))
                }
            }
        }

        val conflicts = detectConflicts(sessions, exams)
        _uiState.update {
            it.copy(
                phase = PhotoImportPhase.PREVIEW,
                semesterTitle = payload.semesterTitle?.trim()?.takeIf { title -> title.isNotBlank() },
                courses = synthesizedCourses,
                sessions = sessions,
                exams = exams,
                rawOcrText = rawText,
                matchedCatalogCount = matchedCatalogCount,
                hasCatalogLoaded = hasCatalogLoaded,
                conflictReport = conflicts,
                errorMessage = null
            )
        }
    }

    fun toggleCourse(id: String) {
        _uiState.update { state ->
            state.copy(
                courses = state.courses.map { if (it.id == id) it.copy(selected = !it.selected) else it }
            )
        }
    }

    fun toggleSession(id: String) {
        _uiState.update { state ->
            val updated = state.sessions.map { if (it.id == id) it.copy(selected = !it.selected) else it }
            state.copy(
                sessions = updated,
                conflictReport = detectConflicts(updated, state.exams)
            )
        }
    }

    fun toggleExam(id: String) {
        _uiState.update { state ->
            val updated = state.exams.map { if (it.id == id) it.copy(selected = !it.selected) else it }
            state.copy(
                exams = updated,
                conflictReport = detectConflicts(state.sessions, updated)
            )
        }
    }

    fun updateCourse(id: String, name: String, units: Int, instructor: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        _uiState.update { state ->
            val oldName = state.courses.firstOrNull { it.id == id }?.name
            val updatedCourses = state.courses.map {
                if (it.id == id) {
                    it.copy(name = cleanName, units = units.coerceIn(1, 6), instructor = instructor.trim())
                } else {
                    it
                }
            }
            val updatedSessions = if (oldName != null) {
                state.sessions.map {
                    if (normalizeKey(it.courseName) == normalizeKey(oldName)) it.copy(courseName = cleanName) else it
                }
            } else {
                state.sessions
            }
            val updatedExams = if (oldName != null) {
                state.exams.map {
                    if (normalizeKey(it.courseName) == normalizeKey(oldName)) it.copy(courseName = cleanName) else it
                }
            } else {
                state.exams
            }
            state.copy(
                courses = updatedCourses,
                sessions = updatedSessions,
                exams = updatedExams,
                conflictReport = detectConflicts(updatedSessions, updatedExams)
            )
        }
    }

    fun updateExam(id: String, dateJalali: String, startTimeText: String, location: String) {
        val parsedDate = JalaliDateParser.parseToEpochMillis(dateJalali = dateJalali)
        val parsedMinutes = parseHourMinute(startTimeText)
        _uiState.update { state ->
            val updatedExams = state.exams.map { exam ->
                if (exam.id == id) {
                    exam.copy(
                        dateJalali = JalaliDateParser.normalizeDigits(dateJalali.trim()),
                        parsedDateMillis = parsedDate ?: exam.parsedDateMillis,
                        startMinutes = parsedMinutes ?: exam.startMinutes,
                        location = location.trim()
                    )
                } else {
                    exam
                }
            }
            state.copy(
                exams = updatedExams,
                conflictReport = detectConflicts(state.sessions, updatedExams)
            )
        }
    }

    fun importToSchedule(defaultSemesterTitle: String) {
        val snapshot = _uiState.value
        if (!snapshot.canImport || snapshot.phase == PhotoImportPhase.SAVING) return

        viewModelScope.launch {
            _uiState.update { it.copy(phase = PhotoImportPhase.SAVING, errorMessage = null) }
            try {
                val activeSemester = semesterRepository.observeActiveSemester().first()
                    ?: run {
                        val startMillis = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                        semesterRepository.createSemester(
                            title = snapshot.semesterTitle ?: defaultSemesterTitle,
                            startDate = startMillis,
                            endDate = startMillis + (16 * 7L * MILLIS_PER_DAY),
                            makeActive = true
                        )
                    }

                val existingCourses = courseRepository.observeCoursesBySemester(activeSemester.id).first()
                val courseIdByKey = existingCourses.associate { normalizeKey(it.name) to it.id }.toMutableMap()

                var importedCourses = 0
                snapshot.courses.filter { it.selected }.forEach { draft ->
                    val key = normalizeKey(draft.name)
                    if (!courseIdByKey.containsKey(key)) {
                        val saved = courseRepository.upsertCourse(
                            semesterId = activeSemester.id,
                            code = draft.code,
                            name = draft.name,
                            units = draft.units,
                            type = draft.type,
                            instructor = draft.instructor,
                            status = CourseStatus.IN_PROGRESS,
                            finalGrade = null,
                            countInGpa = true
                        )
                        courseIdByKey[key] = saved.id
                        importedCourses++
                    }
                }

                suspend fun resolveCourseId(courseName: String): String {
                    val key = normalizeKey(courseName)
                    courseIdByKey[key]?.let { return it }
                    val created = courseRepository.upsertCourse(
                        semesterId = activeSemester.id,
                        code = "",
                        name = courseName.trim(),
                        units = 3,
                        type = CourseType.THEORY,
                        instructor = "",
                        status = CourseStatus.IN_PROGRESS,
                        finalGrade = null,
                        countInGpa = true
                    )
                    courseIdByKey[key] = created.id
                    importedCourses++
                    return created.id
                }

                var importedSessions = 0
                snapshot.sessions.filter { it.selected }.forEach { session ->
                    val courseId = resolveCourseId(session.courseName)
                    sessionRepository.upsertSession(
                        courseId = courseId,
                        dayOfWeek = session.dayOfWeek,
                        startTime = session.startMinutes,
                        endTime = session.endMinutes,
                        location = session.location,
                        weekType = session.weekType
                    )
                    importedSessions++
                }

                var importedExams = 0
                snapshot.exams.filter { it.selected && it.parsedDateMillis != null }.forEach { exam ->
                    val courseId = resolveCourseId(exam.courseName)
                    val titlePrefix = when (exam.type) {
                        AssessmentType.FINAL -> "امتحان پایان‌ترم"
                        AssessmentType.MIDTERM -> "امتحان میان‌ترم"
                        AssessmentType.QUIZ -> "کوییز"
                        AssessmentType.PROJECT -> "پروژه"
                        AssessmentType.OTHER -> "ارزیابی"
                    }
                    assessmentRepository.upsertAssessment(
                        courseId = courseId,
                        type = exam.type,
                        title = "$titlePrefix ${exam.courseName}",
                        date = exam.parsedDateMillis!!,
                        startTime = exam.startMinutes,
                        location = exam.location,
                        seatNumber = exam.seatNumber,
                        score = null,
                        maxScore = 20.0,
                        weight = if (exam.type == AssessmentType.FINAL) 100.0 else 0.0
                    )
                    importedExams++
                }

                _uiState.update {
                    it.copy(
                        phase = PhotoImportPhase.SUCCESS,
                        resultSummary = ImportResultSummary(
                            semesterTitle = activeSemester.title,
                            courseCount = importedCourses,
                            sessionCount = importedSessions,
                            examCount = importedExams
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed importing extracted schedule", e)
                _uiState.update {
                    it.copy(
                        phase = PhotoImportPhase.ERROR,
                        errorMessage = e.localizedMessage ?: e.javaClass.simpleName
                    )
                }
            }
        }
    }

    fun resetToPicker() {
        _uiState.value.selectedImageUris.forEach(::deleteTempCropIfOwned)
        _uiState.value = PhotoImportUiState()
    }

    override fun onCleared() {
        _uiState.value.selectedImageUris.forEach(::deleteTempCropIfOwned)
        super.onCleared()
    }

    private fun detectConflicts(
        sessions: List<ImportSessionDraft>,
        exams: List<ImportExamDraft>
    ): ScheduleConflictReport = ScheduleConflictDetector.detect(
        sessions = sessions.filter { it.selected }.map {
            ScheduleSessionEntry(
                id = it.id,
                courseName = it.courseName,
                dayOfWeek = it.dayOfWeek,
                startMinutes = it.startMinutes,
                endMinutes = it.endMinutes,
                weekType = it.weekType
            )
        },
        exams = exams.filter { it.selected && it.parsedDateMillis != null }.map {
            ScheduleExamEntry(
                id = it.id,
                courseName = it.courseName,
                dateMillis = it.parsedDateMillis!!,
                startMinutes = it.startMinutes
            )
        }
    )

    private fun deleteTempCropIfOwned(uri: Uri) {
        if (uri.scheme != "file") return
        val path = uri.path ?: return
        runCatching {
            val file = File(path)
            if (file.parentFile?.name == "cropped_imports" && file.exists()) {
                file.delete()
            }
        }
    }

    private fun parseHourMinute(raw: String): Int? {
        val parts = JalaliDateParser.normalizeDigits(raw.trim()).split(':')
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    private fun normalizeKey(name: String): String =
        name.trim()
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace("\u200c", " ")
            .replace(Regex("\\s+"), " ")
            .lowercase()
}
