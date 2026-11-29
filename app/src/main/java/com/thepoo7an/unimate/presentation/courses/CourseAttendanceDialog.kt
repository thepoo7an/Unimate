package com.thepoo7an.unimate.presentation.courses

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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.thepoo7an.unimate.domain.model.AttendanceRecord
import com.thepoo7an.unimate.domain.model.AttendanceStatus
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.usecase.AttendanceAlertLevel
import com.thepoo7an.unimate.domain.usecase.CourseAttendanceSummary
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CourseAttendanceDialog(
    course: Course,
    summary: CourseAttendanceSummary,
    records: List<AttendanceRecord>,
    shellState: AppShellUiState.Ready,
    onDismiss: () -> Unit,
    onLogAttendance: (date: Long, status: AttendanceStatus) -> Unit,
    onDeleteRecord: (recordId: String) -> Unit
) {
    var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { chosen ->
                            selectedDateMillis = chosen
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    R.string.attendance_dialog_title,
                    PersianDigits.format(course.name, shellState.language)
                )
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (summary.alertLevel != AttendanceAlertLevel.SAFE) {
                    val isExceeded = summary.alertLevel == AttendanceAlertLevel.EXCEEDED
                    val bannerText = when {
                        isExceeded -> stringResource(
                            R.string.attendance_exceeded_banner,
                            PersianDigits.formatNumber(summary.absentCount, shellState.language),
                            PersianDigits.formatNumber(summary.maxAbsences, shellState.language)
                        )
                        summary.remainingAbsences == 0 -> stringResource(
                            R.string.attendance_limit_reached_banner
                        )
                        else -> stringResource(
                            R.string.attendance_warning_banner,
                            PersianDigits.formatNumber(summary.remainingAbsences, shellState.language)
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isExceeded) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isExceeded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("attendance_alert_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = if (isExceeded) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                }
                            )
                            Text(
                                text = bannerText,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = if (isExceeded) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                }
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AttendanceCountChip(
                        label = "${stringResource(R.string.attendance_present)}: ${
                            PersianDigits.formatNumber(summary.presentCount, shellState.language)
                        }",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    AttendanceCountChip(
                        label = "${stringResource(R.string.attendance_absent)}: ${
                            PersianDigits.formatNumber(summary.absentCount, shellState.language)
                        }/${PersianDigits.formatNumber(summary.maxAbsences, shellState.language)}",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                    AttendanceCountChip(
                        label = "${stringResource(R.string.attendance_excused)}: ${
                            PersianDigits.formatNumber(summary.excusedCount, shellState.language)
                        }",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }

                Text(
                    text = stringResource(
                        R.string.attendance_remaining_info,
                        PersianDigits.formatNumber(summary.remainingAbsences, shellState.language),
                        PersianDigits.formatNumber(summary.totalSessionsPerCourse, shellState.language)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = stringResource(R.string.attendance_log_action_title),
                    style = MaterialTheme.typography.labelLarge
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("attendance_date_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(
                            R.string.attendance_log_date_label,
                            JalaliDateFormatter.formatDate(
                                selectedDateMillis,
                                shellState.language,
                                shellState.calendarType
                            )
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = { onLogAttendance(selectedDateMillis, AttendanceStatus.PRESENT) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("attendance_log_present")
                    ) {
                        Text(text = stringResource(R.string.attendance_present), maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { onLogAttendance(selectedDateMillis, AttendanceStatus.ABSENT) },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("attendance_log_absent")
                    ) {
                        Text(text = stringResource(R.string.attendance_absent), maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = { onLogAttendance(selectedDateMillis, AttendanceStatus.EXCUSED) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("attendance_log_excused")
                    ) {
                        Text(text = stringResource(R.string.attendance_excused), maxLines = 1)
                    }
                }

                Text(
                    text = stringResource(R.string.attendance_history_title),
                    style = MaterialTheme.typography.labelLarge
                )

                if (records.isEmpty()) {
                    Text(
                        text = stringResource(R.string.attendance_history_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        records.forEach { record ->
                            val statusIcon = when (record.status) {
                                AttendanceStatus.PRESENT -> Icons.Outlined.CheckCircle
                                AttendanceStatus.ABSENT -> Icons.Outlined.EventBusy
                                AttendanceStatus.EXCUSED -> Icons.Outlined.Info
                            }
                            val statusLabelRes = when (record.status) {
                                AttendanceStatus.PRESENT -> R.string.attendance_present
                                AttendanceStatus.ABSENT -> R.string.attendance_absent
                                AttendanceStatus.EXCUSED -> R.string.attendance_excused
                            }
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("attendance_record_${record.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = statusIcon,
                                            contentDescription = null,
                                            tint = if (record.status == AttendanceStatus.ABSENT) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = stringResource(statusLabelRes),
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            Text(
                                                text = JalaliDateFormatter.formatDate(
                                                    record.date,
                                                    shellState.language,
                                                    shellState.calendarType
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onDeleteRecord(record.id) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("attendance_delete_${record.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = stringResource(R.string.cd_delete_item),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("attendance_close_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun AttendanceCountChip(
    label: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
