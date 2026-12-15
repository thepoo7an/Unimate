package com.thepoo7an.unimate.presentation.gpa

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.repository.AssessmentRepository
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.SettingsRepository
import com.thepoo7an.unimate.domain.usecase.GradeNeedResult
import com.thepoo7an.unimate.domain.usecase.GradeNeedUseCase
import com.thepoo7an.unimate.presentation.util.PersianDigits
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Drives the "grade needed on remaining exams" card. Kept separate from GpaViewModel. */
@HiltViewModel
class GradeNeedViewModel @Inject constructor(
    courseRepository: CourseRepository,
    assessmentRepository: AssessmentRepository,
    settingsRepository: SettingsRepository,
    private val gradeNeed: GradeNeedUseCase,
) : ViewModel() {

    data class UiState(
        val courses: List<Course> = emptyList(),
        val selectedCourseId: String? = null,
        val targetInput: String = "",
        val result: GradeNeedResult? = null,
        val maxGrade: Double = 20.0,
    )

    private val selectedCourseId = MutableStateFlow<String?>(null)
    private val targetInput = MutableStateFlow("")

    val uiState: StateFlow<UiState> = combine(
        courseRepository.observeAllCourses(),
        assessmentRepository.observeAllAssessments(),
        settingsRepository.preferences,
        selectedCourseId,
        targetInput,
    ) { courses, assessments, prefs, selected, raw ->
        val active = courses.filter { it.deletedAt == null }
        val courseId = selected?.takeIf { id -> active.any { it.id == id } } ?: active.firstOrNull()?.id
        val maxGrade = prefs.gradingRules.maxGrade
        val trimmed = raw.trim()
        val target = PersianDigits.normalizeToAscii(trimmed).toDoubleOrNull()
        val result = when {
            courseId == null || trimmed.isEmpty() -> null
            target == null -> GradeNeedResult.InvalidInput
            else -> gradeNeed(assessments.filter { it.courseId == courseId }, target, maxGrade)
        }
        UiState(
            courses = active,
            selectedCourseId = courseId,
            targetInput = raw,
            result = result,
            maxGrade = maxGrade,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    fun selectCourse(courseId: String) {
        selectedCourseId.value = courseId
    }

    fun updateTarget(raw: String) {
        targetInput.value = raw
    }
}
