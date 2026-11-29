package com.thepoo7an.unimate.presentation.calendar

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.Assessment
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.StudyNote
import com.thepoo7an.unimate.domain.model.StudyTask
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssessmentEditorDialog(
    initialAssessment: Assessment?,
    courses: List<Course>,
    shellState: AppShellUiState.Ready,
    onDismiss: () -> Unit,
    onConfirm: (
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
    ) -> Unit
) {
    var selectedCourseId by remember(initialAssessment, courses) {
        mutableStateOf(initialAssessment?.courseId ?: courses.firstOrNull()?.id.orEmpty())
    }
    var assessmentType by remember(initialAssessment) {
        mutableStateOf(initialAssessment?.type ?: AssessmentType.FINAL)
    }
    var title by remember(initialAssessment) {
        mutableStateOf(initialAssessment?.title.orEmpty())
    }
    var dateMillis by remember(initialAssessment) {
        mutableLongStateOf(initialAssessment?.date ?: System.currentTimeMillis())
    }
    var startTimeMinutes by remember(initialAssessment) {
        mutableIntStateOf(initialAssessment?.startTime ?: 540) // 09:00
    }
    var location by remember(initialAssessment) {
        mutableStateOf(initialAssessment?.location.orEmpty())
    }
    var seatNumber by remember(initialAssessment) {
        mutableStateOf(initialAssessment?.seatNumber.orEmpty())
    }
    var scoreInput by remember(initialAssessment) {
        mutableStateOf(initialAssessment?.score?.let(::formatInputNumber).orEmpty())
    }
    var maxScoreInput by remember(initialAssessment) {
        mutableStateOf(
            formatInputNumber(initialAssessment?.maxScore ?: shellState.gradingRules.maxGrade)
        )
    }
    var weightInput by remember(initialAssessment) {
        mutableStateOf(formatInputNumber(initialAssessment?.weight ?: 50.0))
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val errTitle = stringResource(R.string.exam_error_title_required)
    val errMaxScore = stringResource(R.string.exam_error_max_score)
    val errScore = stringResource(R.string.exam_error_score)
    val errWeight = stringResource(R.string.exam_error_weight)

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { chosen ->
                            dateMillis = chosen
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = (startTimeMinutes / 60).coerceIn(0, 23),
            initialMinute = (startTimeMinutes % 60).coerceIn(0, 59),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        startTimeMinutes = timePickerState.hour * 60 + timePickerState.minute
                        showTimePicker = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            text = { TimePicker(state = timePickerState) }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (initialAssessment == null) R.string.calendar_add_exam else R.string.calendar_edit_exam
                )
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.timetable_session_course_label),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    courses.forEach { course ->
                        FilterChip(
                            selected = selectedCourseId == course.id,
                            onClick = { selectedCourseId = course.id },
                            label = { Text(PersianDigits.format(course.name, shellState.language)) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("exam_course_${course.id}")
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssessmentType.entries.forEach { itemType ->
                        val typeRes = when (itemType) {
                            AssessmentType.QUIZ -> R.string.exam_type_quiz
                            AssessmentType.MIDTERM -> R.string.exam_type_midterm
                            AssessmentType.FINAL -> R.string.exam_type_final
                            AssessmentType.PROJECT -> R.string.exam_type_project
                            AssessmentType.OTHER -> R.string.exam_type_other
                        }
                        FilterChip(
                            selected = assessmentType == itemType,
                            onClick = { assessmentType = itemType },
                            label = { Text(stringResource(typeRes)) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("exam_type_${itemType.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.exam_title_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exam_title_input")
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("exam_date_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "${stringResource(R.string.exam_date_label)}: ${
                            JalaliDateFormatter.formatDate(dateMillis, shellState.language, shellState.calendarType)
                        }"
                    )
                }

                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("exam_time_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(
                            R.string.exam_time_label,
                            JalaliDateFormatter.formatTimeOfDay(startTimeMinutes, shellState.language)
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text(stringResource(R.string.exam_location_label)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("exam_location_input")
                    )
                    OutlinedTextField(
                        value = seatNumber,
                        onValueChange = { seatNumber = it },
                        label = { Text(stringResource(R.string.exam_seat_label)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("exam_seat_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = scoreInput,
                        onValueChange = {
                            scoreInput = it
                            errorMessage = null
                        },
                        label = { Text(stringResource(R.string.exam_score_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exam_score_input")
                    )
                    OutlinedTextField(
                        value = maxScoreInput,
                        onValueChange = {
                            maxScoreInput = it
                            errorMessage = null
                        },
                        label = { Text(stringResource(R.string.exam_max_score_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("exam_max_score_input")
                    )
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = {
                            weightInput = it
                            errorMessage = null
                        },
                        label = { Text(stringResource(R.string.exam_weight_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("exam_weight_input")
                    )
                }

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("exam_dialog_error")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    val maxScore = parseDoubleOrNull(maxScoreInput)
                    val score = if (scoreInput.isBlank()) null else (parseDoubleOrNull(scoreInput) ?: Double.NaN)
                    val weight = if (weightInput.isBlank()) 0.0 else (parseDoubleOrNull(weightInput) ?: Double.NaN)

                    when {
                        trimmedTitle.isEmpty() -> errorMessage = errTitle
                        maxScore == null || maxScore <= 0.0 || maxScore.isNaN() -> errorMessage = errMaxScore
                        score != null && (score.isNaN() || score < 0.0 || score > maxScore) -> errorMessage = errScore
                        weight.isNaN() || weight < 0.0 -> errorMessage = errWeight
                        else -> onConfirm(
                            selectedCourseId,
                            assessmentType,
                            trimmedTitle,
                            dateMillis,
                            startTimeMinutes,
                            location.trim(),
                            seatNumber.trim(),
                            score,
                            maxScore,
                            weight
                        )
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("exam_save_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("exam_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyNoteEditorDialog(
    initialNote: StudyNote?,
    courses: List<Course>,
    shellState: AppShellUiState.Ready,
    onDismiss: () -> Unit,
    onConfirm: (
        courseId: String?,
        title: String,
        content: String,
        fileUri: String?
    ) -> Unit
) {
    val context = LocalContext.current

    var selectedCourseId by remember(initialNote) { mutableStateOf(initialNote?.courseId) }
    var title by remember(initialNote) { mutableStateOf(initialNote?.title.orEmpty()) }
    var content by remember(initialNote) { mutableStateOf(initialNote?.content.orEmpty()) }
    var fileUri by remember(initialNote) { mutableStateOf(initialNote?.fileUri) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val errTitleRequired = stringResource(R.string.note_error_title_required)

    // Use Storage Access Framework (SAF) OpenDocument so zero storage permissions are needed.
    val pickDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            fileUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (initialNote == null) R.string.calendar_add_note else R.string.calendar_edit_note
                )
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.note_course_optional),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCourseId == null,
                        onClick = { selectedCourseId = null },
                        label = { Text(stringResource(R.string.note_course_general)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("note_course_general")
                    )
                    courses.forEach { course ->
                        FilterChip(
                            selected = selectedCourseId == course.id,
                            onClick = { selectedCourseId = course.id },
                            label = { Text(PersianDigits.format(course.name, shellState.language)) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("note_course_${course.id}")
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.note_title_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input")
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(stringResource(R.string.note_content_label)) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_content_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { pickDocumentLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("note_attach_file_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AttachFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(R.string.note_attach_file))
                    }

                    if (!fileUri.isNullOrBlank()) {
                        TextButton(
                            onClick = { fileUri = null },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("note_clear_attachment_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(text = stringResource(R.string.note_clear_attachment))
                        }
                    }
                }

                if (!fileUri.isNullOrBlank()) {
                    Text(
                        text = stringResource(R.string.note_attached_badge),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("note_dialog_error")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    if (trimmedTitle.isEmpty()) {
                        errorMessage = errTitleRequired
                    } else {
                        onConfirm(selectedCourseId, trimmedTitle, content.trim(), fileUri)
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("note_save_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("note_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

private fun formatInputNumber(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}

private fun parseDoubleOrNull(raw: String): Double? {
    val normalized = buildString(raw.length) {
        for (ch in raw.trim()) {
            when (ch) {
                in '۰'..'۹' -> append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                '٫', ',' -> append('.')
                else -> append(ch)
            }
        }
    }
    return normalized.toDoubleOrNull()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorDialog(
    initialTask: StudyTask?,
    courses: List<Course>,
    shellState: AppShellUiState.Ready,
    onDismiss: () -> Unit,
    onConfirm: (
        courseId: String?,
        title: String,
        notes: String,
        deadline: Long?,
        reminderMinutesBefore: Int?
    ) -> Unit
) {
    val context = LocalContext.current

    var selectedCourseId by remember(initialTask) { mutableStateOf(initialTask?.courseId) }
    var title by remember(initialTask) { mutableStateOf(initialTask?.title.orEmpty()) }
    var notes by remember(initialTask) { mutableStateOf(initialTask?.notes.orEmpty()) }
    var hasDeadline by remember(initialTask) {
        mutableStateOf(initialTask == null || initialTask.deadline != null)
    }

    val initialZoned = remember(initialTask) {
        val baseMillis = initialTask?.deadline ?: (System.currentTimeMillis() + 86_400_000L)
        Instant.ofEpochMilli(baseMillis).atZone(ZoneId.systemDefault())
    }
    var datePartMillis by remember(initialTask) {
        mutableLongStateOf(
            initialZoned.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
    }
    var deadlineMinutes by remember(initialTask) {
        mutableIntStateOf(
            if (initialTask?.deadline != null) {
                initialZoned.hour * 60 + initialZoned.minute
            } else {
                23 * 60 + 59
            }
        )
    }
    var reminderMinutesBefore by remember(initialTask) {
        mutableStateOf(initialTask?.reminderMinutesBefore)
    }
    var permissionDeniedHint by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val errTitleRequired = stringResource(R.string.task_error_title_required)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionDeniedHint = !granted
    }

    val requestNotificationPermissionIfNeeded: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                permissionDeniedHint = false
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = datePartMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { chosen ->
                            datePartMillis = chosen
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = (deadlineMinutes / 60).coerceIn(0, 23),
            initialMinute = (deadlineMinutes % 60).coerceIn(0, 59),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        deadlineMinutes = timePickerState.hour * 60 + timePickerState.minute
                        showTimePicker = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            text = { TimePicker(state = timePickerState) }
        )
    }

    val combinedDeadlineMillis = remember(datePartMillis, deadlineMinutes) {
        val localDate = Instant.ofEpochMilli(datePartMillis).atZone(ZoneOffset.UTC).toLocalDate()
        localDate
            .atTime((deadlineMinutes / 60).coerceIn(0, 23), (deadlineMinutes % 60).coerceIn(0, 59))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (initialTask == null) R.string.calendar_add_task else R.string.calendar_edit_task
                )
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.task_course_optional),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCourseId == null,
                        onClick = { selectedCourseId = null },
                        label = { Text(stringResource(R.string.task_course_general)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("task_course_general")
                    )
                    courses.forEach { course ->
                        FilterChip(
                            selected = selectedCourseId == course.id,
                            onClick = { selectedCourseId = course.id },
                            label = { Text(PersianDigits.format(course.name, shellState.language)) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("task_course_${course.id}")
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.task_title_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.task_notes_label)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_notes_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.task_deadline_toggle),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = hasDeadline,
                        onCheckedChange = { enabled ->
                            hasDeadline = enabled
                            if (!enabled) reminderMinutesBefore = null
                        },
                        modifier = Modifier.testTag("task_deadline_switch")
                    )
                }

                if (hasDeadline) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("task_date_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(
                                R.string.task_deadline_date,
                                JalaliDateFormatter.formatDate(
                                    combinedDeadlineMillis,
                                    shellState.language,
                                    shellState.calendarType
                                )
                            )
                        )
                    }

                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("task_time_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(
                                R.string.task_deadline_time,
                                JalaliDateFormatter.formatTimeOfDay(deadlineMinutes, shellState.language)
                            )
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.task_reminder_label),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    val reminderOptions = listOf(
                        null to R.string.task_reminder_none,
                        0 to R.string.task_reminder_at_time,
                        15 to R.string.task_reminder_15m,
                        60 to R.string.task_reminder_1h,
                        1440 to R.string.task_reminder_1d
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        reminderOptions.forEach { (minutesOffset, labelRes) ->
                            FilterChip(
                                selected = reminderMinutesBefore == minutesOffset,
                                onClick = {
                                    reminderMinutesBefore = minutesOffset
                                    if (minutesOffset != null) {
                                        requestNotificationPermissionIfNeeded()
                                    } else {
                                        permissionDeniedHint = false
                                    }
                                },
                                label = { Text(stringResource(labelRes)) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("task_reminder_option_${minutesOffset ?: "none"}")
                            )
                        }
                    }

                    if (permissionDeniedHint) {
                        Text(
                            text = stringResource(R.string.task_permission_denied_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("task_dialog_error")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    if (trimmedTitle.isEmpty()) {
                        errorMessage = errTitleRequired
                    } else {
                        onConfirm(
                            selectedCourseId,
                            trimmedTitle,
                            notes.trim(),
                            if (hasDeadline) combinedDeadlineMillis else null,
                            if (hasDeadline) reminderMinutesBefore else null
                        )
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("task_save_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("task_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
