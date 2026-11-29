package com.thepoo7an.unimate.presentation.calendar

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.StudyNote
import com.thepoo7an.unimate.domain.model.StudyTask
import com.thepoo7an.unimate.domain.notification.TaskReminderScheduler
import com.thepoo7an.unimate.domain.repository.AssessmentRepository
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.SemesterRepository
import com.thepoo7an.unimate.domain.repository.StudyNoteRepository
import com.thepoo7an.unimate.domain.repository.TaskRepository
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class CalendarSection(@param:StringRes val labelRes: Int) {
    EXAMS(R.string.calendar_tab_exams),
    TASKS(R.string.calendar_tab_tasks),
    NOTES(R.string.calendar_tab_notes)
}

enum class ExamFilter(@param:StringRes val labelRes: Int) {
    ALL(R.string.calendar_exam_filter_all),
    UPCOMING(R.string.calendar_exam_filter_upcoming),
    GRADED(R.string.calendar_exam_filter_graded)
}

enum class TaskFilter(@param:StringRes val labelRes: Int) {
    ALL(R.string.task_filter_all),
    PENDING(R.string.task_filter_pending),
    DONE(R.string.task_filter_done)
}

data class ExamItem(
    val assessment: Assessment,
    val course: Course
)

data class TaskItem(
    val task: StudyTask,
    val course: Course?
)

data class StudyNoteItem(
    val note: StudyNote,
    val course: Course?
)

sealed interface CalendarTasksUiState {
    data class Ready(
        val selectedSection: CalendarSection = CalendarSection.EXAMS,
        val selectedExamFilter: ExamFilter = ExamFilter.ALL,
        val selectedTaskFilter: TaskFilter = TaskFilter.ALL,
        val availableCourses: List<Course> = emptyList(),
        val exams: List<ExamItem> = emptyList(),
        val tasks: List<TaskItem> = emptyList(),
        val notes: List<StudyNoteItem> = emptyList()
    ) : CalendarTasksUiState
}

@HiltViewModel
class CalendarTasksViewModel @Inject constructor(
    semesterRepository: SemesterRepository,
    courseRepository: CourseRepository,
    private val assessmentRepository: AssessmentRepository,
    private val studyNoteRepository: StudyNoteRepository,
    private val taskRepository: TaskRepository,
    private val reminderScheduler: TaskReminderScheduler
) : ViewModel() {

    private val selectedSection = MutableStateFlow(CalendarSection.EXAMS)
    private val selectedExamFilter = MutableStateFlow(ExamFilter.ALL)
    private val selectedTaskFilter = MutableStateFlow(TaskFilter.ALL)

    private data class CalendarDataSnapshot(
        val availableCourses: List<Course>,
        val exams: List<ExamItem>,
        val tasks: List<TaskItem>,
        val notes: List<StudyNoteItem>
    )

    private val baseDataFlow = combine(
        semesterRepository.observeActiveSemester(),
        courseRepository.observeAllCourses(),
        assessmentRepository.observeAllAssessments(),
        taskRepository.observeAllTasks(),
        studyNoteRepository.observeAllNotes()
    ) { activeSemester, allCourses, assessments, tasks, notes ->
        val activeCourses = if (activeSemester != null) {
            allCourses.filter { it.semesterId == activeSemester.id && it.status != CourseStatus.DROPPED }
        } else {
            allCourses.filter { it.status != CourseStatus.DROPPED }
        }
        val allCourseMap = allCourses.associateBy { it.id }

        val examItems = assessments.mapNotNull { assessment ->
            val course = allCourseMap[assessment.courseId] ?: return@mapNotNull null
            if (activeSemester != null && course.semesterId != activeSemester.id) {
                return@mapNotNull null
            }
            ExamItem(assessment = assessment, course = course)
        }

        val taskItems = tasks.map { task ->
            TaskItem(task = task, course = task.courseId?.let { allCourseMap[it] })
        }

        val noteItems = notes.map { note ->
            StudyNoteItem(note = note, course = note.courseId?.let { allCourseMap[it] })
        }

        CalendarDataSnapshot(
            availableCourses = activeCourses,
            exams = examItems,
            tasks = taskItems,
            notes = noteItems
        )
    }

    val uiState: StateFlow<CalendarTasksUiState.Ready> = combine(
        baseDataFlow,
        selectedSection,
        selectedExamFilter,
        selectedTaskFilter
    ) { snapshot, section, examFilter, taskFilter ->
        val todayStart = JalaliDateFormatter.startOfDayMillis(System.currentTimeMillis())
        val filteredExams = when (examFilter) {
            ExamFilter.ALL -> snapshot.exams
            ExamFilter.UPCOMING -> snapshot.exams.filter { it.assessment.date >= todayStart }
            ExamFilter.GRADED -> snapshot.exams.filter { it.assessment.score != null }
        }
        val filteredTasks = when (taskFilter) {
            TaskFilter.ALL -> snapshot.tasks
            TaskFilter.PENDING -> snapshot.tasks.filter { !it.task.isDone }
            TaskFilter.DONE -> snapshot.tasks.filter { it.task.isDone }
        }

        CalendarTasksUiState.Ready(
            selectedSection = section,
            selectedExamFilter = examFilter,
            selectedTaskFilter = taskFilter,
            availableCourses = snapshot.availableCourses,
            exams = filteredExams,
            tasks = filteredTasks,
            notes = snapshot.notes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarTasksUiState.Ready()
    )

    fun selectSection(section: CalendarSection) {
        selectedSection.value = section
    }

    fun selectExamFilter(filter: ExamFilter) {
        selectedExamFilter.value = filter
    }

    fun selectTaskFilter(filter: TaskFilter) {
        selectedTaskFilter.value = filter
    }

    fun saveAssessment(
        editingId: String?,
        courseId: String,
        type: AssessmentType,
        title: String,
        date: Long,
        startTime: Int,
        location: String,
        seatNumber: String,
        score: Double?,
        maxScore: Double,
        weight: Double
    ) {
        viewModelScope.launch {
            assessmentRepository.upsertAssessment(
                id = editingId,
                courseId = courseId,
                type = type,
                title = title,
                date = date,
                startTime = startTime,
                location = location,
                seatNumber = seatNumber,
                score = score,
                maxScore = maxScore,
                weight = weight
            )
        }
    }

    fun softDeleteAssessment(assessmentId: String) {
        viewModelScope.launch {
            assessmentRepository.softDeleteAssessment(assessmentId)
        }
    }

    fun saveTask(
        editingId: String?,
        courseId: String?,
        title: String,
        notes: String,
        deadline: Long?,
        isDone: Boolean,
        reminderMinutesBefore: Int?
    ) {
        viewModelScope.launch {
            val saved = taskRepository.upsertTask(
                id = editingId,
                courseId = courseId,
                title = title,
                notes = notes,
                deadline = deadline,
                isDone = isDone,
                reminderMinutesBefore = reminderMinutesBefore
            )
            reminderScheduler.schedule(saved)
        }
    }

    fun toggleTaskDone(taskId: String, isDone: Boolean) {
        viewModelScope.launch {
            val updated = taskRepository.setTaskDone(taskId, isDone)
            if (updated != null) {
                if (updated.isDone) {
                    reminderScheduler.cancel(updated.id)
                } else {
                    reminderScheduler.schedule(updated)
                }
            }
        }
    }

    fun softDeleteTask(taskId: String) {
        viewModelScope.launch {
            reminderScheduler.cancel(taskId)
            taskRepository.softDeleteTask(taskId)
        }
    }

    fun saveStudyNote(
        editingId: String?,
        courseId: String?,
        title: String,
        content: String,
        fileUri: String?
    ) {
        viewModelScope.launch {
            studyNoteRepository.upsertNote(
                id = editingId,
                courseId = courseId,
                title = title,
                content = content,
                fileUri = fileUri
            )
        }
    }

    fun softDeleteStudyNote(noteId: String) {
        viewModelScope.launch {
            studyNoteRepository.softDeleteNote(noteId)
        }
    }
}
