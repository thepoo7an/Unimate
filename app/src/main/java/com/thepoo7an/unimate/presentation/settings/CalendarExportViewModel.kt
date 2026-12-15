package com.thepoo7an.unimate.presentation.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.domain.calendar.IcsCalendarBuilder
import com.thepoo7an.unimate.domain.repository.AssessmentRepository
import com.thepoo7an.unimate.domain.repository.ClassSessionRepository
import com.thepoo7an.unimate.domain.repository.CourseRepository
import com.thepoo7an.unimate.domain.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class CalendarExportState { Idle, Busy, Done, Failed }

/** Writes classes, exams and tasks to a user-chosen .ics file. Read-only on the database. */
@HiltViewModel
class CalendarExportViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sessions: ClassSessionRepository,
    private val courses: CourseRepository,
    private val assessments: AssessmentRepository,
    private val tasks: TaskRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CalendarExportState.Idle)
    val state: StateFlow<CalendarExportState> = _state.asStateFlow()

    fun export(uriString: String) {
        if (_state.value == CalendarExportState.Busy) return
        viewModelScope.launch {
            _state.value = CalendarExportState.Busy
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val ics = IcsCalendarBuilder.build(
                        sessions = sessions.observeAllSessions().first(),
                        courses = courses.observeAllCourses().first(),
                        assessments = assessments.observeAllAssessments().first(),
                        tasks = tasks.observeAllTasks().first(),
                        nowMillis = System.currentTimeMillis(),
                    )
                    val stream = context.contentResolver.openOutputStream(Uri.parse(uriString))
                        ?: error("no output stream")
                    stream.use { out -> out.writer(Charsets.UTF_8).use { it.write(ics) } }
                }.isSuccess
            }
            _state.value = if (saved) CalendarExportState.Done else CalendarExportState.Failed
        }
    }
}
