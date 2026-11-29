package com.thepoo7an.unimate.presentation.timetable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.domain.usecase.ConflictCheckResult
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits

private enum class SessionTimeTarget {
    START,
    END
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ClassSessionEditorDialog(
    initialSession: ClassSession?,
    defaultDay: AcademicDay,
    courses: List<Course>,
    allSemesterSessions: List<TimetableSessionItem>,
    shellState: AppShellUiState.Ready,
    onCheckConflicts: (
        dayOfWeek: Int,
        startTime: Int,
        endTime: Int,
        weekType: WeekType,
        editingSessionId: String?
    ) -> ConflictCheckResult,
    onDismiss: () -> Unit,
    onConfirm: (
        courseId: String,
        dayOfWeek: Int,
        startTime: Int,
        endTime: Int,
        location: String,
        weekType: WeekType
    ) -> Unit
) {
    var selectedCourseId by remember(initialSession, courses) {
        mutableStateOf(initialSession?.courseId ?: courses.firstOrNull()?.id.orEmpty())
    }
    var selectedDay by remember(initialSession, defaultDay) {
        mutableStateOf(initialSession?.let { AcademicDay.fromIndex(it.dayOfWeek) } ?: defaultDay)
    }
    var startTimeMinutes by remember(initialSession) {
        mutableIntStateOf(initialSession?.startTime ?: 480) // 08:00
    }
    var endTimeMinutes by remember(initialSession) {
        mutableIntStateOf(initialSession?.endTime ?: 570) // 09:30
    }
    var location by remember(initialSession) {
        mutableStateOf(initialSession?.location.orEmpty())
    }
    var weekType by remember(initialSession) {
        mutableStateOf(initialSession?.weekType ?: WeekType.EVERY)
    }
    var overrideConflict by remember(initialSession) { mutableStateOf(false) }
    var timePickerTarget by remember { mutableStateOf<SessionTimeTarget?>(null) }

    val conflictResult = remember(
        selectedDay,
        startTimeMinutes,
        endTimeMinutes,
        weekType,
        allSemesterSessions,
        initialSession
    ) {
        onCheckConflicts(
            selectedDay.dayIndex,
            startTimeMinutes,
            endTimeMinutes,
            weekType,
            initialSession?.id
        )
    }

    val courseNameById = remember(courses) { courses.associate { it.id to it.name } }

    timePickerTarget?.let { target ->
        val initialMinutes = if (target == SessionTimeTarget.START) startTimeMinutes else endTimeMinutes
        val pickerState = rememberTimePickerState(
            initialHour = (initialMinutes / 60).coerceIn(0, 23),
            initialMinute = (initialMinutes % 60).coerceIn(0, 59),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { timePickerTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val totalMinutes = pickerState.hour * 60 + pickerState.minute
                        if (target == SessionTimeTarget.START) {
                            startTimeMinutes = totalMinutes
                        } else {
                            endTimeMinutes = totalMinutes
                        }
                        overrideConflict = false
                        timePickerTarget = null
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { timePickerTarget = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            text = {
                TimePicker(state = pickerState)
            }
        )
    }

    val hasInvalidRange = conflictResult is ConflictCheckResult.InvalidTimeRange
    val activeConflicts = (conflictResult as? ConflictCheckResult.Conflict)?.conflictingSessions.orEmpty()
    val canSave = selectedCourseId.isNotBlank() &&
        !hasInvalidRange &&
        (activeConflicts.isEmpty() || overrideConflict)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (initialSession == null) R.string.timetable_add_session else R.string.timetable_edit_session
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
                            label = {
                                Text(
                                    text = PersianDigits.format(course.name, shellState.language)
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("session_course_${course.id}")
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.timetable_session_day_label),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AcademicDay.entries.forEach { day ->
                        FilterChip(
                            selected = selectedDay == day,
                            onClick = {
                                selectedDay = day
                                overrideConflict = false
                            },
                            label = { Text(stringResource(day.shortLabelRes)) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("session_day_${day.name.lowercase()}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { timePickerTarget = SessionTimeTarget.START },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("session_start_time_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(
                                R.string.timetable_session_start_label,
                                JalaliDateFormatter.formatTimeOfDay(startTimeMinutes, shellState.language)
                            ),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    OutlinedButton(
                        onClick = { timePickerTarget = SessionTimeTarget.END },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("session_end_time_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = stringResource(
                                R.string.timetable_session_end_label,
                                JalaliDateFormatter.formatTimeOfDay(endTimeMinutes, shellState.language)
                            ),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.timetable_session_parity_label),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val parityEntries = listOf(
                        WeekType.EVERY to R.string.parity_every,
                        WeekType.ODD to R.string.parity_odd,
                        WeekType.EVEN to R.string.parity_even
                    )
                    parityEntries.forEach { (itemParity, labelRes) ->
                        FilterChip(
                            selected = weekType == itemParity,
                            onClick = {
                                weekType = itemParity
                                overrideConflict = false
                            },
                            label = { Text(stringResource(labelRes)) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("session_parity_${itemParity.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(stringResource(R.string.timetable_session_location_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session_location_input")
                )

                if (hasInvalidRange) {
                    Text(
                        text = stringResource(R.string.timetable_error_time_order),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("session_invalid_time_error")
                    )
                }

                if (activeConflicts.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("session_conflict_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = stringResource(R.string.timetable_conflict_warning_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }

                            activeConflicts.forEach { conflict ->
                                val conflictCourseName = courseNameById[conflict.courseId].orEmpty()
                                val parityText = when (conflict.weekType) {
                                    WeekType.EVERY -> stringResource(R.string.parity_every)
                                    WeekType.ODD -> stringResource(R.string.parity_odd)
                                    WeekType.EVEN -> stringResource(R.string.parity_even)
                                }
                                Text(
                                    text = stringResource(
                                        R.string.timetable_conflict_item,
                                        PersianDigits.format(conflictCourseName, shellState.language),
                                        JalaliDateFormatter.formatTimeOfDay(conflict.startTime, shellState.language),
                                        JalaliDateFormatter.formatTimeOfDay(conflict.endTime, shellState.language),
                                        parityText
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = overrideConflict,
                                    onCheckedChange = { overrideConflict = it },
                                    modifier = Modifier.testTag("session_conflict_override_checkbox")
                                )
                                Text(
                                    text = stringResource(R.string.timetable_conflict_override_label),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = {
                    onConfirm(
                        selectedCourseId,
                        selectedDay.dayIndex,
                        startTimeMinutes,
                        endTimeMinutes,
                        location.trim(),
                        weekType
                    )
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("session_save_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("session_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
