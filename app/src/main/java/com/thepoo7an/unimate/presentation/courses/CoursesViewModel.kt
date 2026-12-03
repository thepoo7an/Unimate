package com.thepoo7an.unimate.presentation.courses

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.AttendanceRecord
import com.thepoo7an.unimate.domain.model.AttendanceStatus
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.model.Semester
import com.thepoo7an.unimate.domain.repository.AttendanceRepository
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import com.thepoo7an.unimate.domain.repository.SettingsRepository
import com.thepoo7an.unimate.domain.usecase.CourseAttendanceSummary
import com.thepoo7an.unimate.domain.usecase.EvaluateAttendanceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class CourseFilter(@param:StringRes val labelRes: Int) {
    ALL(R.string.courses_filter_all),
    IN_PROGRESS(R.string.courses_filter_in_progress),
    PASSED(R.string.courses_filter_passed),
    OTHER(R.string.courses_filter_other)
}

data class OverallAttendanceSummary(
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val excusedCount: Int = 0,
    val recordedSessions: Int = 0,
    val presentPercentage: Int = 0
)

sealed interface CoursesUiState {
    data class Ready(
        val semesters: List<Semester> = emptyList(),
        val selectedSemester: Semester? = null,
        val courses: List<Course> = emptyList(),
        val filteredCourses: List<Course> = emptyList(),
        val selectedFilter: CourseFilter = CourseFilter.ALL,
        val totalCourseCount: Int = 0,
        val totalUnits: Int = 0,
        val attendanceByCourse: Map<String, CourseAttendanceSummary> = emptyMap(),
        val overallAttendance: OverallAttendanceSummary = OverallAttendanceSummary(),
        val recordsByCourse: Map<String, List<AttendanceRecord>> = emptyMap(),
        val gradingRules: GradingRules = GradingRules()
    ) : CoursesUiState
}

@HiltViewModel
class CoursesViewModel @Inject constructor(
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository,
    private val attendanceRepository: AttendanceRepository,
    settingsRepository: SettingsRepository,
    private val evaluateAttendance: EvaluateAttendanceUseCase
) : ViewModel() {

    private val selectedSemesterId = MutableStateFlow<String?>(null)
    private val selectedFilter = MutableStateFlow(CourseFilter.ALL)

    private val semestersFlow = semesterRepository.observeSemesters()

    private val resolvedSemesterFlow = combine(
        semestersFlow,
        selectedSemesterId
    ) { semesters, requestedId ->
        val selected = semesters.firstOrNull { it.id == requestedId }
            ?: semesters.firstOrNull { it.isActive }
            ?: semesters.firstOrNull()
        semesters to selected
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val coursesForSelectedFlow = resolvedSemesterFlow.flatMapLatest { (semesters, selected) ->
        if (selected == null) {
            flowOf(Triple(semesters, null, emptyList()))
        } else {
            courseRepository.observeCoursesBySemester(selected.id).combine(flowOf(selected)) { courses, sem ->
                Triple(semesters, sem, courses)
            }
        }
    }

    val uiState: StateFlow<CoursesUiState.Ready> = combine(
        coursesForSelectedFlow,
        selectedFilter,
        attendanceRepository.observeAllRecords(),
        settingsRepository.preferences
    ) { (semesters, selectedSemester, courses), filter, allRecords, prefs ->
        val filtered = when (filter) {
            CourseFilter.ALL -> courses
            CourseFilter.IN_PROGRESS -> courses.filter { it.status == CourseStatus.IN_PROGRESS }
            CourseFilter.PASSED -> courses.filter { it.status == CourseStatus.PASSED }
            CourseFilter.OTHER -> courses.filter {
                it.status == CourseStatus.FAILED || it.status == CourseStatus.DROPPED
            }
        }
        val activeUnits = courses
            .filter { it.status != CourseStatus.DROPPED }
            .sumOf { it.units }

        val groupedRecords = allRecords.groupBy { it.courseId }
        val summaries = courses.associate { course ->
            val records = groupedRecords[course.id].orEmpty()
            course.id to evaluateAttendance(records, prefs.gradingRules)
        }

        val activeNonDroppedIds = courses.filter { it.status != CourseStatus.DROPPED }.map { it.id }.toSet()
        var totalPresent = 0
        var totalAbsent = 0
        var totalExcused = 0
        activeNonDroppedIds.forEach { id ->
            val s = summaries[id]
            if (s != null) {
                totalPresent += s.presentCount
                totalAbsent += s.absentCount
                totalExcused += s.excusedCount
            }
        }
        val totalRecorded = totalPresent + totalAbsent + totalExcused
        val presentPct = if (totalRecorded > 0) {
            (((totalPresent + totalExcused) * 100f) / totalRecorded.toFloat()).toInt().coerceIn(0, 100)
        } else {
            100
        }

        CoursesUiState.Ready(
            semesters = semesters,
            selectedSemester = selectedSemester,
            courses = courses,
            filteredCourses = filtered,
            selectedFilter = filter,
            totalCourseCount = courses.size,
            totalUnits = activeUnits,
            attendanceByCourse = summaries,
            overallAttendance = OverallAttendanceSummary(
                presentCount = totalPresent,
                absentCount = totalAbsent,
                excusedCount = totalExcused,
                recordedSessions = totalRecorded,
                presentPercentage = presentPct
            ),
            recordsByCourse = groupedRecords,
            gradingRules = prefs.gradingRules
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CoursesUiState.Ready()
    )

    fun selectFilter(filter: CourseFilter) {
        selectedFilter.value = filter
    }

    fun selectSemester(semesterId: String) {
        selectedSemesterId.value = semesterId
    }

    fun setActiveSemester(semesterId: String) {
        viewModelScope.launch {
            semesterRepository.setActiveSemester(semesterId)
            selectedSemesterId.value = semesterId
        }
    }

    fun saveSemester(
        editingSemesterId: String?,
        title: String,
        startDate: Long,
        endDate: Long,
        makeActive: Boolean
    ) {
        viewModelScope.launch {
            if (editingSemesterId == null) {
                val created = semesterRepository.createSemester(
                    title = title,
                    startDate = startDate,
                    endDate = endDate,
                    makeActive = makeActive
                )
                selectedSemesterId.value = created.id
            } else {
                semesterRepository.updateSemester(
                    id = editingSemesterId,
                    title = title,
                    startDate = startDate,
                    endDate = endDate,
                    isActive = makeActive
                )
                selectedSemesterId.value = editingSemesterId
            }
        }
    }

    fun softDeleteSemester(semesterId: String) {
        viewModelScope.launch {
            semesterRepository.softDeleteSemester(semesterId)
            if (selectedSemesterId.value == semesterId) {
                selectedSemesterId.value = null
            }
        }
    }

    fun saveCourse(
        editingCourseId: String?,
        semesterId: String,
        code: String,
        name: String,
        units: Int,
        type: CourseType,
        instructor: String,
        status: CourseStatus,
        finalGrade: Double?,
        countInGpa: Boolean
    ) {
        viewModelScope.launch {
            courseRepository.upsertCourse(
                id = editingCourseId,
                semesterId = semesterId,
                code = code,
                name = name,
                units = units,
                type = type,
                instructor = instructor,
                status = status,
                finalGrade = finalGrade,
                countInGpa = countInGpa
            )
        }
    }

    fun softDeleteCourse(courseId: String) {
        viewModelScope.launch {
            courseRepository.softDeleteCourse(courseId)
        }
    }

    fun logAttendance(courseId: String, date: Long, status: AttendanceStatus) {
        viewModelScope.launch {
            attendanceRepository.recordAttendance(
                courseId = courseId,
                date = date,
                status = status
            )
        }
    }

    fun softDeleteAttendanceRecord(recordId: String) {
        viewModelScope.launch {
            attendanceRepository.softDeleteRecord(recordId)
        }
    }
}
