package com.thepoo7an.unimate.presentation.dashboard

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.thepoo7an.unimate.presentation.components.AnimatedPulseDot
import com.thepoo7an.unimate.presentation.components.CircularProgressRing
import com.thepoo7an.unimate.presentation.components.LocalScaffoldContentPadding
import com.thepoo7an.unimate.presentation.components.ObsidianGlassCard
import com.thepoo7an.unimate.presentation.components.TintedIconBadge
import com.thepoo7an.unimate.presentation.components.staggeredEntrance
import com.thepoo7an.unimate.presentation.navigation.AppRoute
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.theme.CourseAccentColors
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits
import androidx.compose.runtime.LaunchedEffect
import com.thepoo7an.unimate.domain.planning.FocusBalanceBuilder
import com.thepoo7an.unimate.domain.planning.StudyBadgeKind
import com.thepoo7an.unimate.domain.planning.StudyStreakCalculator
import com.thepoo7an.unimate.domain.planning.TermLoadLevel
import com.thepoo7an.unimate.presentation.exams.ExamSurvivalDialog
import com.thepoo7an.unimate.presentation.focus.FocusTimerViewModel
import com.thepoo7an.unimate.presentation.gpa.FinalExamSurvivalDialog
import com.thepoo7an.unimate.presentation.planner.NextTermPlannerDialog
import com.thepoo7an.unimate.presentation.profile.StudentAvatarBadge
import com.thepoo7an.unimate.presentation.profile.StudentProfileEditDialog
import com.thepoo7an.unimate.presentation.profile.StudentProfileViewModel
import com.thepoo7an.unimate.presentation.share.ScheduleShareDialog
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import com.thepoo7an.unimate.presentation.theme.UniMateIcons

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    shellState: AppShellUiState.Ready,
    onNavigate: (AppRoute) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val dashboardState by viewModel.uiState.collectAsStateWithLifecycle()
    val profileViewModel: StudentProfileViewModel = hiltViewModel()
    val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
    var showProfileDialog by remember { mutableStateOf(false) }
    val focusViewModel: FocusTimerViewModel = hiltViewModel()
    val focusState by focusViewModel.uiState.collectAsStateWithLifecycle()
    val focusBalance = remember(focusState.courses, focusState.summary) {
        FocusBalanceBuilder.build(focusState.courses, focusState.summary)
    }
    var showShareDialog by remember { mutableStateOf(false) }
    var showSurvivalDialog by remember { mutableStateOf(false) }
    var survivalCourseId by remember { mutableStateOf<String?>(null) }
    var showExamModeDialog by remember { mutableStateOf(false) }
    var showNextTermDialog by remember { mutableStateOf(false) }
    var nowMinutes by remember {
        val now = LocalTime.now()
        mutableStateOf(now.hour * 60 + now.minute)
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            val now = LocalTime.now()
            nowMinutes = now.hour * 60 + now.minute
        }
    }
    val greetingRes = remember {
        when (LocalTime.now().hour) {
            in 5..11 -> R.string.dashboard_greeting_morning
            in 12..16 -> R.string.dashboard_greeting_afternoon
            in 17..20 -> R.string.dashboard_greeting_evening
            else -> R.string.dashboard_greeting_night
        }
    }

    if (showShareDialog) {
        ScheduleShareDialog(
            language = shellState.language,
            onDismiss = { showShareDialog = false }
        )
    }
    if (showProfileDialog) {
        StudentProfileEditDialog(
            initialProfile = profileState.profile,
            majors = profileState.majors,
            language = shellState.language,
            isSaving = profileState.isSaving,
            onDismiss = { showProfileDialog = false },
            onSave = { fullName, universityName, studentId, entryYear, degreeLevel, majorId, customMajor, currentTerm ->
                profileViewModel.saveProfile(
                    fullName = fullName,
                    universityName = universityName,
                    studentId = studentId,
                    entryYear = entryYear,
                    degreeLevel = degreeLevel,
                    selectedMajorId = majorId,
                    customMajorName = customMajor,
                    currentTerm = currentTerm,
                    language = shellState.language,
                    onSaved = { showProfileDialog = false }
                )
            }
        )
    }
    if (showSurvivalDialog) {
        FinalExamSurvivalDialog(
            language = shellState.language,
            passingGrade = shellState.gradingRules.passingGrade,
            maxGrade = shellState.gradingRules.maxGrade,
            initialCourseId = survivalCourseId,
            onDismiss = {
                showSurvivalDialog = false
                survivalCourseId = null
            }
        )
    }
    if (showExamModeDialog) {
        ExamSurvivalDialog(
            language = shellState.language,
            calendarType = shellState.calendarType,
            onDismiss = { showExamModeDialog = false },
            onOpenSurvivalCalc = { courseId ->
                showExamModeDialog = false
                survivalCourseId = courseId
                showSurvivalDialog = true
            }
        )
    }
    if (showNextTermDialog) {
        NextTermPlannerDialog(
            language = shellState.language,
            onDismiss = { showNextTermDialog = false },
            onOpenMajorCatalog = { onNavigate(AppRoute.DegreeRoadmap) }
        )
    }

    val scaffoldPadding = LocalScaffoldContentPadding.current
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 12.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 12.dp
        ),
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
                                TintedIconBadge(
                                    icon = UniMateIcons.Outlined.Backup,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.25f)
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

        // 0. Personalized Greeting + Circular Term Progress Gauge
        item(key = "greeting_term_standing") {
            val pct = (dashboardState.intelligence.semesterProgressFraction * 100f).toInt().coerceIn(0, 100)
            val weekNum = dashboardState.intelligence.academicWeekNumber
            val weekParity = dashboardState.intelligence.academicWeekParity

            ObsidianGlassCard(
                onClick = { onNavigate(AppRoute.Courses) },
                accentBorder = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .staggeredEntrance(0)
                    .testTag("dashboard_greeting_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                onClick = { showProfileDialog = true },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dashboard_profile_avatar_button")
                            ) {
                                StudentAvatarBadge(
                                    initial = dashboardState.studentProfile.avatarInitial,
                                    sizeDp = 32
                                )
                            }
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.dashboard_term_overview_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (weekNum != null && weekParity != null) {
                                val weekStr = PersianDigits.formatNumber(weekNum, shellState.language)
                                val badgeRes = if (weekParity == WeekType.ODD) {
                                    R.string.dashboard_week_odd_badge
                                } else {
                                    R.string.dashboard_week_even_badge
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = stringResource(badgeRes, weekStr),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        val greetingBase = stringResource(greetingRes)
                        val studentFirstName = dashboardState.studentProfile.fullName
                            .trim()
                            .substringBefore(" ")
                            .takeIf { it.isNotBlank() }
                        Text(
                            text = if (studentFirstName != null) {
                                stringResource(R.string.dashboard_greeting_with_name, greetingBase, studentFirstName)
                            } else {
                                greetingBase
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        val profileMajorLabel = profileState.displayMajorName(shellState.language)
                        val semesterLine = dashboardState.activeSemesterTitle?.let {
                            PersianDigits.format(it, shellState.language)
                        } ?: stringResource(R.string.dashboard_semester_none_info)
                        Text(
                            text = if (profileMajorLabel != null) "$profileMajorLabel • $semesterLine" else semesterLine,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (dashboardState.activeSemesterTitle != null) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.dashboard_courses_units_pill,
                                            PersianDigits.formatNumber(dashboardState.activeCourseCount, shellState.language),
                                            PersianDigits.formatNumber(dashboardState.activeTotalUnits, shellState.language)
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (dashboardState.upcomingTasks.isNotEmpty()) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.dashboard_pending_tasks_pill,
                                            PersianDigits.formatNumber(dashboardState.upcomingTasks.size, shellState.language)
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    CircularProgressRing(
                        progress = if (dashboardState.activeSemesterTitle != null) {
                            dashboardState.intelligence.semesterProgressFraction
                        } else {
                            0f
                        },
                        centerValue = "${PersianDigits.formatNumber(pct, shellState.language)}٪",
                        centerLabel = if (weekNum != null) {
                            "W${PersianDigits.formatNumber(weekNum, shellState.language)}"
                        } else {
                            null
                        },
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        ringSize = 86.dp,
                        strokeWidth = 8.dp
                    )
                }
            }
        }

        // Quick Smart Tools: Schedule Builder, Degree Roadmap, Offline QR Share
        item(key = "smart_tools_row") {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .staggeredEntrance(1),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmartToolChipCard(
                    icon = UniMateIcons.Outlined.AutoAwesome,
                    label = stringResource(R.string.builder_short_label),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = { onNavigate(AppRoute.ScheduleBuilder) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_tool_builder")
                )
                SmartToolChipCard(
                    icon = UniMateIcons.Outlined.School,
                    label = stringResource(R.string.roadmap_short_label),
                    tint = MaterialTheme.colorScheme.tertiary,
                    onClick = { onNavigate(AppRoute.DegreeRoadmap) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_tool_roadmap")
                )
                SmartToolChipCard(
                    icon = UniMateIcons.Outlined.QrCode2,
                    label = stringResource(R.string.qr_short_label),
                    tint = MaterialTheme.colorScheme.secondary,
                    onClick = { showShareDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_tool_qr")
                )
            }
        }

        // 1. Primary Hero Focus: Upcoming Exams & Deadlines with Gradient Surface
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.48f),
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f),
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
                        )
                    )
                ),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .staggeredEntrance(2)
                    .testTag("dashboard_upcoming_hero_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        )
                ) {
                    // Subtle machined glass specular rim along the top edge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.24f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                    imageVector = UniMateIcons.Outlined.EventAvailable,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.dashboard_upcoming_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (dashboardState.upcomingExams.isNotEmpty() || dashboardState.upcomingTasks.isNotEmpty()) {
                                AnimatedPulseDot(
                                    color = MaterialTheme.colorScheme.primary,
                                    dotSize = 6.dp
                                )
                            }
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
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(IntrinsicSize.Min)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(4.dp)
                                                    .fillMaxHeight()
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Surface(
                                                        shape = MaterialTheme.shapes.extraSmall,
                                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                    ) {
                                                        Text(
                                                            text = stringResource(R.string.dashboard_upcoming_exam_badge),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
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
                                }

                                dashboardState.upcomingTasks.forEach { taskPreview ->
                                    val task = taskPreview.task
                                    val taskAccent = CourseAccentColors.warningAccent(MaterialTheme.colorScheme)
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
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(IntrinsicSize.Min)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(4.dp)
                                                    .fillMaxHeight()
                                                    .background(taskAccent)
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Surface(
                                                        shape = MaterialTheme.shapes.extraSmall,
                                                        color = taskAccent.copy(alpha = 0.16f)
                                                    ) {
                                                        Text(
                                                            text = stringResource(R.string.dashboard_upcoming_task_badge),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = taskAccent,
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
                        }

                        FilledTonalButton(
                            onClick = { onNavigate(AppRoute.CalendarTasks) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dashboard_open_calendar_button")
                        ) {
                            Icon(
                                imageVector = UniMateIcons.Outlined.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(text = stringResource(R.string.dashboard_upcoming_cta))
                        }
                    }
                }
            }
        }

        // AI Photo Schedule & Exam Scanner Banner
        item(key = "photo_import_banner") {
            ObsidianGlassCard(
                onClick = { onNavigate(AppRoute.PhotoImport) },
                accentBorder = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .staggeredEntrance(3)
                    .testTag("dashboard_photo_import_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TintedIconBadge(
                        icon = UniMateIcons.Outlined.PhotoLibrary,
                        tint = MaterialTheme.colorScheme.tertiary,
                        badgeSize = 40,
                        iconSize = 20
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.photo_import_banner_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.photo_import_banner_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.photo_import_banner_cta),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Student News & Announcements Banner
        item(key = "student_news_banner") {
            ObsidianGlassCard(
                onClick = { onNavigate(AppRoute.StudentNews) },
                accentBorder = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .staggeredEntrance(3)
                    .testTag("dashboard_student_news_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TintedIconBadge(
                        icon = UniMateIcons.Outlined.School,
                        tint = MaterialTheme.colorScheme.primary,
                        badgeSize = 40,
                        iconSize = 20
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_student_news_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.dashboard_student_news_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_student_news_cta),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 1b. Power Tools Row: #3 Final Calc, #4 Exam Mode, #5 Next Term Planner
        item(key = "power_tools_row") {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .staggeredEntrance(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmartToolChipCard(
                    icon = UniMateIcons.Outlined.Calculate,
                    label = stringResource(R.string.survival_short_label),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = {
                        survivalCourseId = null
                        showSurvivalDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_tool_survival_calc")
                )
                SmartToolChipCard(
                    icon = UniMateIcons.Outlined.Bolt,
                    label = stringResource(R.string.cram_short_label),
                    tint = MaterialTheme.colorScheme.secondary,
                    onClick = { showExamModeDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_tool_exam_mode")
                )
                SmartToolChipCard(
                    icon = UniMateIcons.AutoMirrored.Outlined.PlaylistAddCheck,
                    label = stringResource(R.string.planner_short_label),
                    tint = MaterialTheme.colorScheme.tertiary,
                    onClick = { showNextTermDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_tool_next_term")
                )
            }
        }

        val plan = dashboardState.planSnapshot
        if (plan != null) {
            item(key = "personalized_plan_summary") {
                val loadRes = when (plan.loadLevel) {
                    TermLoadLevel.LIGHT -> R.string.full_onboard_load_light
                    TermLoadLevel.BALANCED -> R.string.full_onboard_load_balanced
                    TermLoadLevel.HEAVY -> R.string.full_onboard_load_heavy
                    TermLoadLevel.INTENSE -> R.string.full_onboard_load_intense
                }
                ObsidianGlassCard(
                    onClick = { onNavigate(AppRoute.DegreeRoadmap) },
                    accentBorder = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .staggeredEntrance(4)
                        .testTag("dashboard_personalized_plan_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TintedIconBadge(
                                icon = UniMateIcons.Outlined.AutoAwesome,
                                tint = MaterialTheme.colorScheme.tertiary,
                                badgeSize = 34,
                                iconSize = 18
                            )
                            Text(
                                text = stringResource(R.string.dashboard_plan_summary_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = stringResource(loadRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(
                                R.string.dashboard_plan_summary_body,
                                PersianDigits.formatNumber(plan.dailyPomodoros, shellState.language),
                                PersianDigits.formatNumber(plan.weeklyStudyHours, shellState.language),
                                PersianDigits.formatNumber(plan.estimatedSemestersLeft, shellState.language)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Study Streak & Milestone Badges Card
        item(key = "study_streak_badges") {
            val streak = remember(focusState.sessions, dashboardState.activeCourseCount) {
                StudyStreakCalculator.compute(
                    sessions = focusState.sessions,
                    activeCourseCount = dashboardState.activeCourseCount,
                    nowMillis = System.currentTimeMillis()
                )
            }
            ObsidianGlassCard(
                accentBorder = if (streak.currentStreakDays > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .staggeredEntrance(5)
                    .testTag("dashboard_study_streak_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TintedIconBadge(
                            icon = UniMateIcons.Outlined.Bolt,
                            tint = MaterialTheme.colorScheme.tertiary,
                            badgeSize = 36,
                            iconSize = 19
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    R.string.streak_card_title,
                                    PersianDigits.formatNumber(streak.currentStreakDays, shellState.language)
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(
                                    R.string.streak_card_meta,
                                    PersianDigits.formatNumber(streak.longestStreakDays, shellState.language),
                                    PersianDigits.formatNumber(streak.totalMinutes, shellState.language)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (streak.earnedBadges.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            streak.earnedBadges.forEach { badge ->
                                val badgeRes = when (badge) {
                                    StudyBadgeKind.FIRST_FOCUS -> R.string.streak_badge_first_focus
                                    StudyBadgeKind.STREAK_3_DAYS -> R.string.streak_badge_3_days
                                    StudyBadgeKind.STREAK_7_DAYS -> R.string.streak_badge_7_days
                                    StudyBadgeKind.TEN_SESSIONS -> R.string.streak_badge_10_sessions
                                    StudyBadgeKind.FIFTY_MINUTES -> R.string.streak_badge_50_min
                                    StudyBadgeKind.ACTIVE_TERM -> R.string.streak_badge_active_term
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = stringResource(badgeRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.streak_empty_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 1c. Smart Academic Timeline (Next 7 Days)
        item(key = "smart_timeline") {
            SmartTimelineCard(
                items = dashboardState.intelligence.smartTimeline,
                shellState = shellState,
                onOpenCalendar = { onNavigate(AppRoute.CalendarTasks) },
                onMarkTaskDone = viewModel::markTimelineTaskDone,
                modifier = Modifier.widthIn(max = 720.dp)
            )
        }

        // 2. Today's Classes Card with Course Color Dots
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TintedIconBadge(
                                icon = UniMateIcons.Outlined.Schedule,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = stringResource(R.string.dashboard_today_classes_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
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
                            val highlightedSessionId = dashboardState.todayClasses.firstOrNull {
                                nowMinutes < it.session.endTime
                            }?.session?.id

                            dashboardState.todayClasses.forEach { preview ->
                                val dotColor = CourseAccentColors.accentFor(
                                    key = preview.course.id,
                                    colorScheme = MaterialTheme.colorScheme
                                )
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
                                val isHighlighted = preview.session.id == highlightedSessionId
                                val isOngoing = isHighlighted &&
                                    nowMinutes >= preview.session.startTime &&
                                    nowMinutes < preview.session.endTime
                                val minsUntil = (preview.session.startTime - nowMinutes).coerceAtLeast(0)
                                val countdownLabel = when {
                                    isOngoing -> stringResource(R.string.dashboard_class_ongoing)
                                    isHighlighted && minsUntil in 1..119 -> stringResource(
                                        R.string.dashboard_class_starts_in_min,
                                        PersianDigits.formatNumber(minsUntil, shellState.language)
                                    )
                                    isHighlighted && minsUntil >= 120 -> stringResource(
                                        R.string.dashboard_class_starts_in_hr,
                                        PersianDigits.formatNumber((minsUntil + 30) / 60, shellState.language)
                                    )
                                    else -> null
                                }

                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (isHighlighted) {
                                        dotColor.copy(alpha = 0.08f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        width = if (isHighlighted) 1.dp else 1.dp,
                                        color = if (isHighlighted) {
                                            dotColor.copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = PersianDigits.format(preview.course.name, shellState.language),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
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
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = dotColor.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.timetable_session_time_range, startStr, endStr),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = dotColor,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                        if (countdownLabel != null) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = MaterialTheme.shapes.extraSmall,
                                                    color = if (isOngoing) {
                                                        MaterialTheme.colorScheme.tertiaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    }
                                                ) {
                                                    Text(
                                                        text = countdownLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (isOngoing) {
                                                            MaterialTheme.colorScheme.onTertiaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        },
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                                TextButton(
                                                    onClick = { onNavigate(AppRoute.CalendarTasks) },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("dashboard_next_class_notes_button")
                                                ) {
                                                    Icon(
                                                        imageVector = UniMateIcons.Outlined.Description,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.size(4.dp))
                                                    Text(text = stringResource(R.string.dashboard_class_notes_cta))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2b. Study Focus Balance vs Course Credits (Last 7 Days)
        if (focusState.courses.isNotEmpty()) {
            item(key = "focus_balance_card") {
                OutlinedCard(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .testTag("dashboard_focus_balance_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                TintedIconBadge(
                                    icon = UniMateIcons.Outlined.Timer,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = stringResource(R.string.dashboard_focus_balance_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            TextButton(
                                onClick = { onNavigate(AppRoute.CalendarTasks) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dashboard_focus_balance_cta")
                            ) {
                                Text(text = stringResource(R.string.dashboard_focus_balance_cta))
                            }
                        }

                        val top = focusBalance.topCourse
                        val neglected = focusBalance.neglectedCourse
                        if (top == null) {
                            Text(
                                text = stringResource(R.string.dashboard_focus_balance_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.dashboard_focus_balance_top,
                                        PersianDigits.format(top.courseName, shellState.language),
                                        PersianDigits.formatNumber(top.weekMinutes, shellState.language)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                        if (neglected != null && neglected.courseId != top?.courseId) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.dashboard_focus_balance_neglected,
                                        PersianDigits.format(neglected.courseName, shellState.language),
                                        PersianDigits.formatNumber(neglected.units, shellState.language)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Active University Rules Summary
        item {
            val rules = shellState.gradingRules
            val rulesText = stringResource(
                R.string.dashboard_semester_summary_desc,
                PersianDigits.formatNumber(rules.passingGrade, shellState.language),
                PersianDigits.formatNumber(rules.maxGrade, shellState.language),
                PersianDigits.formatNumber(rules.probationThreshold, shellState.language),
                PersianDigits.formatNumber(rules.maxAbsences, shellState.language),
                PersianDigits.formatNumber(rules.totalSessionsPerCourse, shellState.language)
            )

            Card(
                onClick = { onNavigate(AppRoute.Settings()) },
                shape = MaterialTheme.shapes.large,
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
                    TintedIconBadge(
                        icon = UniMateIcons.Outlined.School,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.dashboard_semester_summary_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = rulesText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 4. Quick Actions Grid with Colorful Tinted Icon Wrappers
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
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        icon = UniMateIcons.AutoMirrored.Outlined.MenuBook,
                        label = stringResource(R.string.dashboard_action_courses),
                        accentColor = MaterialTheme.colorScheme.primary,
                        testTag = "quick_action_courses",
                        onClick = { onNavigate(AppRoute.Courses) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = UniMateIcons.Outlined.AutoGraph,
                        label = stringResource(R.string.dashboard_action_gpa),
                        accentColor = MaterialTheme.colorScheme.tertiary,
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
                        icon = UniMateIcons.Outlined.Schedule,
                        label = stringResource(R.string.dashboard_action_timetable),
                        accentColor = MaterialTheme.colorScheme.secondary,
                        testTag = "quick_action_timetable",
                        onClick = { onNavigate(AppRoute.Timetable) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = UniMateIcons.Outlined.Palette,
                        label = stringResource(R.string.dashboard_action_settings),
                        accentColor = CourseAccentColors.warningAccent(MaterialTheme.colorScheme),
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
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ObsidianGlassCard(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        accentBorder = accentColor,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TintedIconBadge(
                icon = icon,
                tint = accentColor,
                badgeSize = 38,
                iconSize = 20
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SmartToolChipCard(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ObsidianGlassCard(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        accentBorder = tint,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TintedIconBadge(
                icon = icon,
                tint = tint,
                badgeSize = 32,
                iconSize = 17
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
