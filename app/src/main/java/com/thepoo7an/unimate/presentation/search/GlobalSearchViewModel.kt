package com.thepoo7an.unimate.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.domain.repository.AssessmentRepository
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.StudyNoteRepository
import com.thepoo7an.unimate.domain.repository.TaskRepository
import com.thepoo7an.unimate.domain.search.GlobalSearch
import com.thepoo7an.unimate.domain.search.SearchResults
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class GlobalSearchUiState(
    val query: String = "",
    val results: SearchResults = SearchResults.EMPTY
)

@HiltViewModel
class GlobalSearchViewModel @Inject constructor(
    courseRepository: CourseRepository,
    taskRepository: TaskRepository,
    assessmentRepository: AssessmentRepository,
    studyNoteRepository: StudyNoteRepository
) : ViewModel() {

    private val query = MutableStateFlow("")

    val uiState: StateFlow<GlobalSearchUiState> = combine(
        query,
        courseRepository.observeAllCourses(),
        taskRepository.observeAllTasks(),
        assessmentRepository.observeAllAssessments(),
        studyNoteRepository.observeAllNotes()
    ) { q, courses, tasks, assessments, notes ->
        GlobalSearchUiState(
            query = q,
            results = GlobalSearch.search(courses, tasks, assessments, notes, q)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GlobalSearchUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }
}
