package com.thepoo7an.unimate.presentation.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.data.preferences.FocusSessionStore
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.planning.FocusSession
import com.thepoo7an.unimate.domain.planning.FocusSummary
import com.thepoo7an.unimate.domain.planning.FocusSummaryBuilder
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.ZoneId
import javax.inject.Inject

data class FocusUiState(
    val timer: FocusTimerState = FocusTimerState(),
    val courses: List<Course> = emptyList(),
    val sessions: List<FocusSession> = emptyList(),
    val summary: FocusSummary = FocusSummary.EMPTY
)

@HiltViewModel
class FocusTimerViewModel @Inject constructor(
    private val controller: FocusTimerController,
    sessionStore: FocusSessionStore,
    semesterRepository: SemesterRepository,
    courseRepository: CourseRepository
) : ViewModel() {

    private val zone = ZoneId.systemDefault()

    private val activeCourses = combine(
        semesterRepository.observeActiveSemester(),
        courseRepository.observeAllCourses()
    ) { semester, all ->
        if (semester == null) {
            emptyList()
        } else {
            all.filter { it.semesterId == semester.id && it.status != CourseStatus.DROPPED && it.deletedAt == null }
        }
    }

    val uiState: StateFlow<FocusUiState> = combine(
        controller.state,
        sessionStore.sessions,
        activeCourses
    ) { timer, sessions, courses ->
        FocusUiState(
            timer = timer,
            courses = courses,
            sessions = sessions,
            summary = FocusSummaryBuilder.summarize(sessions, System.currentTimeMillis(), zone)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusUiState())

    fun toggle() = controller.toggle()
    fun finish() = controller.finish()
    fun reset() = controller.reset()
    fun selectCourse(courseId: String?) = controller.setCourse(courseId)
}
