package com.thepoo7an.unimate.presentation.courses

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.model.Semester
import com.thepoo7an.unimate.domain.usecase.AttendanceAlertLevel
import com.thepoo7an.unimate.domain.usecase.CourseAttendanceSummary
import com.thepoo7an.unimate.presentation.catalog.MajorCatalogDialog
import com.thepoo7an.unimate.presentation.components.CircularProgressRing
import com.thepoo7an.unimate.presentation.components.LocalScaffoldContentPadding
import com.thepoo7an.unimate.presentation.components.TintedIconBadge
import com.thepoo7an.unimate.presentation.components.UniMateEmptyStateCard
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.theme.CourseAccentColors
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits
import com.thepoo7an.unimate.presentation.theme.UniMateIcons

@Composable
fun CoursesScreen(
    shellState: AppShellUiState.Ready,
    modifier: Modifier = Modifier,
    onOpenPhotoImport: () -> Unit = {},
    viewModel: CoursesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showSemestersSheet by remember { mutableStateOf(false) }
    var semesterEditorTarget by remember { mutableStateOf<Pair<Boolean, Semester?>>(false to null) }
    var semesterDeleteTarget by remember { mutableStateOf<Semester?>(null) }
    var courseEditorTarget by remember { mutableStateOf<Pair<Boolean, Course?>>(false to null) }
    var courseDeleteTarget by remember { mutableStateOf<Course?>(null) }
    var attendanceTargetCourseId by remember { mutableStateOf<String?>(null) }
    var showMajorCatalogDialog by remember { mutableStateOf(false) }

    val scaffoldPadding = LocalScaffoldContentPadding.current
    Box(modifier = modifier.fillMaxSize()) {
        if (state.selectedSemester == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = scaffoldPadding.calculateTopPadding() + 20.dp,
                        bottom = scaffoldPadding.calculateBottomPadding() + 20.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                UniMateEmptyStateCard(
                    icon = UniMateIcons.Outlined.School,
                    title = stringResource(R.string.courses_no_semester_title),
                    description = stringResource(R.string.courses_no_semester_desc),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .testTag("courses_no_semester_card")
                )

                Button(
                    onClick = { semesterEditorTarget = true to null },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("courses_create_first_semester_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(text = stringResource(R.string.courses_create_first_semester))
                }

                FilledTonalButton(
                    onClick = onOpenPhotoImport,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("courses_empty_photo_import_button")
                ) {
                    Icon(
                        imageVector = UniMateIcons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(text = stringResource(R.string.courses_update_from_photo))
                }
            }
        } else {
            val activeViewSemester = state.selectedSemester!!
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = scaffoldPadding.calculateTopPadding() + 12.dp,
                    bottom = scaffoldPadding.calculateBottomPadding() + 92.dp
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SemesterHeaderCard(
                        semester = activeViewSemester,
                        totalCourses = state.totalCourseCount,
                        totalUnits = state.totalUnits,
                        shellState = shellState,
                        onManageSemesters = { showSemestersSheet = true },
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                }

                item(key = "major_catalog_entry") {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenPhotoImport,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("courses_update_from_photo_button")
                        ) {
                            Icon(
                                imageVector = UniMateIcons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(text = stringResource(R.string.courses_update_from_photo))
                        }

                        OutlinedButton(
                            onClick = { showMajorCatalogDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("courses_open_major_catalog_button")
                        ) {
                            Icon(
                                imageVector = UniMateIcons.Outlined.LibraryAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(text = stringResource(R.string.catalog_open_from_courses))
                        }
                    }
                }

                if (state.courses.isNotEmpty()) {
                    item(key = "overall_attendance_card") {
                        OverallAttendanceOverviewCard(
                            summary = state.overallAttendance,
                            shellState = shellState,
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        )
                    }
                }

                if (state.semesters.size > 1) {
                    item {
                        LazyRow(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .testTag("courses_semester_switcher_row"),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(state.semesters, key = { it.id }) { semester ->
                                FilterChip(
                                    selected = semester.id == activeViewSemester.id,
                                    onClick = { viewModel.selectSemester(semester.id) },
                                    label = {
                                        Text(
                                            text = PersianDigits.format(semester.title, shellState.language),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("courses_semester_chip_${semester.id}")
                                )
                            }
                        }
                    }
                }

                item {
                    LazyRow(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                            .testTag("courses_filter_row"),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(CourseFilter.entries) { filter ->
                            FilterChip(
                                selected = state.selectedFilter == filter,
                                onClick = { viewModel.selectFilter(filter) },
                                label = { Text(text = stringResource(filter.labelRes)) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("courses_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

                if (state.filteredCourses.isEmpty()) {
                    item {
                        val filterLabel = stringResource(state.selectedFilter.labelRes)
                        UniMateEmptyStateCard(
                            icon = UniMateIcons.AutoMirrored.Outlined.MenuBook,
                            title = stringResource(R.string.courses_empty_title, filterLabel),
                            description = stringResource(R.string.courses_empty_desc),
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .padding(horizontal = 16.dp)
                                .testTag("courses_empty_card")
                        )
                    }
                } else {
                    items(state.filteredCourses, key = { it.id }) { course ->
                        val summary = state.attendanceByCourse[course.id] ?: CourseAttendanceSummary(
                            presentCount = 0,
                            absentCount = 0,
                            excusedCount = 0,
                            recordedSessions = 0,
                            maxAbsences = state.gradingRules.maxAbsences,
                            totalSessionsPerCourse = state.gradingRules.totalSessionsPerCourse,
                            remainingAbsences = state.gradingRules.maxAbsences,
                            alertLevel = AttendanceAlertLevel.SAFE
                        )
                        CourseListCard(
                            course = course,
                            attendanceSummary = summary,
                            shellState = shellState,
                            onEdit = { courseEditorTarget = true to course },
                            onDelete = { courseDeleteTarget = course },
                            onOpenAttendance = { attendanceTargetCourseId = course.id },
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }

            ExtendedFloatingActionButton(
                onClick = { courseEditorTarget = true to null },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.cd_add_course)
                    )
                },
                text = { Text(text = stringResource(R.string.courses_add_course)) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 16.dp,
                        bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
                    )
                    .minimumInteractiveComponentSize()
                    .testTag("courses_add_course_fab")
            )
        }
    }

    if (showSemestersSheet) {
        ManageSemestersSheet(
            semesters = state.semesters,
            selectedSemesterId = state.selectedSemester?.id,
            shellState = shellState,
            onDismiss = { showSemestersSheet = false },
            onSelectSemester = viewModel::selectSemester,
            onSetActiveSemester = viewModel::setActiveSemester,
            onAddSemester = {
                showSemestersSheet = false
                semesterEditorTarget = true to null
            },
            onEditSemester = { semester ->
                showSemestersSheet = false
                semesterEditorTarget = true to semester
            },
            onDeleteSemester = { semester ->
                showSemestersSheet = false
                semesterDeleteTarget = semester
            }
        )
    }

    if (semesterEditorTarget.first) {
        val editing = semesterEditorTarget.second
        SemesterEditorDialog(
            initialSemester = editing,
            shellState = shellState,
            onDismiss = { semesterEditorTarget = false to null },
            onConfirm = { title, start, end, makeActive ->
                viewModel.saveSemester(
                    editingSemesterId = editing?.id,
                    title = title,
                    startDate = start,
                    endDate = end,
                    makeActive = makeActive
                )
                semesterEditorTarget = false to null
            }
        )
    }

    semesterDeleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { semesterDeleteTarget = null },
            title = { Text(stringResource(R.string.semester_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.semester_delete_confirm,
                        PersianDigits.format(target.title, shellState.language)
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.softDeleteSemester(target.id)
                        semesterDeleteTarget = null
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("semester_confirm_delete_button")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { semesterDeleteTarget = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (courseEditorTarget.first && state.selectedSemester != null) {
        val editing = courseEditorTarget.second
        val targetSemesterId = state.selectedSemester!!.id
        CourseEditorDialog(
            initialCourse = editing,
            maxGrade = shellState.gradingRules.maxGrade,
            shellState = shellState,
            onDismiss = { courseEditorTarget = false to null },
            onConfirm = { code, name, units, type, instructor, status, finalGrade, countInGpa ->
                viewModel.saveCourse(
                    editingCourseId = editing?.id,
                    semesterId = targetSemesterId,
                    code = code,
                    name = name,
                    units = units,
                    type = type,
                    instructor = instructor,
                    status = status,
                    finalGrade = finalGrade,
                    countInGpa = countInGpa
                )
                courseEditorTarget = false to null
            }
        )
    }

    courseDeleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { courseDeleteTarget = null },
            title = { Text(stringResource(R.string.course_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.course_delete_confirm,
                        PersianDigits.format(target.name, shellState.language)
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.softDeleteCourse(target.id)
                        courseDeleteTarget = null
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("course_confirm_delete_button")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { courseDeleteTarget = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    attendanceTargetCourseId?.let { targetCourseId ->
        val course = state.courses.firstOrNull { it.id == targetCourseId }
        if (course != null) {
            val summary = state.attendanceByCourse[course.id] ?: CourseAttendanceSummary(
                presentCount = 0,
                absentCount = 0,
                excusedCount = 0,
                recordedSessions = 0,
                maxAbsences = state.gradingRules.maxAbsences,
                totalSessionsPerCourse = state.gradingRules.totalSessionsPerCourse,
                remainingAbsences = state.gradingRules.maxAbsences,
                alertLevel = AttendanceAlertLevel.SAFE
            )
            CourseAttendanceDialog(
                course = course,
                summary = summary,
                records = state.recordsByCourse[course.id].orEmpty(),
                shellState = shellState,
                onDismiss = { attendanceTargetCourseId = null },
                onLogAttendance = { date, status ->
                    viewModel.logAttendance(course.id, date, status)
                },
                onDeleteRecord = viewModel::softDeleteAttendanceRecord
            )
        }
    }

    if (showMajorCatalogDialog && state.selectedSemester != null) {
        val targetSemester = state.selectedSemester!!
        MajorCatalogDialog(
            language = shellState.language,
            targetSemesterId = targetSemester.id,
            targetSemesterTitle = targetSemester.title,
            passingGrade = shellState.gradingRules.passingGrade,
            maxGrade = shellState.gradingRules.maxGrade,
            onDismiss = { showMajorCatalogDialog = false }
        )
    }
}

@Composable
private fun OverallAttendanceOverviewCard(
    summary: OverallAttendanceSummary,
    shellState: AppShellUiState.Ready,
    modifier: Modifier = Modifier
) {
    val ringColor = when {
        summary.recordedSessions == 0 -> MaterialTheme.colorScheme.primary
        summary.presentPercentage >= 80 -> MaterialTheme.colorScheme.tertiary
        summary.presentPercentage >= 65 -> CourseAccentColors.warningAccent(MaterialTheme.colorScheme)
        else -> MaterialTheme.colorScheme.error
    }

    OutlinedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier.testTag("courses_attendance_overview_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressRing(
                progress = summary.presentPercentage / 100f,
                centerValue = "${PersianDigits.formatNumber(summary.presentPercentage, shellState.language)}٪",
                centerLabel = stringResource(R.string.courses_attendance_percent_present),
                accentColor = ringColor,
                ringSize = 78.dp,
                strokeWidth = 8.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.courses_attendance_overview_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (summary.recordedSessions == 0) {
                    Text(
                        text = stringResource(R.string.courses_attendance_no_records),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AttendanceStatRow(
                            label = stringResource(R.string.courses_attendance_present_label),
                            count = PersianDigits.formatNumber(summary.presentCount, shellState.language),
                            dotColor = MaterialTheme.colorScheme.tertiary
                        )
                        AttendanceStatRow(
                            label = stringResource(R.string.courses_attendance_absent_label),
                            count = PersianDigits.formatNumber(summary.absentCount, shellState.language),
                            dotColor = MaterialTheme.colorScheme.error
                        )
                        AttendanceStatRow(
                            label = stringResource(R.string.courses_attendance_excused_label),
                            count = PersianDigits.formatNumber(summary.excusedCount, shellState.language),
                            dotColor = CourseAccentColors.warningAccent(MaterialTheme.colorScheme)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceStatRow(
    label: String,
    count: String,
    dotColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = count,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SemesterHeaderCard(
    semester: Semester,
    totalCourses: Int,
    totalUnits: Int,
    shellState: AppShellUiState.Ready,
    onManageSemesters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = modifier.testTag("courses_semester_header_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TintedIconBadge(
                        icon = UniMateIcons.Outlined.School,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = PersianDigits.format(semester.title, shellState.language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (semester.isActive) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = stringResource(R.string.courses_active_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(
                                R.string.courses_semester_stats,
                                PersianDigits.formatNumber(totalCourses, shellState.language),
                                PersianDigits.formatNumber(totalUnits, shellState.language)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                TextButton(
                    onClick = onManageSemesters,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("courses_manage_semesters_button")
                ) {
                    Icon(
                        imageVector = UniMateIcons.Outlined.Tune,
                        contentDescription = stringResource(R.string.cd_manage_semesters),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(text = stringResource(R.string.courses_manage_semesters))
                }
            }

            Text(
                text = stringResource(
                    R.string.courses_semester_dates,
                    JalaliDateFormatter.formatDate(semester.startDate, shellState.language, shellState.calendarType),
                    JalaliDateFormatter.formatDate(semester.endDate, shellState.language, shellState.calendarType)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CourseListCard(
    course: Course,
    attendanceSummary: CourseAttendanceSummary,
    shellState: AppShellUiState.Ready,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenAttendance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusLabelRes = when (course.status) {
        CourseStatus.IN_PROGRESS -> R.string.course_status_in_progress
        CourseStatus.PASSED -> R.string.course_status_passed
        CourseStatus.FAILED -> R.string.course_status_failed
        CourseStatus.DROPPED -> R.string.course_status_dropped
    }
    val typeLabelRes = when (course.type) {
        CourseType.THEORY -> R.string.course_type_theory
        CourseType.PRACTICAL -> R.string.course_type_practical
    }
    val courseAccent = CourseAccentColors.accentFor(course.id, MaterialTheme.colorScheme)

    OutlinedCard(
        onClick = onEdit,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier.testTag("course_card_${course.id}")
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
                    .background(courseAccent)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            if (course.code.isNotBlank()) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = courseAccent.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = PersianDigits.format(course.code, shellState.language),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = courseAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = PersianDigits.format(course.name, shellState.language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (course.instructor.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(
                                        R.string.course_instructor_prefix,
                                        PersianDigits.format(course.instructor, shellState.language)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("course_edit_${course.id}")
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
                                .testTag("course_delete_${course.id}")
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
                    CourseBadgeChip(
                        text = stringResource(
                            R.string.course_units_badge,
                            PersianDigits.formatNumber(course.units, shellState.language)
                        ),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                    CourseBadgeChip(
                        text = stringResource(typeLabelRes),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                    CourseBadgeChip(
                        text = stringResource(statusLabelRes),
                        containerColor = when (course.status) {
                            CourseStatus.PASSED -> MaterialTheme.colorScheme.tertiaryContainer
                            CourseStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
                            CourseStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer
                            CourseStatus.DROPPED -> MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        contentColor = when (course.status) {
                            CourseStatus.PASSED -> MaterialTheme.colorScheme.onTertiaryContainer
                            CourseStatus.FAILED -> MaterialTheme.colorScheme.onErrorContainer
                            CourseStatus.IN_PROGRESS -> MaterialTheme.colorScheme.onPrimaryContainer
                            CourseStatus.DROPPED -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    course.finalGrade?.let { grade ->
                        CourseBadgeChip(
                            text = stringResource(
                                R.string.course_grade_badge,
                                PersianDigits.formatNumber(grade, shellState.language)
                            ),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (!course.countInGpa) {
                        CourseBadgeChip(
                            text = stringResource(R.string.course_gpa_excluded_badge),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (course.status != CourseStatus.DROPPED) {
                    val (attBg, attFg, attIcon) = when (attendanceSummary.alertLevel) {
                        AttendanceAlertLevel.SAFE -> Triple(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.onSurface,
                            UniMateIcons.Outlined.EventAvailable
                        )
                        AttendanceAlertLevel.WARNING -> Triple(
                            CourseAccentColors.warningAccent(MaterialTheme.colorScheme).copy(alpha = 0.16f),
                            CourseAccentColors.warningAccent(MaterialTheme.colorScheme),
                            UniMateIcons.Outlined.WarningAmber
                        )
                        AttendanceAlertLevel.EXCEEDED -> Triple(
                            MaterialTheme.colorScheme.errorContainer,
                            MaterialTheme.colorScheme.onErrorContainer,
                            UniMateIcons.Outlined.WarningAmber
                        )
                    }
                    val absenceRatio = if (attendanceSummary.maxAbsences > 0) {
                        (attendanceSummary.absentCount.toFloat() / attendanceSummary.maxAbsences.toFloat()).coerceIn(0f, 1f)
                    } else {
                        if (attendanceSummary.absentCount > 0) 1f else 0f
                    }
                    val barColor = when (attendanceSummary.alertLevel) {
                        AttendanceAlertLevel.SAFE -> MaterialTheme.colorScheme.tertiary
                        AttendanceAlertLevel.WARNING -> CourseAccentColors.warningAccent(MaterialTheme.colorScheme)
                        AttendanceAlertLevel.EXCEEDED -> MaterialTheme.colorScheme.error
                    }

                    Surface(
                        onClick = onOpenAttendance,
                        shape = MaterialTheme.shapes.small,
                        color = attBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("course_attendance_${course.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = attIcon,
                                    contentDescription = stringResource(R.string.cd_course_attendance),
                                    tint = attFg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(
                                        R.string.attendance_badge_summary,
                                        PersianDigits.formatNumber(attendanceSummary.absentCount, shellState.language),
                                        PersianDigits.formatNumber(attendanceSummary.maxAbsences, shellState.language)
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = attFg
                                )
                            }
                            LinearProgressIndicator(
                                progress = { absenceRatio },
                                color = barColor,
                                trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(MaterialTheme.shapes.extraSmall)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseBadgeChip(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
