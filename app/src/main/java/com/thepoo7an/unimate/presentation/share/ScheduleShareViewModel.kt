package com.thepoo7an.unimate.presentation.share

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.data.notification.ClassScheduleAlarmScheduler
import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.repository.AssessmentRepository
import com.thepoo7an.unimate.domain.repository.ClassSessionRepository
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import com.thepoo7an.unimate.domain.share.FreeTimeWindow
import com.thepoo7an.unimate.domain.share.ScheduleShareCodec
import com.thepoo7an.unimate.domain.share.ShareDecodeResult
import com.thepoo7an.unimate.domain.share.SharedCourseDto
import com.thepoo7an.unimate.domain.share.SharedExamDto
import com.thepoo7an.unimate.domain.share.SharedFreeTimeFinder
import com.thepoo7an.unimate.domain.share.SharedSchedulePayload
import com.thepoo7an.unimate.domain.share.SharedSessionDto
import com.thepoo7an.unimate.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

data class ScheduleShareUiState(
    val shareCode: String = "",
    val qrBitmap: Bitmap? = null,
    val qrTooLarge: Boolean = false,
    val courseCount: Int = 0,
    val sessionCount: Int = 0,
    val examCount: Int = 0,
    val importInput: String = "",
    val pendingImport: SharedSchedulePayload? = null,
    val sharedFreeSlots: List<FreeTimeWindow> = emptyList(),
    val importError: Boolean = false,
    val importSuccess: Boolean = false,
    val hasActiveSemester: Boolean = false
)

@HiltViewModel
class ScheduleShareViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository,
    private val sessionRepository: ClassSessionRepository,
    private val assessmentRepository: AssessmentRepository,
    private val classScheduleAlarmScheduler: ClassScheduleAlarmScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScheduleShareUiState())
    val uiState: StateFlow<ScheduleShareUiState> = _uiState.asStateFlow()

    init {
        loadSharePayload()
    }

    fun loadSharePayload() {
        viewModelScope.launch {
            val semester = semesterRepository.observeActiveSemester().first()
            if (semester == null) {
                _uiState.update { it.copy(hasActiveSemester = false, shareCode = "", qrBitmap = null) }
                return@launch
            }
            val courses = courseRepository.observeCoursesBySemester(semester.id).first()
                .filter { it.deletedAt == null && it.status != CourseStatus.DROPPED }
            val allSessions = sessionRepository.observeAllSessions().first().filter { it.deletedAt == null }
            val allExams = assessmentRepository.observeAllAssessments().first().filter { it.deletedAt == null }

            val sharedCourses = courses.map { course ->
                SharedCourseDto(
                    n = course.name,
                    u = course.units,
                    i = course.instructor,
                    c = course.code,
                    ss = allSessions.filter { it.courseId == course.id }.map { s ->
                        SharedSessionDto(
                            d = s.dayOfWeek,
                            s = s.startTime,
                            e = s.endTime,
                            l = s.location,
                            w = s.weekType.name
                        )
                    },
                    ex = allExams.filter { it.courseId == course.id }.map { e ->
                        SharedExamDto(
                            t = e.title,
                            tp = e.type.name,
                            dt = e.date,
                            st = e.startTime,
                            l = e.location,
                            wt = e.weight
                        )
                    }
                )
            }
            val payload = SharedSchedulePayload(
                v = 1,
                sem = semester.title,
                cs = sharedCourses
            )
            if (sharedCourses.isEmpty()) {
                _uiState.update {
                    it.copy(hasActiveSemester = true, shareCode = "", qrBitmap = null, courseCount = 0)
                }
                return@launch
            }

            val (code, bitmap) = withContext(Dispatchers.Default) {
                val encoded = ScheduleShareCodec.encode(payload)
                encoded to QrCodeUtils.generateBitmap(encoded)
            }
            _uiState.update {
                it.copy(
                    hasActiveSemester = true,
                    shareCode = code,
                    qrBitmap = bitmap,
                    qrTooLarge = bitmap == null && code.isNotBlank(),
                    courseCount = sharedCourses.size,
                    sessionCount = payload.totalSessions,
                    examCount = payload.totalExams
                )
            }
        }
    }

    fun onImportTextChanged(value: String) {
        _uiState.update {
            it.copy(
                importInput = value,
                importError = false,
                importSuccess = false,
                pendingImport = null,
                sharedFreeSlots = emptyList()
            )
        }
    }

    fun inspectImportText() {
        val raw = _uiState.value.importInput
        when (val result = ScheduleShareCodec.decode(raw)) {
            is ShareDecodeResult.Valid -> {
                viewModelScope.launch {
                    val activeSemester = semesterRepository.observeActiveSemester().first()
                    val mySessions = if (activeSemester != null) {
                        val activeCourseIds = courseRepository.observeCoursesBySemester(activeSemester.id).first()
                            .filter { it.deletedAt == null && it.status != CourseStatus.DROPPED }
                            .map { it.id }
                            .toSet()
                        sessionRepository.observeAllSessions().first()
                            .filter { it.deletedAt == null && it.courseId in activeCourseIds }
                    } else {
                        emptyList()
                    }
                    val commonFree = SharedFreeTimeFinder.findCommonFreeSlots(
                        mySessions = mySessions,
                        friendPayload = result.payload
                    )
                    _uiState.update {
                        it.copy(
                            pendingImport = result.payload,
                            sharedFreeSlots = commonFree,
                            importError = false,
                            importSuccess = false
                        )
                    }
                }
            }
            ShareDecodeResult.Invalid -> _uiState.update {
                it.copy(
                    pendingImport = null,
                    sharedFreeSlots = emptyList(),
                    importError = true,
                    importSuccess = false
                )
            }
        }
    }

    fun inspectQrImage(uri: Uri) {
        viewModelScope.launch {
            val decoded = withContext(Dispatchers.IO) { QrCodeUtils.decodeFromUri(context, uri) }
            if (decoded == null) {
                _uiState.update { it.copy(importError = true, pendingImport = null, importSuccess = false) }
                return@launch
            }
            _uiState.update { it.copy(importInput = decoded) }
            inspectImportText()
        }
    }

    fun confirmImport() {
        val payload = _uiState.value.pendingImport ?: return
        viewModelScope.launch {
            val activeSemester = semesterRepository.observeActiveSemester().first() ?: return@launch
            for (courseDto in payload.cs) {
                val createdCourse = courseRepository.upsertCourse(
                    id = null,
                    semesterId = activeSemester.id,
                    code = courseDto.c,
                    name = courseDto.n,
                    units = courseDto.u,
                    type = CourseType.THEORY,
                    instructor = courseDto.i,
                    status = CourseStatus.IN_PROGRESS,
                    finalGrade = null,
                    countInGpa = true
                )
                for (sessionDto in courseDto.ss) {
                    sessionRepository.upsertSession(
                        id = null,
                        courseId = createdCourse.id,
                        dayOfWeek = sessionDto.d,
                        startTime = sessionDto.s,
                        endTime = sessionDto.e,
                        location = sessionDto.l,
                        weekType = WeekType.valueOf(sessionDto.w)
                    )
                }
                for (examDto in courseDto.ex) {
                    assessmentRepository.upsertAssessment(
                        id = null,
                        courseId = createdCourse.id,
                        type = AssessmentType.valueOf(examDto.tp),
                        title = examDto.t,
                        date = examDto.dt,
                        startTime = examDto.st,
                        location = examDto.l,
                        seatNumber = "",
                        score = null,
                        maxScore = 20.0,
                        weight = examDto.wt
                    )
                }
            }
            classScheduleAlarmScheduler.rescheduleAll()
            WidgetUpdater.requestUpdate(context)
            _uiState.update {
                it.copy(
                    pendingImport = null,
                    importInput = "",
                    importSuccess = true,
                    importError = false
                )
            }
            loadSharePayload()
        }
    }
}
