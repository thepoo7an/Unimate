package com.thepoo7an.unimate.presentation.calendar

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.StudyNote
import com.thepoo7an.unimate.domain.model.StudyTask
import com.thepoo7an.unimate.presentation.components.LocalScaffoldContentPadding
import com.thepoo7an.unimate.presentation.components.UniMateEmptyStateCard
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.theme.CourseAccentColors
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.focus.FocusTimerSection
import com.thepoo7an.unimate.presentation.util.PersianDigits
import java.time.Instant
import java.time.ZoneId
import com.thepoo7an.unimate.presentation.theme.UniMateIcons

@Composable
fun CalendarTasksScreen(
    shellState: AppShellUiState.Ready,
    modifier: Modifier = Modifier,
    viewModel: CalendarTasksViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var examEditorTarget by remember { mutableStateOf<Pair<Boolean, Assessment?>>(false to null) }
    var examDeleteTarget by remember { mutableStateOf<ExamItem?>(null) }
    var taskEditorTarget by remember { mutableStateOf<Pair<Boolean, StudyTask?>>(false to null) }
    var taskDeleteTarget by remember { mutableStateOf<TaskItem?>(null) }
    var noteEditorTarget by remember { mutableStateOf<Pair<Boolean, StudyNote?>>(false to null) }
    var noteDeleteTarget by remember { mutableStateOf<StudyNoteItem?>(null) }
    var showBatteryHint by remember { mutableStateOf(true) }

    val openAttachmentError = stringResource(R.string.note_open_file_error)

    val scaffoldPadding = LocalScaffoldContentPadding.current
    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = scaffoldPadding.calculateTopPadding() + 12.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 92.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = UniMateIcons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = shellState.todayFormatted,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.testTag("calendar_today_banner")
                        )
                    }
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("calendar_section_tabs")
                ) {
                    CalendarSection.entries.forEachIndexed { index, section ->
                        SegmentedButton(
                            selected = state.selectedSection == section,
                            onClick = { viewModel.selectSection(section) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = CalendarSection.entries.size
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("calendar_tab_${section.name.lowercase()}")
                        ) {
                            Text(
                                text = stringResource(section.labelRes),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            when (state.selectedSection) {
                CalendarSection.FOCUS -> {
                    item(key = "focus_section") {
                        FocusTimerSection(
                            language = shellState.language,
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        )
                    }
                }

                CalendarSection.EXAMS -> {
                    item {
                        LazyRow(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .testTag("calendar_exam_filter_row"),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(ExamFilter.entries) { filter ->
                                FilterChip(
                                    selected = state.selectedExamFilter == filter,
                                    onClick = { viewModel.selectExamFilter(filter) },
                                    label = { Text(stringResource(filter.labelRes)) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("calendar_exam_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (state.exams.isEmpty()) {
                        item {
                            UniMateEmptyStateCard(
                                icon = UniMateIcons.AutoMirrored.Outlined.EventNote,
                                title = stringResource(R.string.calendar_empty_exams_title),
                                description = stringResource(R.string.calendar_empty_exams_desc),
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .padding(horizontal = 16.dp)
                                    .testTag("calendar_empty_exams_card")
                            )
                        }
                    } else {
                        item(key = "exam_countdown") {
                            ExamCountdownCard(
                                exams = state.exams,
                                language = shellState.language,
                                calendarType = shellState.calendarType,
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            )
                        }
                        val grouped = state.exams.groupBy { item ->
                            JalaliDateFormatter.formatMonthYear(
                                epochMillisUtc = item.assessment.date,
                                language = shellState.language,
                                calendarType = shellState.calendarType
                            )
                        }
                        grouped.forEach { (monthHeader, monthItems) ->
                            item(key = "month_$monthHeader") {
                                Text(
                                    text = monthHeader,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .widthIn(max = 720.dp)
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 2.dp)
                                )
                            }
                            items(monthItems, key = { it.assessment.id }) { examItem ->
                                ExamCard(
                                    item = examItem,
                                    shellState = shellState,
                                    onEdit = { examEditorTarget = true to examItem.assessment },
                                    onDelete = { examDeleteTarget = examItem },
                                    modifier = Modifier
                                        .widthIn(max = 720.dp)
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }

                CalendarSection.TASKS -> {
                    if (showBatteryHint) {
                        item {
                            OemBatteryOptimizationHintCard(
                                onOpenBatterySettings = {
                                    val opened = runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                        )
                                    }.isSuccess
                                    if (!opened) {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = Uri.fromParts("package", context.packageName, null)
                                                }
                                            )
                                        }
                                    }
                                },
                                onDismiss = { showBatteryHint = false },
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            )
                        }
                    }

                    item {
                        LazyRow(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .testTag("calendar_task_filter_row"),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(TaskFilter.entries) { filter ->
                                FilterChip(
                                    selected = state.selectedTaskFilter == filter,
                                    onClick = { viewModel.selectTaskFilter(filter) },
                                    label = { Text(stringResource(filter.labelRes)) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("calendar_task_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (state.tasks.isEmpty()) {
                        item {
                            UniMateEmptyStateCard(
                                icon = UniMateIcons.AutoMirrored.Outlined.Assignment,
                                title = stringResource(R.string.calendar_empty_tasks_title),
                                description = stringResource(R.string.calendar_empty_tasks_desc),
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .padding(horizontal = 16.dp)
                                    .testTag("calendar_empty_tasks_card")
                            )
                        }
                    } else {
                        items(state.tasks, key = { it.task.id }) { taskItem ->
                            TaskCard(
                                item = taskItem,
                                shellState = shellState,
                                onToggleDone = { checked ->
                                    viewModel.toggleTaskDone(taskItem.task.id, checked)
                                },
                                onEdit = { taskEditorTarget = true to taskItem.task },
                                onDelete = { taskDeleteTarget = taskItem },
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            )
                        }
                    }
                }

                CalendarSection.NOTES -> {
                    if (state.totalNoteCount > 0) {
                        item(key = "notes_search_bar") {
                            OutlinedTextField(
                                value = state.noteSearchQuery,
                                onValueChange = viewModel::updateNoteSearchQuery,
                                placeholder = { Text(stringResource(R.string.notes_search_placeholder)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = {
                                    if (state.noteSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.updateNoteSearchQuery("") }) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = stringResource(R.string.action_cancel)
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .testTag("calendar_notes_search_input")
                            )
                        }
                    }

                    if (state.notes.isEmpty()) {
                        item {
                            val isSearchEmpty = state.noteSearchQuery.isNotBlank() && state.totalNoteCount > 0
                            UniMateEmptyStateCard(
                                icon = if (isSearchEmpty) Icons.Outlined.Search else UniMateIcons.Outlined.Description,
                                title = stringResource(
                                    if (isSearchEmpty) R.string.notes_search_empty else R.string.calendar_empty_notes_title
                                ),
                                description = if (isSearchEmpty) "" else stringResource(R.string.calendar_empty_notes_desc),
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .padding(horizontal = 16.dp)
                                    .testTag("calendar_empty_notes_card")
                            )
                        }
                    } else {
                        items(state.notes, key = { it.note.id }) { noteItem ->
                            StudyNoteCard(
                                item = noteItem,
                                shellState = shellState,
                                onEdit = { noteEditorTarget = true to noteItem.note },
                                onDelete = { noteDeleteTarget = noteItem },
                                onOpenAttachment = { uriString ->
                                    val opened = runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            data = Uri.parse(uriString)
                                            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        }
                                        context.startActivity(intent)
                                    }.isSuccess
                                    if (!opened) {
                                        Toast.makeText(context, openAttachmentError, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }

        if (state.selectedSection == CalendarSection.EXAMS && state.availableCourses.isNotEmpty()) {
            ExtendedFloatingActionButton(
                onClick = { examEditorTarget = true to null },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.cd_add_exam)
                    )
                },
                text = { Text(stringResource(R.string.calendar_add_exam)) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 16.dp,
                        bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
                    )
                    .minimumInteractiveComponentSize()
                    .testTag("calendar_add_exam_fab")
            )
        } else if (state.selectedSection == CalendarSection.TASKS) {
            ExtendedFloatingActionButton(
                onClick = { taskEditorTarget = true to null },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.cd_add_task)
                    )
                },
                text = { Text(stringResource(R.string.calendar_add_task)) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 16.dp,
                        bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
                    )
                    .minimumInteractiveComponentSize()
                    .testTag("calendar_add_task_fab")
            )
        } else if (state.selectedSection == CalendarSection.NOTES) {
            ExtendedFloatingActionButton(
                onClick = { noteEditorTarget = true to null },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.cd_add_note)
                    )
                },
                text = { Text(stringResource(R.string.calendar_add_note)) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 16.dp,
                        bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
                    )
                    .minimumInteractiveComponentSize()
                    .testTag("calendar_add_note_fab")
            )
        }
    }

    if (examEditorTarget.first && state.availableCourses.isNotEmpty()) {
        val editing = examEditorTarget.second
        AssessmentEditorDialog(
            initialAssessment = editing,
            courses = state.availableCourses,
            shellState = shellState,
            onDismiss = { examEditorTarget = false to null },
            onConfirm = { courseId, type, title, date, startTime, location, seatNumber, score, maxScore, weight ->
                viewModel.saveAssessment(
                    editingId = editing?.id,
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
                examEditorTarget = false to null
            }
        )
    }

    examDeleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { examDeleteTarget = null },
            title = { Text(stringResource(R.string.exam_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.exam_delete_confirm,
                        PersianDigits.format(target.assessment.title, shellState.language)
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.softDeleteAssessment(target.assessment.id)
                        examDeleteTarget = null
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("exam_confirm_delete_button")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { examDeleteTarget = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (noteEditorTarget.first) {
        val editing = noteEditorTarget.second
        StudyNoteEditorDialog(
            initialNote = editing,
            courses = state.availableCourses,
            shellState = shellState,
            onDismiss = { noteEditorTarget = false to null },
            onConfirm = { courseId, title, content, fileUri ->
                viewModel.saveStudyNote(
                    editingId = editing?.id,
                    courseId = courseId,
                    title = title,
                    content = content,
                    fileUri = fileUri
                )
                noteEditorTarget = false to null
            }
        )
    }

    noteDeleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { noteDeleteTarget = null },
            title = { Text(stringResource(R.string.note_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.note_delete_confirm,
                        PersianDigits.format(target.note.title, shellState.language)
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.softDeleteStudyNote(target.note.id)
                        noteDeleteTarget = null
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("note_confirm_delete_button")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { noteDeleteTarget = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (taskEditorTarget.first) {
        val editing = taskEditorTarget.second
        TaskEditorDialog(
            initialTask = editing,
            courses = state.availableCourses,
            shellState = shellState,
            onDismiss = { taskEditorTarget = false to null },
            onConfirm = { courseId, title, notes, deadline, reminderMinutesBefore ->
                viewModel.saveTask(
                    editingId = editing?.id,
                    courseId = courseId,
                    title = title,
                    notes = notes,
                    deadline = deadline,
                    isDone = editing?.isDone ?: false,
                    reminderMinutesBefore = reminderMinutesBefore
                )
                taskEditorTarget = false to null
            }
        )
    }

    taskDeleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { taskDeleteTarget = null },
            title = { Text(stringResource(R.string.task_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.task_delete_confirm,
                        PersianDigits.format(target.task.title, shellState.language)
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.softDeleteTask(target.task.id)
                        taskDeleteTarget = null
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("task_confirm_delete_button")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { taskDeleteTarget = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamCard(
    item: ExamItem,
    shellState: AppShellUiState.Ready,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val assessment = item.assessment
    val typeRes = when (assessment.type) {
        AssessmentType.QUIZ -> R.string.exam_type_quiz
        AssessmentType.MIDTERM -> R.string.exam_type_midterm
        AssessmentType.FINAL -> R.string.exam_type_final
        AssessmentType.PROJECT -> R.string.exam_type_project
        AssessmentType.OTHER -> R.string.exam_type_other
    }
    val dateFormatted = JalaliDateFormatter.formatDate(
        epochMillisUtc = assessment.date,
        language = shellState.language,
        calendarType = shellState.calendarType
    )
    val timeFormatted = JalaliDateFormatter.formatTimeOfDay(assessment.startTime, shellState.language)

    val examAccent = CourseAccentColors.accentFor(item.course.id, MaterialTheme.colorScheme)

    OutlinedCard(
        onClick = onEdit,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier.testTag("exam_card_${assessment.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(examAccent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = stringResource(typeRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = PersianDigits.format(assessment.title, shellState.language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = PersianDigits.format(item.course.name, shellState.language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = UniMateIcons.Outlined.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$dateFormatted • $timeFormatted",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("exam_edit_${assessment.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.cd_edit_item)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("exam_delete_${assessment.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.cd_delete_item),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (assessment.location.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = PersianDigits.format(assessment.location, shellState.language),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                if (assessment.seatNumber.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = UniMateIcons.Outlined.EventSeat,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = stringResource(
                                    R.string.exam_seat_badge,
                                    PersianDigits.format(assessment.seatNumber, shellState.language)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                assessment.score?.let { sc ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = stringResource(
                                R.string.exam_score_badge,
                                PersianDigits.formatNumber(sc, shellState.language),
                                PersianDigits.formatNumber(assessment.maxScore, shellState.language)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                if (assessment.weight > 0.0) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = stringResource(
                                R.string.exam_weight_badge,
                                PersianDigits.formatNumber(assessment.weight, shellState.language)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun StudyNoteCard(
    item: StudyNoteItem,
    shellState: AppShellUiState.Ready,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenAttachment: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val note = item.note
    OutlinedCard(
        onClick = onEdit,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier.testTag("note_card_${note.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item.course?.let { course ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = PersianDigits.format(course.name, shellState.language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = PersianDigits.format(note.title, shellState.language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("note_edit_${note.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.cd_edit_item)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("note_delete_${note.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.cd_delete_item),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (note.content.isNotBlank()) {
                Text(
                    text = PersianDigits.format(note.content, shellState.language),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            note.fileUri?.let { uriString ->
                OutlinedButton(
                    onClick = { onOpenAttachment(uriString) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("note_open_file_${note.id}")
                ) {
                    Icon(
                        imageVector = UniMateIcons.Outlined.AttachFile,
                        contentDescription = stringResource(R.string.cd_open_attachment),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(text = stringResource(R.string.note_open_file))
                }
            }
        }
    }
}

@Composable
private fun OemBatteryOptimizationHintCard(
    onOpenBatterySettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = modifier.testTag("task_oem_battery_hint_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = UniMateIcons.Outlined.BatteryAlert,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.task_oem_battery_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = stringResource(R.string.task_oem_battery_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("task_oem_battery_dismiss_button")
                ) {
                    Text(text = stringResource(R.string.task_oem_battery_dismiss))
                }
                OutlinedButton(
                    onClick = onOpenBatterySettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("task_oem_battery_settings_button")
                ) {
                    Text(text = stringResource(R.string.task_oem_battery_button))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskCard(
    item: TaskItem,
    shellState: AppShellUiState.Ready,
    onToggleDone: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val task = item.task
    val taskAccent = if (task.isDone) {
        MaterialTheme.colorScheme.tertiary
    } else {
        item.course?.let { CourseAccentColors.accentFor(it.id, MaterialTheme.colorScheme) }
            ?: CourseAccentColors.warningAccent(MaterialTheme.colorScheme)
    }

    OutlinedCard(
        onClick = onEdit,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (task.isDone) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier.testTag("task_card_${task.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(taskAccent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(
                    checked = task.isDone,
                    onCheckedChange = onToggleDone,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("task_checkbox_${task.id}")
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    item.course?.let { course ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = PersianDigits.format(course.name, shellState.language),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = PersianDigits.format(task.title, shellState.language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
                        color = if (task.isDone) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("task_edit_${task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.cd_edit_item)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("task_delete_${task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.cd_delete_item),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (task.notes.isNotBlank()) {
                Text(
                    text = PersianDigits.format(task.notes, shellState.language),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val deadline = task.deadline
                if (deadline != null) {
                    val zoned = Instant.ofEpochMilli(deadline).atZone(ZoneId.systemDefault())
                    val dateStr = JalaliDateFormatter.formatDate(
                        deadline,
                        shellState.language,
                        shellState.calendarType
                    )
                    val timeStr = JalaliDateFormatter.formatTimeOfDay(
                        zoned.hour * 60 + zoned.minute,
                        shellState.language
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = UniMateIcons.Outlined.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$dateStr • $timeStr",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = stringResource(R.string.task_no_deadline),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                task.reminderMinutesBefore?.let { offset ->
                    val offsetLabelRes = when (offset) {
                        0 -> R.string.task_reminder_at_time
                        15 -> R.string.task_reminder_15m
                        60 -> R.string.task_reminder_1h
                        else -> R.string.task_reminder_1d
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = UniMateIcons.Outlined.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = stringResource(R.string.task_reminder_badge, stringResource(offsetLabelRes)),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
        }
    }
}
