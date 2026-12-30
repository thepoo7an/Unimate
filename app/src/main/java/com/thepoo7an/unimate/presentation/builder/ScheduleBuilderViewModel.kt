package com.thepoo7an.unimate.presentation.builder

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.data.notification.ClassScheduleAlarmScheduler
import com.thepoo7an.unimate.data.preferences.ScheduleBuilderStore
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.planning.DraftCourse
import com.thepoo7an.unimate.domain.planning.DraftSection
import com.thepoo7an.unimate.domain.planning.DraftSlot
import com.thepoo7an.unimate.domain.planning.ScheduleBuilder
import com.thepoo7an.unimate.domain.planning.ScheduleCombination
import com.thepoo7an.unimate.domain.planning.SchedulePreference
import com.thepoo7an.unimate.domain.repository.ClassSessionRepository
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import com.thepoo7an.unimate.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class ScheduleBuilderUiState(
    val draftCourses: List<DraftCourse> = emptyList(),
    val preference: SchedulePreference = SchedulePreference.BALANCED,
    val combinations: List<ScheduleCombination> = emptyList(),
    val hasActiveSemester: Boolean = false,
    val appliedFeedback: Boolean = false
)

@HiltViewModel
class ScheduleBuilderViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val store: ScheduleBuilderStore,
    private val semesterRepository: SemesterRepository,
    private val courseRepository: CourseRepository,
    private val classSessionRepository: ClassSessionRepository,
    private val classScheduleAlarmScheduler: ClassScheduleAlarmScheduler
) : ViewModel() {

    private val preference = MutableStateFlow(SchedulePreference.BALANCED)
    private val appliedFeedback = MutableStateFlow(false)

    val uiState: StateFlow<ScheduleBuilderUiState> = combine(
        store.draftCourses,
        preference,
        semesterRepository.observeActiveSemester(),
        appliedFeedback
    ) { drafts, pref, activeSemester, applied ->
        ScheduleBuilderUiState(
            draftCourses = drafts,
            preference = pref,
            combinations = ScheduleBuilder.generate(drafts, pref),
            hasActiveSemester = activeSemester != null,
            appliedFeedback = applied
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScheduleBuilderUiState())

    fun selectPreference(pref: SchedulePreference) {
        preference.value = pref
        appliedFeedback.value = false
    }

    fun addDraftCourse(name: String, units: Int) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        viewModelScope.launch {
            val current = store.draftCourses.first()
            store.save(
                current + DraftCourse(
                    id = UUID.randomUUID().toString(),
                    name = cleanName,
                    units = units.coerceIn(1, 6),
                    options = emptyList()
                )
            )
            appliedFeedback.value = false
        }
    }

    fun deleteDraftCourse(courseId: String) {
        viewModelScope.launch {
            val current = store.draftCourses.first()
            store.save(current.filterNot { it.id == courseId })
        }
    }

    fun addSection(
        courseId: String,
        label: String,
        instructor: String,
        dayOfWeek: Int,
        startTime: Int,
        endTime: Int,
        location: String,
        weekType: WeekType
    ) {
        if (startTime >= endTime) return
        viewModelScope.launch {
            val current = store.draftCourses.first()
            val updated = current.map { course ->
                if (course.id != courseId) {
                    course
                } else {
                    val sectionLabel = label.trim().ifBlank { "G${course.options.size + 1}" }
                    val newSection = DraftSection(
                        id = UUID.randomUUID().toString(),
                        label = sectionLabel,
                        instructor = instructor.trim(),
                        slots = listOf(
                            DraftSlot(
                                dayOfWeek = dayOfWeek.coerceIn(0, 6),
                                startTime = startTime.coerceIn(0, 1439),
                                endTime = endTime.coerceIn(1, 1440),
                                location = location.trim(),
                                weekType = weekType
                            )
                        )
                    )
                    course.copy(options = course.options + newSection)
                }
            }
            store.save(updated)
            appliedFeedback.value = false
        }
    }

    fun deleteSection(courseId: String, sectionId: String) {
        viewModelScope.launch {
            val current = store.draftCourses.first()
            store.save(
                current.map { course ->
                    if (course.id == courseId) {
                        course.copy(options = course.options.filterNot { it.id == sectionId })
                    } else {
                        course
                    }
                }
            )
        }
    }

    fun applyCombination(combination: ScheduleCombination) {
        viewModelScope.launch {
            val activeSemester = semesterRepository.observeActiveSemester().first() ?: return@launch
            for (choice in combination.selections) {
                val createdCourse = courseRepository.upsertCourse(
                    id = null,
                    semesterId = activeSemester.id,
                    code = "",
                    name = choice.course.name,
                    units = choice.course.units,
                    type = CourseType.THEORY,
                    instructor = choice.section.instructor,
                    status = CourseStatus.IN_PROGRESS,
                    finalGrade = null,
                    countInGpa = true
                )
                for (slot in choice.section.slots) {
                    classSessionRepository.upsertSession(
                        id = null,
                        courseId = createdCourse.id,
                        dayOfWeek = slot.dayOfWeek,
                        startTime = slot.startTime,
                        endTime = slot.endTime,
                        location = slot.location,
                        weekType = slot.weekType
                    )
                }
            }
            classScheduleAlarmScheduler.rescheduleAll()
            WidgetUpdater.requestUpdate(context)
            appliedFeedback.value = true
        }
    }

    fun clearFeedback() {
        appliedFeedback.value = false
    }
}
