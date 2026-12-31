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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.Semester
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits
import java.util.concurrent.TimeUnit
import com.thepoo7an.unimate.presentation.theme.UniMateIcons

private enum class SemesterDateTarget {
    START,
    END
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageSemestersSheet(
    semesters: List<Semester>,
    selectedSemesterId: String?,
    shellState: AppShellUiState.Ready,
    onDismiss: () -> Unit,
    onSelectSemester: (String) -> Unit,
    onSetActiveSemester: (String) -> Unit,
    onAddSemester: () -> Unit,
    onEditSemester: (Semester) -> Unit,
    onDeleteSemester: (Semester) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.semester_sheet_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Button(
                    onClick = onAddSemester,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("semester_new_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(text = stringResource(R.string.semester_new_button))
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(semesters, key = { it.id }) { semester ->
                    val isViewing = semester.id == selectedSemesterId
                    val dateRange = stringResource(
                        R.string.courses_semester_dates,
                        JalaliDateFormatter.formatDate(
                            epochMillisUtc = semester.startDate,
                            language = shellState.language,
                            calendarType = shellState.calendarType
                        ),
                        JalaliDateFormatter.formatDate(
                            epochMillisUtc = semester.endDate,
                            language = shellState.language,
                            calendarType = shellState.calendarType
                        )
                    )

                    OutlinedCard(
                        onClick = {
                            onSelectSemester(semester.id)
                            onDismiss()
                        },
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = if (isViewing) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (semester.isActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("semester_item_${semester.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = PersianDigits.format(semester.title, shellState.language),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = dateRange,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (semester.isActive) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.courses_active_badge),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!semester.isActive) {
                                    TextButton(
                                        onClick = { onSetActiveSemester(semester.id) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("semester_activate_${semester.id}")
                                    ) {
                                        Text(text = stringResource(R.string.semester_make_active))
                                    }
                                }
                                IconButton(
                                    onClick = { onEditSemester(semester) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("semester_edit_${semester.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = stringResource(R.string.cd_edit_item)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteSemester(semester) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("semester_delete_${semester.id}")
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
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SemesterEditorDialog(
    initialSemester: Semester?,
    shellState: AppShellUiState.Ready,
    onDismiss: () -> Unit,
    onConfirm: (title: String, startDate: Long, endDate: Long, makeActive: Boolean) -> Unit
) {
    val defaultStart = initialSemester?.startDate ?: System.currentTimeMillis()
    val defaultEnd = initialSemester?.endDate ?: (defaultStart + TimeUnit.DAYS.toMillis(120))

    var title by remember(initialSemester) { mutableStateOf(initialSemester?.title.orEmpty()) }
    var startDate by remember(initialSemester) { mutableLongStateOf(defaultStart) }
    var endDate by remember(initialSemester) { mutableLongStateOf(defaultEnd) }
    var makeActive by remember(initialSemester) { mutableStateOf(initialSemester?.isActive ?: true) }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    var datePickerTarget by remember { mutableStateOf<SemesterDateTarget?>(null) }

    datePickerTarget?.let { target ->
        val pickerInitialMillis = if (target == SemesterDateTarget.START) startDate else endDate
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = pickerInitialMillis)
        DatePickerDialog(
            onDismissRequest = { datePickerTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { chosen ->
                            if (target == SemesterDateTarget.START) {
                                startDate = chosen
                            } else {
                                endDate = chosen
                            }
                            errorRes = null
                        }
                        datePickerTarget = null
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { datePickerTarget = null }) {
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
                    if (initialSemester == null) R.string.semester_create_title else R.string.semester_edit_title
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorRes = null
                    },
                    label = { Text(stringResource(R.string.semester_title_label)) },
                    singleLine = true,
                    isError = errorRes == R.string.semester_error_title_required,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("semester_title_input")
                )

                OutlinedButton(
                    onClick = { datePickerTarget = SemesterDateTarget.START },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("semester_start_date_button")
                ) {
                    Icon(
                        imageVector = UniMateIcons.Outlined.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "${stringResource(R.string.semester_start_date_label)}: ${
                            JalaliDateFormatter.formatDate(startDate, shellState.language, shellState.calendarType)
                        }"
                    )
                }

                OutlinedButton(
                    onClick = { datePickerTarget = SemesterDateTarget.END },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("semester_end_date_button")
                ) {
                    Icon(
                        imageVector = UniMateIcons.Outlined.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "${stringResource(R.string.semester_end_date_label)}: ${
                            JalaliDateFormatter.formatDate(endDate, shellState.language, shellState.calendarType)
                        }"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.semester_set_active_label),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = makeActive,
                        onCheckedChange = { makeActive = it },
                        modifier = Modifier.testTag("semester_active_switch")
                    )
                }

                errorRes?.let { resId ->
                    Text(
                        text = stringResource(resId),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("semester_dialog_error")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = title.trim()
                    when {
                        trimmed.isEmpty() -> errorRes = R.string.semester_error_title_required
                        endDate < startDate -> errorRes = R.string.semester_error_date_order
                        else -> onConfirm(trimmed, startDate, endDate, makeActive)
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("semester_save_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("semester_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseEditorDialog(
    initialCourse: Course?,
    maxGrade: Double,
    shellState: AppShellUiState.Ready,
    onDismiss: () -> Unit,
    onConfirm: (
        code: String,
        name: String,
        units: Int,
        type: CourseType,
        instructor: String,
        status: CourseStatus,
        finalGrade: Double?,
        countInGpa: Boolean
    ) -> Unit
) {
    var code by remember(initialCourse) { mutableStateOf(initialCourse?.code.orEmpty()) }
    var name by remember(initialCourse) { mutableStateOf(initialCourse?.name.orEmpty()) }
    var unitsInput by remember(initialCourse) { mutableStateOf((initialCourse?.units ?: 3).toString()) }
    var courseType by remember(initialCourse) { mutableStateOf(initialCourse?.type ?: CourseType.THEORY) }
    var instructor by remember(initialCourse) { mutableStateOf(initialCourse?.instructor.orEmpty()) }
    var status by remember(initialCourse) { mutableStateOf(initialCourse?.status ?: CourseStatus.IN_PROGRESS) }
    var gradeInput by remember(initialCourse) {
        mutableStateOf(
            initialCourse?.finalGrade?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            }.orEmpty()
        )
    }
    var countInGpa by remember(initialCourse) { mutableStateOf(initialCourse?.countInGpa ?: true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val nameRequiredMsg = stringResource(R.string.course_error_name_required)
    val unitsInvalidMsg = stringResource(R.string.course_error_units_invalid)
    val gradeInvalidMsg = stringResource(
        R.string.course_error_grade_invalid,
        PersianDigits.formatNumber(maxGrade, shellState.language)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (initialCourse == null) R.string.courses_add_course else R.string.courses_edit_course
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
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.course_name_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("course_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text(stringResource(R.string.course_code_label)) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("course_code_input")
                    )
                    OutlinedTextField(
                        value = unitsInput,
                        onValueChange = {
                            unitsInput = it
                            errorMessage = null
                        },
                        label = { Text(stringResource(R.string.course_units_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(0.7f)
                            .testTag("course_units_input")
                    )
                }

                OutlinedTextField(
                    value = instructor,
                    onValueChange = { instructor = it },
                    label = { Text(stringResource(R.string.course_instructor_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("course_instructor_input")
                )

                Text(
                    text = stringResource(R.string.course_type_label),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = courseType == CourseType.THEORY,
                        onClick = { courseType = CourseType.THEORY },
                        label = { Text(stringResource(R.string.course_type_theory)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("course_type_theory")
                    )
                    FilterChip(
                        selected = courseType == CourseType.PRACTICAL,
                        onClick = { courseType = CourseType.PRACTICAL },
                        label = { Text(stringResource(R.string.course_type_practical)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("course_type_practical")
                    )
                }

                Text(
                    text = stringResource(R.string.course_status_label),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CourseStatus.entries.forEach { itemStatus ->
                        val labelRes = when (itemStatus) {
                            CourseStatus.IN_PROGRESS -> R.string.course_status_in_progress
                            CourseStatus.PASSED -> R.string.course_status_passed
                            CourseStatus.FAILED -> R.string.course_status_failed
                            CourseStatus.DROPPED -> R.string.course_status_dropped
                        }
                        FilterChip(
                            selected = status == itemStatus,
                            onClick = {
                                status = itemStatus
                                errorMessage = null
                            },
                            label = { Text(stringResource(labelRes)) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("course_status_${itemStatus.name.lowercase()}")
                        )
                    }
                }

                if (status == CourseStatus.PASSED || status == CourseStatus.FAILED) {
                    OutlinedTextField(
                        value = gradeInput,
                        onValueChange = {
                            gradeInput = it
                            errorMessage = null
                        },
                        label = {
                            Text(
                                stringResource(
                                    R.string.course_grade_label,
                                    PersianDigits.formatNumber(maxGrade, shellState.language)
                                )
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("course_grade_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.course_count_in_gpa_label),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = countInGpa,
                        onCheckedChange = { countInGpa = it },
                        modifier = Modifier.testTag("course_count_in_gpa_switch")
                    )
                }

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("course_dialog_error")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val parsedUnits = normalizeAsciiDigits(unitsInput.trim()).toIntOrNull()
                    val parsedGrade = if (status == CourseStatus.PASSED || status == CourseStatus.FAILED) {
                        val trimmedGrade = gradeInput.trim()
                        if (trimmedGrade.isEmpty()) {
                            null
                        } else {
                            normalizeAsciiDigits(trimmedGrade).replace('٫', '.').replace(',', '.').toDoubleOrNull()
                                ?: Double.NaN
                        }
                    } else {
                        null
                    }

                    when {
                        trimmedName.isEmpty() -> errorMessage = nameRequiredMsg
                        parsedUnits == null || parsedUnits <= 0 -> errorMessage = unitsInvalidMsg
                        parsedGrade != null && (parsedGrade.isNaN() || parsedGrade < 0.0 || parsedGrade > maxGrade) -> {
                            errorMessage = gradeInvalidMsg
                        }
                        else -> onConfirm(
                            code.trim(),
                            trimmedName,
                            parsedUnits,
                            courseType,
                            instructor.trim(),
                            status,
                            parsedGrade,
                            countInGpa
                        )
                    }
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("course_save_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("course_cancel_button")
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

private fun normalizeAsciiDigits(input: String): String {
    return buildString(input.length) {
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> append(ch)
            }
        }
    }
}
