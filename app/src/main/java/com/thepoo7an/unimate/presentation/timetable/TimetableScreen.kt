package com.thepoo7an.unimate.presentation.timetable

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
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.ClassSession
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.presentation.components.LocalScaffoldContentPadding
import com.thepoo7an.unimate.presentation.components.UniMateEmptyStateCard
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.theme.CourseAccentColors
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.thepoo7an.unimate.presentation.share.ScheduleShareDialog
import com.thepoo7an.unimate.presentation.util.PersianDigits
import com.thepoo7an.unimate.presentation.theme.UniMateIcons

@Composable
fun TimetableScreen(
    shellState: AppShellUiState.Ready,
    onNavigateToCourses: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenScheduleBuilder: () -> Unit = {},
    onOpenPhotoImport: () -> Unit = {},
    viewModel: TimetableViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var sessionEditorTarget by remember { mutableStateOf<Pair<Boolean, ClassSession?>>(false to null) }
    var sessionDeleteTarget by remember { mutableStateOf<TimetableSessionItem?>(null) }
    var showShareDialog by remember { mutableStateOf(false) }
    var isGridView by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val icsExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/calendar")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val icsContent = viewModel.exportIcsCalendar()
                        ?: return@runCatching false
                    val stream = context.contentResolver.openOutputStream(uri)
                        ?: error("output stream unavailable")
                    stream.use { out ->
                        out.write(icsContent.toByteArray(Charsets.UTF_8))
                    }
                    true
                }
            }
            val msgRes = when {
                result.isFailure -> R.string.timetable_ics_error
                result.getOrNull() == true -> R.string.timetable_ics_saved
                else -> R.string.timetable_ics_empty
            }
            Toast.makeText(context, context.getString(msgRes), Toast.LENGTH_SHORT).show()
        }
    }

    if (showShareDialog) {
        ScheduleShareDialog(
            language = shellState.language,
            onDismiss = { showShareDialog = false }
        )
    }

    val scaffoldPadding = LocalScaffoldContentPadding.current
    Box(modifier = modifier.fillMaxSize()) {
        if (state.activeSemester == null || state.availableCourses.isEmpty()) {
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
                    icon = UniMateIcons.AutoMirrored.Outlined.MenuBook,
                    title = stringResource(R.string.timetable_no_courses_title),
                    description = stringResource(R.string.timetable_no_courses_desc),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .testTag("timetable_no_courses_card")
                )

                Button(
                    onClick = onNavigateToCourses,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("timetable_go_to_courses_button")
                ) {
                    Text(text = stringResource(R.string.timetable_go_to_courses))
                }
                FilledTonalButton(
                    onClick = onOpenPhotoImport,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("timetable_photo_import_button")
                ) {
                    Icon(
                        imageVector = UniMateIcons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(text = stringResource(R.string.photo_import_title))
                }
            }
        } else {
            val semesterTitle = PersianDigits.format(state.activeSemester?.title.orEmpty(), shellState.language)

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
                    Column(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.timetable_subtitle, semesterTitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val parityOptions = listOf(
                            WeekType.EVERY to R.string.parity_all,
                            WeekType.ODD to R.string.parity_odd,
                            WeekType.EVEN to R.string.parity_even
                        )
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("timetable_parity_row")
                        ) {
                            parityOptions.forEachIndexed { index, (parity, labelRes) ->
                                SegmentedButton(
                                    selected = state.selectedWeekParity == parity,
                                    onClick = { viewModel.selectWeekParity(parity) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = parityOptions.size
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("timetable_parity_${parity.name.lowercase()}")
                                ) {
                                    Text(text = stringResource(labelRes))
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = { isGridView = !isGridView },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("timetable_view_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (isGridView) UniMateIcons.Outlined.ViewDay else UniMateIcons.Outlined.CalendarViewWeek,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (isGridView) R.string.timetable_view_daily else R.string.timetable_view_grid
                                    ),
                                    maxLines = 1,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                            androidx.compose.material3.OutlinedButton(
                                onClick = {
                                    if (state.visibleParitySessions.isEmpty()) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.timetable_wallpaper_empty),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        coroutineScope.launch {
                                            val savedUri = withContext(Dispatchers.Default) {
                                                val bmp = TimetableWallpaperExporter.renderWallpaper(
                                                    context = context,
                                                    semesterTitle = state.activeSemester?.title.orEmpty(),
                                                    weekParity = state.selectedWeekParity,
                                                    sessions = state.visibleParitySessions,
                                                    language = shellState.language
                                                )
                                                TimetableWallpaperExporter.saveAndShare(context, bmp)
                                            }
                                            Toast.makeText(
                                                context,
                                                context.getString(
                                                    if (savedUri != null) R.string.timetable_wallpaper_saved
                                                    else R.string.timetable_wallpaper_error
                                                ),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("timetable_wallpaper_export_button")
                            ) {
                                Icon(
                                    imageVector = UniMateIcons.Outlined.Image,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.timetable_export_wallpaper),
                                    maxLines = 1,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = onOpenScheduleBuilder,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("timetable_builder_button")
                            ) {
                                Icon(
                                    imageVector = UniMateIcons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.builder_short_label),
                                    maxLines = 1,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                            androidx.compose.material3.OutlinedButton(
                                onClick = { showShareDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("timetable_qr_share_button")
                            ) {
                                Icon(
                                    imageVector = UniMateIcons.Outlined.QrCode2,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.qr_short_label),
                                    maxLines = 1,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                        }

                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                if (state.allSemesterSessions.isEmpty()) {
                                    coroutineScope.launch {
                                        val hasData = withContext(Dispatchers.IO) {
                                            viewModel.exportIcsCalendar() != null
                                        }
                                        if (hasData) {
                                            icsExportLauncher.launch("unimate-schedule.ics")
                                        } else {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.timetable_ics_empty),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                } else {
                                    icsExportLauncher.launch("unimate-schedule.ics")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("timetable_ics_export_button")
                        ) {
                            Icon(
                                imageVector = UniMateIcons.Outlined.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.timetable_export_ics),
                                maxLines = 1,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }

                if (isGridView) {
                    item {
                        WeeklyTimetableGrid(
                            sessions = state.visibleParitySessions,
                            shellState = shellState,
                            onSessionClick = { item -> sessionEditorTarget = true to item.session },
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .padding(horizontal = 16.dp)
                        )
                    }
                } else {
                item {
                    LazyRow(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                            .testTag("timetable_day_selector"),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(AcademicDay.entries) { day ->
                            val count = state.sessionCountByDay[day] ?: 0
                            val label = if (count > 0) {
                                "${stringResource(day.shortLabelRes)} (${PersianDigits.formatNumber(count, shellState.language)})"
                            } else {
                                stringResource(day.shortLabelRes)
                            }
                            FilterChip(
                                selected = state.selectedDay == day,
                                onClick = { viewModel.selectDay(day) },
                                label = { Text(text = label) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("timetable_day_${day.name.lowercase()}")
                            )
                        }
                    }
                }

                if (state.visibleDaySessions.isEmpty()) {
                    item {
                        val dayLabel = stringResource(state.selectedDay.shortLabelRes)
                        val parityLabel = when (state.selectedWeekParity) {
                            WeekType.EVERY -> stringResource(R.string.parity_all)
                            WeekType.ODD -> stringResource(R.string.parity_odd)
                            WeekType.EVEN -> stringResource(R.string.parity_even)
                        }

                        UniMateEmptyStateCard(
                            icon = UniMateIcons.Outlined.Schedule,
                            title = stringResource(R.string.timetable_empty_title, dayLabel, parityLabel),
                            description = stringResource(R.string.timetable_empty_desc),
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .padding(horizontal = 16.dp)
                                .testTag("timetable_empty_card")
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(state.selectedDay.shortLabelRes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.timetable_day_sessions_count,
                                        PersianDigits.formatNumber(state.visibleDaySessions.size, shellState.language)
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    items(state.visibleDaySessions.size, key = { state.visibleDaySessions[it].session.id }) { index ->
                        val item = state.visibleDaySessions[index]
                        ClassSessionCard(
                            item = item,
                            isLast = index == state.visibleDaySessions.lastIndex,
                            shellState = shellState,
                            onEdit = { sessionEditorTarget = true to item.session },
                            onDelete = { sessionDeleteTarget = item },
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        )
                    }
                }
                }

                item { Spacer(modifier = Modifier.height(8.dp)) }
            }

            ExtendedFloatingActionButton(
                onClick = { sessionEditorTarget = true to null },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.cd_add_session)
                    )
                },
                text = { Text(text = stringResource(R.string.timetable_add_session)) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 16.dp,
                        bottom = scaffoldPadding.calculateBottomPadding() + 16.dp
                    )
                    .minimumInteractiveComponentSize()
                    .testTag("timetable_add_session_fab")
            )
        }
    }

    if (sessionEditorTarget.first && state.availableCourses.isNotEmpty()) {
        val editing = sessionEditorTarget.second
        ClassSessionEditorDialog(
            initialSession = editing,
            defaultDay = state.selectedDay,
            courses = state.availableCourses,
            allSemesterSessions = state.allSemesterSessions,
            shellState = shellState,
            onCheckConflicts = viewModel::checkConflicts,
            onDismiss = { sessionEditorTarget = false to null },
            onConfirm = { courseId, dayOfWeek, startTime, endTime, location, weekType ->
                viewModel.saveSession(
                    editingSessionId = editing?.id,
                    courseId = courseId,
                    dayOfWeek = dayOfWeek,
                    startTime = startTime,
                    endTime = endTime,
                    location = location,
                    weekType = weekType
                )
                sessionEditorTarget = false to null
            }
        )
    }

    sessionDeleteTarget?.let { target ->
        val startFormatted = JalaliDateFormatter.formatTimeOfDay(target.session.startTime, shellState.language)
        AlertDialog(
            onDismissRequest = { sessionDeleteTarget = null },
            title = { Text(stringResource(R.string.timetable_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.timetable_delete_confirm,
                        PersianDigits.format(target.course.name, shellState.language),
                        startFormatted
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.softDeleteSession(target.session.id)
                        sessionDeleteTarget = null
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("session_confirm_delete_button")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { sessionDeleteTarget = null },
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
private fun ClassSessionCard(
    item: TimetableSessionItem,
    isLast: Boolean,
    shellState: AppShellUiState.Ready,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val startFormatted = JalaliDateFormatter.formatTimeOfDay(item.session.startTime, shellState.language)
    val endFormatted = JalaliDateFormatter.formatTimeOfDay(item.session.endTime, shellState.language)
    val parityLabelRes = when (item.session.weekType) {
        WeekType.EVERY -> R.string.parity_every
        WeekType.ODD -> R.string.parity_odd
        WeekType.EVEN -> R.string.parity_even
    }
    val courseAccent = CourseAccentColors.accentFor(item.course.id, MaterialTheme.colorScheme)

    Row(
        modifier = modifier
            .height(IntrinsicSize.Min)
            .testTag("timetable_session_card_${item.session.id}"),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(58.dp)
                .fillMaxHeight()
        ) {
            Text(
                text = startFormatted,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = courseAccent
            )
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(courseAccent)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(2.dp)
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                )
            }
        }

        OutlinedCard(
            onClick = onEdit,
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier.weight(1f)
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
                            Text(
                                text = PersianDigits.format(item.course.name, shellState.language),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = UniMateIcons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = courseAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.timetable_session_time_range, startFormatted, endFormatted),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = courseAccent
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("session_edit_${item.session.id}")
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
                                    .testTag("session_delete_${item.session.id}")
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
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = when (item.session.weekType) {
                                WeekType.EVERY -> courseAccent.copy(alpha = 0.14f)
                                WeekType.ODD -> MaterialTheme.colorScheme.tertiaryContainer
                                WeekType.EVEN -> MaterialTheme.colorScheme.secondaryContainer
                            }
                        ) {
                            Text(
                                text = stringResource(parityLabelRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = when (item.session.weekType) {
                                    WeekType.EVERY -> courseAccent
                                    WeekType.ODD -> MaterialTheme.colorScheme.onTertiaryContainer
                                    WeekType.EVEN -> MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        if (item.session.location.isNotBlank()) {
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
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = PersianDigits.format(item.session.location, shellState.language),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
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
