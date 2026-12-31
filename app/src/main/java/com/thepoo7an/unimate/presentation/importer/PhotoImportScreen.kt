package com.thepoo7an.unimate.presentation.importer

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.presentation.components.LocalScaffoldContentPadding
import com.thepoo7an.unimate.presentation.components.ObsidianGlassCard
import com.thepoo7an.unimate.presentation.components.TintedIconBadge
import com.thepoo7an.unimate.presentation.components.staggeredEntrance
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.theme.UniMateIcons
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PhotoImportScreen(
    shellState: AppShellUiState.Ready,
    onOpenTimetable: () -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PhotoImportViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scaffoldPadding = LocalScaffoldContentPadding.current
    val defaultSemesterTitle = stringResource(R.string.photo_import_default_semester)

    var editingCourse by remember { mutableStateOf<ImportCourseDraft?>(null) }
    var editingExam by remember { mutableStateOf<ImportExamDraft?>(null) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 3)
    ) { uris ->
        viewModel.addImages(uris)
    }

    editingCourse?.let { draft ->
        EditCourseDraftDialog(
            draft = draft,
            onDismiss = { editingCourse = null },
            onSave = { name, units, instructor ->
                viewModel.updateCourse(draft.id, name, units, instructor)
                editingCourse = null
            }
        )
    }

    editingExam?.let { draft ->
        EditExamDraftDialog(
            draft = draft,
            onDismiss = { editingExam = null },
            onSave = { dateJalali, startTime, location ->
                viewModel.updateExam(draft.id, dateJalali, startTime, location)
                editingExam = null
            }
        )
    }

    AnimatedContent(
        targetState = state.phase,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
        label = "photo_import_phase",
        modifier = modifier.fillMaxSize()
    ) { phase ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = scaffoldPadding.calculateTopPadding() + 12.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 28.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (phase) {
                PhotoImportPhase.PICK, PhotoImportPhase.ERROR -> {
                    item(key = "privacy_note") {
                        ObsidianGlassCard(
                            accentBorder = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                                .staggeredEntrance(0)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TintedIconBadge(
                                    icon = UniMateIcons.Outlined.AutoAwesome,
                                    tint = MaterialTheme.colorScheme.primary,
                                    badgeSize = 38,
                                    iconSize = 20
                                )
                                Text(
                                    text = stringResource(R.string.photo_import_privacy_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (phase == PhotoImportPhase.ERROR) {
                        item(key = "error_card") {
                            ObsidianGlassCard(
                                accentBorder = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .widthIn(max = 680.dp)
                                    .fillMaxWidth()
                                    .testTag("photo_import_error_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = UniMateIcons.Outlined.ErrorOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = stringResource(R.string.photo_import_error_title),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    val errorBody = when {
                                        state.isTimeoutError -> stringResource(R.string.photo_import_error_timeout)
                                        state.isEmptyResultError -> stringResource(R.string.photo_import_error_empty)
                                        else -> state.errorMessage.orEmpty()
                                    }
                                    Text(
                                        text = errorBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (state.selectedImageUris.isNotEmpty()) {
                                        FilledTonalButton(
                                            onClick = viewModel::scanSelectedImages,
                                            modifier = Modifier.testTag("photo_import_retry_button")
                                        ) {
                                            Text(stringResource(R.string.photo_import_retry))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "picker_card") {
                        ObsidianGlassCard(
                            accentBorder = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                                .staggeredEntrance(1)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                TintedIconBadge(
                                    icon = UniMateIcons.Outlined.PhotoLibrary,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    badgeSize = 52,
                                    iconSize = 26
                                )
                                Text(
                                    text = stringResource(R.string.photo_import_banner_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.photo_import_banner_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (state.selectedImageUris.isNotEmpty()) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(state.selectedImageUris, key = { it.toString() }) { uri ->
                                            PickedImageThumbnail(
                                                uri = uri,
                                                onRemove = { viewModel.removeImage(uri) }
                                            )
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        multiPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("photo_import_pick_button")
                                ) {
                                    Icon(
                                        imageVector = UniMateIcons.Outlined.Image,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (state.selectedImageUris.isEmpty()) {
                                            stringResource(R.string.photo_import_pick_button)
                                        } else {
                                            stringResource(R.string.photo_import_pick_more)
                                        }
                                    )
                                }

                                Button(
                                    onClick = viewModel::scanSelectedImages,
                                    enabled = state.selectedImageUris.isNotEmpty(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("photo_import_scan_button")
                                ) {
                                    Icon(
                                        imageVector = UniMateIcons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.photo_import_scan_button))
                                }
                            }
                        }
                    }
                }

                PhotoImportPhase.SCANNING, PhotoImportPhase.SAVING -> {
                    item(key = "loading") {
                        ObsidianGlassCard(
                            accentBorder = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxWidth()
                                .padding(top = 48.dp)
                                .testTag("photo_import_loading_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.tertiary)
                                Text(
                                    text = stringResource(
                                        if (phase == PhotoImportPhase.SCANNING) {
                                            R.string.photo_import_scanning
                                        } else {
                                            R.string.photo_import_saving
                                        }
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                PhotoImportPhase.PREVIEW -> {
                    item(key = "preview_summary") {
                        ObsidianGlassCard(
                            accentBorder = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                                .testTag("photo_import_preview_summary")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.photo_import_preview_summary,
                                        PersianDigits.formatNumber(state.selectedCourseCount, shellState.language),
                                        PersianDigits.formatNumber(state.selectedSessionCount, shellState.language),
                                        PersianDigits.formatNumber(state.selectedExamCount, shellState.language)
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { viewModel.importToSchedule(defaultSemesterTitle) },
                                        enabled = state.canImport,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("photo_import_save_button")
                                    ) {
                                        Text(stringResource(R.string.photo_import_save_button))
                                    }
                                    TextButton(
                                        onClick = viewModel::resetToPicker,
                                        modifier = Modifier.testTag("photo_import_rescan_button")
                                    ) {
                                        Text(stringResource(R.string.photo_import_rescan))
                                    }
                                }
                            }
                        }
                    }

                    if (state.courses.isNotEmpty()) {
                        item(key = "courses_header") {
                            PreviewSectionHeader(stringResource(R.string.photo_import_section_courses))
                        }
                        items(state.courses, key = { "c_${it.id}" }) { course ->
                            ObsidianGlassCard(
                                accentBorder = if (course.selected) MaterialTheme.colorScheme.primary else null,
                                modifier = Modifier
                                    .widthIn(max = 680.dp)
                                    .fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = course.selected,
                                        onCheckedChange = { viewModel.toggleCourse(course.id) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = course.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val meta = buildList {
                                            add(
                                                stringResource(
                                                    R.string.photo_import_units_badge,
                                                    PersianDigits.formatNumber(course.units, shellState.language)
                                                )
                                            )
                                            if (course.instructor.isNotBlank()) add(course.instructor)
                                            if (course.code.isNotBlank()) add(course.code)
                                        }.joinToString(" • ")
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { editingCourse = course }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = stringResource(R.string.photo_import_edit_course_title),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.sessions.isNotEmpty()) {
                        item(key = "sessions_header") {
                            PreviewSectionHeader(stringResource(R.string.photo_import_section_sessions))
                        }
                        items(state.sessions, key = { "s_${it.id}" }) { session ->
                            ObsidianGlassCard(
                                accentBorder = if (session.selected) MaterialTheme.colorScheme.secondary else null,
                                modifier = Modifier
                                    .widthIn(max = 680.dp)
                                    .fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = session.selected,
                                        onCheckedChange = { viewModel.toggleSession(session.id) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.courseName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val dayName = JalaliDateFormatter.dayOfWeekName(session.dayOfWeek, shellState.language)
                                        val timeRange = "${JalaliDateFormatter.formatTimeOfDay(session.startMinutes, shellState.language)}–${JalaliDateFormatter.formatTimeOfDay(session.endMinutes, shellState.language)}"
                                        val weekLabel = when (session.weekType) {
                                            WeekType.EVERY -> stringResource(R.string.photo_import_week_every)
                                            WeekType.ODD -> stringResource(R.string.photo_import_week_odd)
                                            WeekType.EVEN -> stringResource(R.string.photo_import_week_even)
                                        }
                                        val meta = listOfNotNull(
                                            "$dayName $timeRange",
                                            weekLabel,
                                            session.location.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.exams.isNotEmpty()) {
                        item(key = "exams_header") {
                            PreviewSectionHeader(stringResource(R.string.photo_import_section_exams))
                        }
                        items(state.exams, key = { "e_${it.id}" }) { exam ->
                            val hasValidDate = exam.parsedDateMillis != null
                            ObsidianGlassCard(
                                accentBorder = if (!hasValidDate) MaterialTheme.colorScheme.error else if (exam.selected) MaterialTheme.colorScheme.tertiary else null,
                                modifier = Modifier
                                    .widthIn(max = 680.dp)
                                    .fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = exam.selected && hasValidDate,
                                        enabled = hasValidDate,
                                        onCheckedChange = { viewModel.toggleExam(exam.id) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        val typeRes = when (exam.type) {
                                            AssessmentType.FINAL -> R.string.photo_import_exam_type_final
                                            AssessmentType.MIDTERM -> R.string.photo_import_exam_type_midterm
                                            AssessmentType.QUIZ -> R.string.photo_import_exam_type_quiz
                                            AssessmentType.PROJECT -> R.string.photo_import_exam_type_project
                                            AssessmentType.OTHER -> R.string.photo_import_exam_type_other
                                        }
                                        Text(
                                            text = "${exam.courseName} (${stringResource(typeRes)})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val dateLabel = if (exam.parsedDateMillis != null) {
                                            "${JalaliDateFormatter.formatDate(exam.parsedDateMillis, shellState.language, shellState.calendarType)} • ${JalaliDateFormatter.formatTimeOfDay(exam.startMinutes, shellState.language)}"
                                        } else {
                                            stringResource(R.string.photo_import_exam_date_missing)
                                        }
                                        val extra = listOfNotNull(
                                            exam.location.takeIf { it.isNotBlank() },
                                            exam.seatNumber.takeIf { it.isNotBlank() }?.let {
                                                stringResource(R.string.photo_import_seat_label, it)
                                            }
                                        ).joinToString(" • ")
                                        Text(
                                            text = if (extra.isNotBlank()) "$dateLabel • $extra" else dateLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (hasValidDate) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { editingExam = exam }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = stringResource(R.string.photo_import_edit_exam_title),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                PhotoImportPhase.SUCCESS -> {
                    item(key = "success_card") {
                        val summary = state.resultSummary
                        ObsidianGlassCard(
                            accentBorder = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier
                                .widthIn(max = 580.dp)
                                .fillMaxWidth()
                                .padding(top = 24.dp)
                                .testTag("photo_import_success_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TintedIconBadge(
                                    icon = UniMateIcons.Outlined.DoneAll,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    badgeSize = 56,
                                    iconSize = 28
                                )
                                Text(
                                    text = stringResource(R.string.photo_import_success_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (summary != null) {
                                    Text(
                                        text = stringResource(
                                            R.string.photo_import_success_desc,
                                            PersianDigits.formatNumber(summary.courseCount, shellState.language),
                                            PersianDigits.formatNumber(summary.sessionCount, shellState.language),
                                            PersianDigits.formatNumber(summary.examCount, shellState.language),
                                            summary.semesterTitle
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Button(
                                    onClick = onOpenTimetable,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("photo_import_open_timetable")
                                ) {
                                    Text(stringResource(R.string.photo_import_open_timetable))
                                }
                                FilledTonalButton(
                                    onClick = onOpenCalendar,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("photo_import_open_calendar")
                                ) {
                                    Text(stringResource(R.string.photo_import_open_calendar))
                                }
                                TextButton(onClick = viewModel::resetToPicker) {
                                    Text(stringResource(R.string.photo_import_rescan))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxWidth()
            .padding(top = 6.dp, start = 4.dp)
    )
}

@Composable
private fun PickedImageThumbnail(
    uri: Uri,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    var bitmap by remember(uri) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(uri) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .size(104.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        bitmap?.let { img ->
            Image(
                bitmap = img,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } ?: Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = UniMateIcons.Outlined.Image,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            onClick = onRemove,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .minimumInteractiveComponentSize()
                .padding(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.photo_import_remove_image),
                modifier = Modifier
                    .padding(4.dp)
                    .size(16.dp)
            )
        }
    }
}

@Composable
private fun EditCourseDraftDialog(
    draft: ImportCourseDraft,
    onDismiss: () -> Unit,
    onSave: (String, Int, String) -> Unit
) {
    var name by remember(draft.id) { mutableStateOf(draft.name) }
    var unitsText by remember(draft.id) { mutableStateOf(draft.units.toString()) }
    var instructor by remember(draft.id) { mutableStateOf(draft.instructor) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.photo_import_edit_course_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.course_name_label)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = unitsText,
                    onValueChange = { unitsText = it.filter { ch -> ch.isDigit() }.take(1) },
                    label = { Text(stringResource(R.string.course_units_label)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = instructor,
                    onValueChange = { instructor = it },
                    label = { Text(stringResource(R.string.course_instructor_label)) },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, unitsText.toIntOrNull() ?: draft.units, instructor) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun EditExamDraftDialog(
    draft: ImportExamDraft,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var dateJalali by remember(draft.id) { mutableStateOf(draft.dateJalali) }
    var startTime by remember(draft.id) {
        val h = (draft.startMinutes / 60).toString().padStart(2, '0')
        val m = (draft.startMinutes % 60).toString().padStart(2, '0')
        mutableStateOf("$h:$m")
    }
    var location by remember(draft.id) { mutableStateOf(draft.location) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.photo_import_edit_exam_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dateJalali,
                    onValueChange = { dateJalali = it },
                    label = { Text(stringResource(R.string.photo_import_field_date_jalali)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = startTime,
                    onValueChange = { startTime = it },
                    label = { Text(stringResource(R.string.photo_import_field_time)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(stringResource(R.string.session_location_label)) },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(dateJalali, startTime, location) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
