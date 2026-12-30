package com.thepoo7an.unimate.presentation.roadmap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.data.preferences.DegreeRoadmapStore
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.planning.DegreeCategory
import com.thepoo7an.unimate.domain.planning.DegreeRoadmapCalculator
import com.thepoo7an.unimate.domain.planning.DegreeRoadmapSummary
import com.thepoo7an.unimate.domain.planning.DegreeRoadmapTargets
import com.thepoo7an.unimate.domain.planning.PrerequisiteRule
import com.thepoo7an.unimate.domain.repository.CourseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class DegreeRoadmapUiState(
    val targets: DegreeRoadmapTargets = DegreeRoadmapTargets(),
    val summary: DegreeRoadmapSummary = DegreeRoadmapCalculator.compute(
        emptyList(),
        emptyMap(),
        DegreeRoadmapTargets(),
        emptyList()
    ),
    val courses: List<Course> = emptyList(),
    val assignments: Map<String, DegreeCategory> = emptyMap()
)

@HiltViewModel
class DegreeRoadmapViewModel @Inject constructor(
    courseRepository: CourseRepository,
    private val store: DegreeRoadmapStore
) : ViewModel() {

    val uiState: StateFlow<DegreeRoadmapUiState> = combine(
        courseRepository.observeAllCourses(),
        store.assignments,
        store.targets,
        store.prerequisites
    ) { courses, assignments, targets, prerequisites ->
        val visibleCourses = courses.filter { it.deletedAt == null && it.status != CourseStatus.DROPPED }
        DegreeRoadmapUiState(
            targets = targets,
            summary = DegreeRoadmapCalculator.compute(visibleCourses, assignments, targets, prerequisites),
            courses = visibleCourses,
            assignments = assignments
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DegreeRoadmapUiState())

    fun saveTargets(general: Int, basic: Int, core: Int, specialized: Int) {
        viewModelScope.launch {
            store.saveTargets(
                DegreeRoadmapTargets(
                    generalUnits = general.coerceIn(0, 120),
                    basicUnits = basic.coerceIn(0, 120),
                    coreUnits = core.coerceIn(0, 160),
                    specializedUnits = specialized.coerceIn(0, 160)
                )
            )
        }
    }

    fun applyPreset(preset: DegreeRoadmapTargets) {
        viewModelScope.launch { store.saveTargets(preset) }
    }

    fun setCourseCategory(courseId: String, category: DegreeCategory) {
        viewModelScope.launch { store.setCourseCategory(courseId, category) }
    }

    fun addPrerequisite(courseName: String, requiredCourseName: String) {
        val c = courseName.trim()
        val r = requiredCourseName.trim()
        if (c.isBlank() || r.isBlank()) return
        viewModelScope.launch {
            val current = store.prerequisites.first()
            store.savePrerequisites(
                current + PrerequisiteRule(
                    id = UUID.randomUUID().toString(),
                    courseName = c,
                    requiredCourseName = r
                )
            )
        }
    }

    fun removePrerequisite(ruleId: String) {
        viewModelScope.launch {
            val current = store.prerequisites.first()
            store.savePrerequisites(current.filterNot { it.id == ruleId })
        }
    }
}
