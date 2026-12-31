package com.thepoo7an.unimate.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.data.catalog.MajorCatalogRepository
import com.thepoo7an.unimate.data.preferences.DegreeLevel
import com.thepoo7an.unimate.data.preferences.DegreeRoadmapStore
import com.thepoo7an.unimate.data.preferences.StudentProfile
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.planning.MajorCatalogHelper
import com.thepoo7an.unimate.domain.planning.ResolvedMajorChart
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StudentProfileUiState(
    val profile: StudentProfile = StudentProfile(),
    val majors: List<ResolvedMajorChart> = emptyList(),
    val isSaving: Boolean = false
) {
    val selectedMajor: ResolvedMajorChart?
        get() = majors.firstOrNull { it.id == profile.selectedMajorId }

    fun displayMajorName(language: AppLanguage): String? {
        val chart = selectedMajor
        return when {
            chart != null -> if (language == AppLanguage.ENGLISH) chart.nameEn else chart.nameFa
            profile.customMajorName.isNotBlank() -> profile.customMajorName
            else -> null
        }
    }
}

@HiltViewModel
class StudentProfileViewModel @Inject constructor(
    private val degreeRoadmapStore: DegreeRoadmapStore,
    private val majorCatalogRepository: MajorCatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudentProfileUiState())
    val uiState: StateFlow<StudentProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loadedMajors = majorCatalogRepository.getMajors()
            _uiState.update { it.copy(majors = loadedMajors) }
        }
        viewModelScope.launch {
            degreeRoadmapStore.studentProfile.collect { profile ->
                _uiState.update { it.copy(profile = profile) }
            }
        }
    }

    fun saveProfile(
        fullName: String,
        universityName: String,
        studentId: String,
        entryYear: String,
        degreeLevel: DegreeLevel,
        selectedMajorId: String?,
        customMajorName: String,
        currentTerm: Int?,
        language: AppLanguage,
        onSaved: () -> Unit = {}
    ) {
        if (_uiState.value.isSaving) return
        val previousMajorId = _uiState.value.profile.selectedMajorId
        val nextMajor = _uiState.value.majors.firstOrNull { it.id == selectedMajorId }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            degreeRoadmapStore.saveStudentProfile(
                StudentProfile(
                    fullName = fullName,
                    universityName = universityName,
                    studentId = studentId,
                    entryYear = entryYear,
                    degreeLevel = degreeLevel,
                    selectedMajorId = selectedMajorId,
                    customMajorName = customMajorName,
                    currentTerm = currentTerm
                )
            )
            if (nextMajor != null && nextMajor.id != previousMajorId) {
                degreeRoadmapStore.saveTargets(nextMajor.targets)
                val existingRules = degreeRoadmapStore.prerequisites.first()
                degreeRoadmapStore.savePrerequisites(
                    MajorCatalogHelper.mergePrerequisites(existingRules, nextMajor.buildPrerequisiteRules(language))
                )
            }
            if (selectedMajorId != null || customMajorName.isNotBlank() || fullName.isNotBlank()) {
                degreeRoadmapStore.setOnboardingDismissed(true)
            }
            _uiState.update { it.copy(isSaving = false) }
            onSaved()
        }
    }
}
