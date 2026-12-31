package com.thepoo7an.unimate.presentation.exams

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.data.preferences.ExamSurvivalStore
import com.thepoo7an.unimate.domain.planning.ExamSurvivalCalculator
import com.thepoo7an.unimate.domain.planning.ExamSurvivalPlan
import com.thepoo7an.unimate.domain.repository.AssessmentRepository
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.presentation.focus.FocusTimerController
import com.thepoo7an.unimate.presentation.focus.FocusTimerState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ExamSurvivalUiState(
    val plans: List<ExamSurvivalPlan> = emptyList(),
    val urgentCount: Int = 0,
    val hasBackToBackWarning: Boolean = false,
    val focusTimer: FocusTimerState = FocusTimerState()
)

@HiltViewModel
class ExamSurvivalViewModel @Inject constructor(
    assessmentRepository: AssessmentRepository,
    courseRepository: CourseRepository,
    private val examSurvivalStore: ExamSurvivalStore,
    private val focusTimerController: FocusTimerController
) : ViewModel() {

    private val nowMillis = MutableStateFlow(System.currentTimeMillis())

    val uiState: StateFlow<ExamSurvivalUiState> = combine(
        assessmentRepository.observeAllAssessments(),
        courseRepository.observeAllCourses(),
        examSurvivalStore.topicsByExamId,
        nowMillis,
        focusTimerController.state
    ) { assessments, courses, topicsMap, now, timer ->
        val plans = ExamSurvivalCalculator.buildPlans(
            assessments = assessments,
            courses = courses,
            topicsByExamId = topicsMap,
            nowMillis = now
        )
        ExamSurvivalUiState(
            plans = plans,
            urgentCount = plans.count { it.isUrgent },
            hasBackToBackWarning = plans.any { it.isBackToBack },
            focusTimer = timer
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExamSurvivalUiState())

    fun refreshNow() {
        nowMillis.value = System.currentTimeMillis()
    }

    fun startPomodoroForCourse(courseId: String) {
        focusTimerController.startFocusForCourse(courseId)
    }

    fun addTopic(examId: String, title: String) {
        viewModelScope.launch {
            examSurvivalStore.addTopic(examId, title)
        }
    }

    fun toggleTopic(examId: String, topicId: String) {
        viewModelScope.launch {
            examSurvivalStore.toggleTopic(examId, topicId)
        }
    }

    fun removeTopic(examId: String, topicId: String) {
        viewModelScope.launch {
            examSurvivalStore.removeTopic(examId, topicId)
        }
    }
}
