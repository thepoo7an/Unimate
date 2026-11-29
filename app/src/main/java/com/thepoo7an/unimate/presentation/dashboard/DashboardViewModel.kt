package com.thepoo7an.unimate.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.StudyTask
import com.thepoo7an.unimate.domain.repository.AssessmentRepository
import com.thepoo7an.unimate.domain.repository.ClassSessionRepository
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import com.thepoo7an.unimate.domain.repository.TaskRepository
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class DashboardExamPreview(
    val assessment: Assessment,
    val course: Course
)

data class DashboardTaskPreview(
    val task: StudyTask,
    val course: Course?
)

data class DashboardSessionPreview(
    val session: ClassSession,
    val course: Course
)

sealed interface DashboardUiState {
    data class Ready(
        val activeSemesterTitle: String? = null,
        val activeCourseCount: Int = 0,
        val activeTotalUnits: Int = 0,
        val upcomingExams: List<DashboardExamPreview> = emptyList(),
        val upcomingTasks: List<DashboardTaskPreview> = emptyList(),
        val todayClasses: List<DashboardSessionPreview> = emptyList()
    ) : DashboardUiState
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    semesterRepository: SemesterRepository,
    courseRepository: CourseRepository,
    classSessionRepository: ClassSessionRepository,
    assessmentRepository: AssessmentRepository,
    taskRepository: TaskRepository
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState.Ready> = combine(
        semesterRepository.observeActiveSemester(),
        courseRepository.observeAllCourses(),
        classSessionRepository.observeAllSessions(),
        assessmentRepository.observeAllAssessments(),
        taskRepository.observeAllTasks()
    ) { activeSemester, allCourses, sessions, assessments, tasks ->
        val allCourseMap = allCourses.associateBy { it.id }

        val activeSemesterCourses = if (activeSemester != null) {
            allCourses.filter { it.semesterId == activeSemester.id }
        } else {
            emptyList()
        }
        val activeNonDropped = activeSemesterCourses.filter { it.status != CourseStatus.DROPPED }
        val activeCourseMap = activeNonDropped.associateBy { it.id }

        val now = System.currentTimeMillis()
        val todayStart = JalaliDateFormatter.startOfDayMillis(now)
        val todayDayIndex = JalaliDateFormatter.saturdayFirstDayIndex(now)

        val upcomingExams = assessments
            .filter { it.date >= todayStart }
            .mapNotNull { exam ->
                val course = activeCourseMap[exam.courseId] ?: return@mapNotNull null
                DashboardExamPreview(assessment = exam, course = course)
            }
            .take(3)

        val upcomingTasks = tasks
            .filter { !it.isDone }
            .sortedWith(compareBy<StudyTask>({ it.deadline == null }, { it.deadline ?: Long.MAX_VALUE }))
            .map { task ->
                DashboardTaskPreview(task = task, course = task.courseId?.let { allCourseMap[it] })
            }
            .take(3)

        val todayClasses = sessions
            .filter { it.dayOfWeek == todayDayIndex }
            .mapNotNull { session ->
                val course = activeCourseMap[session.courseId] ?: return@mapNotNull null
                DashboardSessionPreview(session = session, course = course)
            }
            .sortedBy { it.session.startTime }

        DashboardUiState.Ready(
            activeSemesterTitle = activeSemester?.title,
            activeCourseCount = activeSemesterCourses.size,
            activeTotalUnits = activeNonDropped.sumOf { it.units },
            upcomingExams = upcomingExams,
            upcomingTasks = upcomingTasks,
            todayClasses = todayClasses
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState.Ready()
    )
}
