package com.thepoo7an.unimate.presentation.gpa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.planning.FinalExamSurvivalCalculator
import com.thepoo7an.unimate.domain.planning.FinalExamSurvivalResult
import com.thepoo7an.unimate.domain.planning.MajorCatalogHelper
import com.thepoo7an.unimate.domain.planning.ScoreComponentInput
import com.thepoo7an.unimate.domain.repository.AssessmentRepository
import com.thepoo7an.unimate.domain.repository.CourseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class SurvivalComponentDraft(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val weightText: String,
    val scoreText: String,
    val maxScore: Double = 20.0
)

data class FinalExamSurvivalUiState(
    val courses: List<Course> = emptyList(),
    val selectedCourseId: String? = null,
    val targetGrade: Double = 10.0,
    val maxGrade: Double = 20.0,
    val components: List<SurvivalComponentDraft> = defaultComponents(),
    val result: FinalExamSurvivalResult = FinalExamSurvivalCalculator.calculate(emptyList(), 10.0, 20.0)
) {
    companion object {
        fun defaultComponents(): List<SurvivalComponentDraft> = listOf(
            SurvivalComponentDraft(id = "midterm", label = "میان‌ترم", weightText = "30", scoreText = ""),
            SurvivalComponentDraft(id = "quiz", label = "کوییز / فعالیت", weightText = "20", scoreText = "")
        )
    }
}

private data class SurvivalLocalState(
    val selectedCourseId: String? = null,
    val targetGrade: Double = 10.0,
    val maxGrade: Double = 20.0,
    val components: List<SurvivalComponentDraft> = FinalExamSurvivalUiState.defaultComponents()
)

@HiltViewModel
class FinalExamSurvivalViewModel @Inject constructor(
    courseRepository: CourseRepository,
    private val assessmentRepository: AssessmentRepository
) : ViewModel() {

    private val localState = MutableStateFlow(SurvivalLocalState())
    private var cachedAssessments: List<Assessment> = emptyList()
    private var hasLoadedAssessments: Boolean = false
    private var pendingPrefillCourseId: String? = null

    val uiState: StateFlow<FinalExamSurvivalUiState> = combine(
        courseRepository.observeAllCourses(),
        assessmentRepository.observeAllAssessments(),
        localState
    ) { courses, assessments, local ->
        cachedAssessments = assessments
        val activeCourses = courses.filter { it.deletedAt == null && it.status == CourseStatus.IN_PROGRESS }
        val inputs = local.components.map { draft ->
            ScoreComponentInput(
                id = draft.id,
                label = draft.label,
                weightPercent = MajorCatalogHelper.parseFlexibleGrade(draft.weightText, 100.0) ?: 0.0,
                score = MajorCatalogHelper.parseFlexibleGrade(draft.scoreText, draft.maxScore),
                maxScore = draft.maxScore
            )
        }
        FinalExamSurvivalUiState(
            courses = activeCourses,
            selectedCourseId = local.selectedCourseId,
            targetGrade = local.targetGrade,
            maxGrade = local.maxGrade,
            components = local.components,
            result = FinalExamSurvivalCalculator.calculate(inputs, local.targetGrade, local.maxGrade)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FinalExamSurvivalUiState())

    init {
        viewModelScope.launch {
            assessmentRepository.observeAllAssessments().collect { assessments ->
                cachedAssessments = assessments
                if (!hasLoadedAssessments) {
                    hasLoadedAssessments = true
                    pendingPrefillCourseId?.let { courseId ->
                        pendingPrefillCourseId = null
                        selectCourse(courseId, assessments)
                    }
                }
            }
        }
    }

    fun selectCourse(courseId: String?, assessments: List<Assessment> = cachedAssessments) {
        if (courseId == null) {
            pendingPrefillCourseId = null
            localState.update {
                it.copy(selectedCourseId = null, components = FinalExamSurvivalUiState.defaultComponents())
            }
            return
        }
        if (!hasLoadedAssessments && assessments.isEmpty()) {
            pendingPrefillCourseId = courseId
        }
        val prefilled = assessments
            .filter {
                it.deletedAt == null &&
                    it.courseId == courseId &&
                    it.type != AssessmentType.FINAL &&
                    it.weight > 0.0
            }
            .map { a ->
                SurvivalComponentDraft(
                    id = a.id,
                    label = a.title,
                    weightText = trimNumber(a.weight),
                    scoreText = a.score?.let { trimNumber(it) }.orEmpty(),
                    maxScore = a.maxScore.coerceAtLeast(1.0)
                )
            }
        localState.update {
            it.copy(
                selectedCourseId = courseId,
                components = if (prefilled.isNotEmpty()) prefilled else FinalExamSurvivalUiState.defaultComponents()
            )
        }
    }

    fun setTargetGrade(target: Double, maxGrade: Double = 20.0) {
        localState.update { it.copy(targetGrade = target.coerceIn(0.0, maxGrade), maxGrade = maxGrade) }
    }

    fun updateComponent(id: String, label: String? = null, weight: String? = null, score: String? = null) {
        localState.update { state ->
            state.copy(
                components = state.components.map { c ->
                    if (c.id == id) c.copy(
                        label = label ?: c.label,
                        weightText = weight ?: c.weightText,
                        scoreText = score ?: c.scoreText
                    ) else c
                }
            )
        }
    }

    fun addComponent(defaultLabel: String) {
        localState.update { state ->
            state.copy(
                components = state.components + SurvivalComponentDraft(
                    label = defaultLabel,
                    weightText = "10",
                    scoreText = "",
                    maxScore = state.maxGrade
                )
            )
        }
    }

    fun removeComponent(id: String) {
        localState.update { state ->
            state.copy(components = state.components.filterNot { it.id == id })
        }
    }

    private fun trimNumber(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
}
