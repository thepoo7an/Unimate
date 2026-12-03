package com.thepoo7an.unimate.presentation.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.presentation.navigation.AppRoute
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    shellState: AppShellUiState.Ready,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val dashboardState by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (dashboardState.showBackupReminder) {
            item(key = "backup_reminder_banner") {
                AnimatedVisibility(visible = dashboardState.showBackupReminder) {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                            .testTag("dashboard_backup_reminder_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Backup,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = stringResource(R.string.dashboard_backup_reminder_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Text(
                                text = stringResource(R.string.dashboard_backup_reminder_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onNavigate(AppRoute.Settings(scrollToBackup = true)) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("dashboard_backup_reminder_cta")
                                ) {
                                    Text(text = stringResource(R.string.dashboard_backup_reminder_cta))
                                }
                                TextButton(
                                    onClick = viewModel::dismissBackupReminder,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("dashboard_backup_reminder_dismiss")
                                ) {
                                    Text(text = stringResource(R.string.dashboard_backup_reminder_dismiss))
                                }
                            }
                        }
                    }
                }
            }
        }

        val clusterAlert = dashboardState.intelligence.examClusterAlert
        if (clusterAlert != null) {
            item(key = "exam_cluster_alert") {
                ExamClusterAlertBanner(
                    alert = clusterAlert,
                    shellState = shellState,
                    onClick = { onNavigate(AppRoute.CalendarTasks) },
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }
        }

        // 1. Primary Hero Focus: Upcoming Exams & Deadlines
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .testTag("dashboard_upcoming_hero_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EventAvailable,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.dashboard_upcoming_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    if (dashboardState.upcomingExams.isEmpty() && dashboardState.upcomingTasks.isEmpty()) {
                        Text(
                            text = stringResource(R.string.dashboard_upcoming_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        Text(
                            text = stringResource(R.string.dashboard_upcoming_empty_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            dashboardState.upcomingExams.forEach { examPreview ->
                                val exam = examPreview.assessment
                                val dateStr = JalaliDateFormatter.formatDate(
                                    epochMillisUtc = exam.date,
                                    language = shellState.language,
                                    calendarType = shellState.calendarType
                                )
                                val timeStr = JalaliDateFormatter.formatTimeOfDay(
                                    minutesFromMidnight = exam.startTime,
                                    language = shellState.language
                                )
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.dashboard_upcoming_exam_badge),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = PersianDigits.format(
                                                    "${examPreview.course.name} — ${exam.title}",
                                                    shellState.language
                                                ),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        val seatSuffix = if (exam.seatNumber.isNotBlank()) {
                                            " • ${stringResource(R.string.exam_seat_badge, PersianDigits.format(exam.seatNumber, shellState.language))}"
                                        } else {
                                            ""
                                        }
                                        Text(
                                            text = stringResource(
                                                R.string.dashboard_upcoming_exam_line,
                                                dateStr,
                                                PersianDigits.format(exam.location.ifBlank { "-" }, shellState.language),
                                                timeStr
                                            ) + seatSuffix,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            dashboardState.upcomingTasks.forEach { taskPreview ->
                                val task = taskPreview.task
                                val deadlineText = task.deadline?.let { millis ->
                                    val zoned = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
                                    val dateStr = JalaliDateFormatter.formatDate(
                                        millis,
                                        shellState.language,
                                        shellState.calendarType
                                    )
                                    val timeStr = JalaliDateFormatter.formatTimeOfDay(
                                        zoned.hour * 60 + zoned.minute,
                                        shellState.language
                                    )
                                    stringResource(R.string.dashboard_upcoming_task_line, "$dateStr • $timeStr")
                                } ?: stringResource(R.string.task_no_deadline)

                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.tertiaryContainer
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.dashboard_upcoming_task_badge),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            val titlePrefix = taskPreview.course?.let { "${it.name} — " }.orEmpty()
                                            Text(
                                                text = PersianDigits.format(
                                                    "$titlePrefix${task.title}",
                                                    shellState.language
                                                ),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = deadlineText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    FilledTonalButton(
                        onClick = { onNavigate(AppRoute.CalendarTasks) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_open_calendar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(text = stringResource(R.string.dashboard_upcoming_cta))
                    }
                }
            }
        }

        // 1b. Smart Academic Timeline (Next 7 Days)
        item(key = "smart_timeline") {
            SmartTimelineCard(
                items = dashboardState.intelligence.smartTimeline,
                shellState = shellState,
                onOpenCalendar = { onNavigate(AppRoute.CalendarTasks) },
                onMarkTaskDone = viewModel::markTimelineTaskDone,
                modifier = Modifier.widthIn(max = 720.dp)
            )
        }

        // 2. Today's Classes Card
        item {
            OutlinedCard(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .testTag("dashboard_today_classes_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.dashboard_today_classes_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        TextButton(
                            onClick = { onNavigate(AppRoute.Timetable) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_open_timetable_button")
                        ) {
                            Text(text = stringResource(R.string.dashboard_today_classes_cta))
                        }
                    }

                    if (dashboardState.todayClasses.isEmpty()) {
                        Text(
                            text = stringResource(R.string.dashboard_today_classes_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            dashboardState.todayClasses.forEach { preview ->
                                val startStr = JalaliDateFormatter.formatTimeOfDay(
                                    preview.session.startTime,
                                    shellState.language
                                )
                                val endStr = JalaliDateFormatter.formatTimeOfDay(
                                    preview.session.endTime,
                                    shellState.language
                                )
                                val parityText = when (preview.session.weekType) {
                                    WeekType.EVERY -> stringResource(R.string.parity_every)
                                    WeekType.ODD -> stringResource(R.string.parity_odd)
                                    WeekType.EVEN -> stringResource(R.string.parity_even)
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = PersianDigits.format(preview.course.name, shellState.language),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            val locPart = if (preview.session.location.isNotBlank()) {
                                                " • ${PersianDigits.format(preview.session.location, shellState.language)}"
                                            } else {
                                                ""
                                            }
                                            Text(
                                                text = "$parityText$locPart",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.timetable_session_time_range, startStr, endStr),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Semester & Active Rules Summary
        item {
            val rules = shellState.gradingRules
            val semesterInfo = if (dashboardState.activeSemesterTitle != null) {
                stringResource(
                    R.string.dashboard_semester_active_info,
                    PersianDigits.format(dashboardState.activeSemesterTitle.orEmpty(), shellState.language),
                    PersianDigits.formatNumber(dashboardState.activeCourseCount, shellState.language),
                    PersianDigits.formatNumber(dashboardState.activeTotalUnits, shellState.language)
                )
            } else {
                stringResource(R.string.dashboard_semester_none_info)
            }
            val rulesText = stringResource(
                R.string.dashboard_semester_summary_desc,
                PersianDigits.formatNumber(rules.passingGrade, shellState.language),
                PersianDigits.formatNumber(rules.maxGrade, shellState.language),
                PersianDigits.formatNumber(rules.probationThreshold, shellState.language),
                PersianDigits.formatNumber(rules.maxAbsences, shellState.language),
                PersianDigits.formatNumber(rules.totalSessionsPerCourse, shellState.language)
            )

            Card(
                onClick = { onNavigate(AppRoute.Courses) },
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .testTag("dashboard_semester_summary_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.dashboard_semester_summary_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val weekNum = dashboardState.intelligence.academicWeekNumber
                            val weekParity = dashboardState.intelligence.academicWeekParity
                            if (weekNum != null && weekParity != null) {
                                val weekStr = PersianDigits.formatNumber(weekNum, shellState.language)
                                val badgeRes = if (weekParity == WeekType.ODD) {
                                    R.string.dashboard_week_odd_badge
                                } else {
                                    R.string.dashboard_week_even_badge
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = stringResource(badgeRes, weekStr),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = semesterInfo,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (dashboardState.activeSemesterTitle != null) {
                            val pct = (dashboardState.intelligence.semesterProgressFraction * 100f).toInt().coerceIn(0, 100)
                            LinearProgressIndicator(
                                progress = { dashboardState.intelligence.semesterProgressFraction },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = stringResource(
                                    R.string.dashboard_semester_progress_label,
                                    PersianDigits.formatNumber(pct, shellState.language)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = rulesText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4. Quick Actions Grid
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.dashboard_quick_actions_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Outlined.MenuBook,
                        label = stringResource(R.string.dashboard_action_courses),
                        testTag = "quick_action_courses",
                        onClick = { onNavigate(AppRoute.Courses) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Outlined.AutoGraph,
                        label = stringResource(R.string.dashboard_action_gpa),
                        testTag = "quick_action_gpa",
                        onClick = { onNavigate(AppRoute.Gpa) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Outlined.Schedule,
                        label = stringResource(R.string.dashboard_action_timetable),
                        testTag = "quick_action_timetable",
                        onClick = { onNavigate(AppRoute.Timetable) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Outlined.Palette,
                        label = stringResource(R.string.dashboard_action_settings),
                        testTag = "quick_action_settings",
                        onClick = { onNavigate(AppRoute.Settings()) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
