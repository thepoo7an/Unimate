package com.thepoo7an.unimate.presentation.timetable

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.notification.ClassScheduleSync
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.Semester
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.data.export.IcsCalendarExporter
import com.thepoo7an.unimate.domain.repository.AssessmentRepository
import com.thepoo7an.unimate.domain.repository.ClassSessionRepository
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import com.thepoo7an.unimate.domain.usecase.ConflictCheckResult
import com.thepoo7an.unimate.domain.usecase.DetectClassConflictUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Saturday-first academic days for Iranian universities.
 */
enum class AcademicDay(
    val dayIndex: Int,
    @param:StringRes val shortLabelRes: Int
) {
    SATURDAY(0, R.string.day_sat_short),
    SUNDAY(1, R.string.day_sun_short),
    MONDAY(2, R.string.day_mon_short),
    TUESDAY(3, R.string.day_tue_short),
    WEDNESDAY(4, R.string.day_wed_short),
    THURSDAY(5, R.string.day_thu_short),
    FRIDAY(6, R.string.day_fri_short);

    companion object {
        fun fromIndex(index: Int): AcademicDay {
            return entries.firstOrNull { it.dayIndex == index } ?: SATURDAY
        }
    }
}

data class TimetableSessionItem(
    val session: ClassSession,
    val course: Course
)

sealed interface TimetableUiState {
    data class Ready(
        val activeSemester: Semester? = null,
        val availableCourses: List<Course> = emptyList(),
        val allSemesterSessions: List<TimetableSessionItem> = emptyList(),
        val visibleParitySessions: List<TimetableSessionItem> = emptyList(),
        val visibleDaySessions: List<TimetableSessionItem> = emptyList(),
        val sessionCountByDay: Map<AcademicDay, Int> = emptyMap(),
        val selectedDay: AcademicDay = AcademicDay.SATURDAY,
        val selectedWeekParity: WeekType = WeekType.EVERY
    ) : TimetableUiState
}

@HiltViewModel
class TimetableViewModel @Inject constructor(
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository,
    private val classSessionRepository: ClassSessionRepository,
    private val assessmentRepository: AssessmentRepository,
    private val detectClassConflict: DetectClassConflictUseCase,
    private val classScheduleSync: ClassScheduleSync
) : ViewModel() {

    private val selectedDay = MutableStateFlow(AcademicDay.SATURDAY)
    private val selectedParity = MutableStateFlow(WeekType.EVERY)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val semesterDataFlow = semesterRepository.observeActiveSemester()
        .flatMapLatest { semester ->
            if (semester == null) {
                flowOf(Triple<Semester?, List<Course>, List<ClassSession>>(null, emptyList(), emptyList()))
            } else {
                combine(
                    courseRepository.observeCoursesBySemester(semester.id),
                    classSessionRepository.observeAllSessions()
                ) { courses, sessions ->
                    Triple(semester, courses, sessions)
                }
            }
        }

    val uiState: StateFlow<TimetableUiState.Ready> = combine(
        semesterDataFlow,
        selectedDay,
        selectedParity
    ) { (semester, courses, allSessions), day, parity ->
        val activeCourses = courses.filter { it.status != CourseStatus.DROPPED }
        val courseMap = activeCourses.associateBy { it.id }

        val semesterItems = allSessions
            .mapNotNull { session ->
                val course = courseMap[session.courseId] ?: return@mapNotNull null
                TimetableSessionItem(session = session, course = course)
            }
            .sortedWith(compareBy({ it.session.dayOfWeek }, { it.session.startTime }))

        val parityFiltered = semesterItems.filter { item ->
            when (parity) {
                WeekType.EVERY -> true
                WeekType.ODD -> item.session.weekType == WeekType.EVERY || item.session.weekType == WeekType.ODD
                WeekType.EVEN -> item.session.weekType == WeekType.EVERY || item.session.weekType == WeekType.EVEN
            }
        }

        val countByDay = AcademicDay.entries.associateWith { academicDay ->
            parityFiltered.count { it.session.dayOfWeek == academicDay.dayIndex }
        }

        val visibleForDay = parityFiltered.filter { it.session.dayOfWeek == day.dayIndex }

        TimetableUiState.Ready(
            activeSemester = semester,
            availableCourses = activeCourses,
            allSemesterSessions = semesterItems,
            visibleParitySessions = parityFiltered,
            visibleDaySessions = visibleForDay,
            sessionCountByDay = countByDay,
            selectedDay = day,
            selectedWeekParity = parity
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TimetableUiState.Ready()
    )

    fun selectDay(day: AcademicDay) {
        selectedDay.value = day
    }

    fun selectWeekParity(weekType: WeekType) {
        selectedParity.value = weekType
    }

    fun checkConflicts(
        dayOfWeek: Int,
        startTime: Int,
        endTime: Int,
        weekType: WeekType,
        editingSessionId: String?
    ): ConflictCheckResult {
        val currentSessions = uiState.value.allSemesterSessions.map { it.session }
        return detectClassConflict(
            dayOfWeek = dayOfWeek,
            startTime = startTime,
            endTime = endTime,
            weekType = weekType,
            existingSessions = currentSessions,
            editingSessionId = editingSessionId
        )
    }

    fun saveSession(
        editingSessionId: String?,
        courseId: String,
        dayOfWeek: Int,
        startTime: Int,
        endTime: Int,
        location: String,
        weekType: WeekType
    ) {
        viewModelScope.launch {
            classSessionRepository.upsertSession(
                id = editingSessionId,
                courseId = courseId,
                dayOfWeek = dayOfWeek,
                startTime = startTime,
                endTime = endTime,
                location = location,
                weekType = weekType
            )
            selectedDay.value = AcademicDay.fromIndex(dayOfWeek)
            classScheduleSync.rescheduleAll()
            classScheduleSync.refreshWidget()
        }
    }

    fun softDeleteSession(sessionId: String) {
        viewModelScope.launch {
            classSessionRepository.softDeleteSession(sessionId)
            classScheduleSync.cancelSession(sessionId)
            classScheduleSync.rescheduleAll()
            classScheduleSync.refreshWidget()
        }
    }

    suspend fun exportIcsCalendar(): String? {
        val semester = semesterRepository.observeActiveSemester().first()
        val courses = if (semester != null) {
            courseRepository.observeCoursesBySemester(semester.id).first()
                .filter { it.deletedAt == null && it.status != CourseStatus.DROPPED }
        } else {
            emptyList()
        }
        val activeCourseIds = courses.map { it.id }.toSet()
        val sessions = classSessionRepository.observeAllSessions().first()
            .filter { it.deletedAt == null && it.courseId in activeCourseIds }
        val assessments = assessmentRepository.observeAllAssessments().first()
            .filter { it.deletedAt == null && it.courseId in activeCourseIds }

        if (sessions.isEmpty() && assessments.isEmpty()) return null
        return IcsCalendarExporter.buildCalendar(
            semester = semester,
            courses = courses,
            sessions = sessions,
            assessments = assessments
        )
    }
}
