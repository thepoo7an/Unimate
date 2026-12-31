package com.thepoo7an.unimate.presentation.exams

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.AssessmentType
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.domain.planning.AutoCramScheduleBuilder
import com.thepoo7an.unimate.domain.planning.ExamSurvivalPlan
import com.thepoo7an.unimate.presentation.components.CircularProgressRing
import com.thepoo7an.unimate.presentation.components.ObsidianGlassCard
import com.thepoo7an.unimate.presentation.components.TintedIconBadge
import com.thepoo7an.unimate.presentation.focus.FocusMode
import com.thepoo7an.unimate.presentation.focus.FocusTimerState
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits
import com.thepoo7an.unimate.presentation.theme.UniMateIcons

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExamSurvivalDialog(
    language: AppLanguage,
    calendarType: CalendarType,
    onDismiss: () -> Unit,
    onOpenSurvivalCalc: (courseId: String) -> Unit,
    viewModel: ExamSurvivalViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshNow()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 640.dp)
                .heightIn(min = 380.dp, max = 760.dp)
                .testTag("exam_survival_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TintedIconBadge(
                        icon = UniMateIcons.Outlined.Bolt,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.cram_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.cram_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("exam_survival_close_button")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_cancel))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.plans.isEmpty()) {
                        item(key = "cram_empty") {
                            ObsidianGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                accentBorder = MaterialTheme.colorScheme.primary
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TintedIconBadge(
                                        icon = UniMateIcons.Outlined.EventAvailable,
                                        tint = MaterialTheme.colorScheme.primary,
                                        badgeSize = 48,
                                        iconSize = 24
                                    )
                                    Text(
                                        text = stringResource(R.string.cram_empty_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = stringResource(R.string.cram_empty_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        // Summary Hero
                        item(key = "cram_summary") {
                            val accent = if (state.urgentCount > 0 || state.hasBackToBackWarning) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.secondary
                            }
                            ObsidianGlassCard(
                                accentBorder = accent,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    R.string.cram_summary_count,
                                                    PersianDigits.formatNumber(state.plans.size, language)
                                                ),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        if (state.urgentCount > 0) {
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.errorContainer
                                            ) {
                                                Text(
                                                    text = stringResource(
                                                        R.string.cram_summary_urgent,
                                                        PersianDigits.formatNumber(state.urgentCount, language)
                                                    ),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (state.hasBackToBackWarning) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = UniMateIcons.Outlined.WarningAmber,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.cram_back_to_back_warning),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Auto Daily Cram Schedule Card
                        item(key = "cram_daily_schedule") {
                            var expanded by remember { mutableStateOf(true) }
                            val dailySchedule = remember(state.plans) {
                                AutoCramScheduleBuilder.buildDailySchedule(
                                    plans = state.plans,
                                    nowMillis = System.currentTimeMillis()
                                )
                            }
                            if (dailySchedule.isNotEmpty()) {
                                ObsidianGlassCard(
                                    onClick = { expanded = !expanded },
                                    accentBorder = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cram_auto_schedule_card")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateContentSize()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            TintedIconBadge(
                                                icon = UniMateIcons.Outlined.Schedule,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                badgeSize = 34,
                                                iconSize = 18
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(R.string.cram_auto_plan_title),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = stringResource(
                                                        R.string.cram_auto_plan_subtitle,
                                                        PersianDigits.formatNumber(dailySchedule.size, language)
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = stringResource(
                                                    if (expanded) R.string.cram_auto_plan_hide else R.string.cram_auto_plan_show
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.tertiary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (expanded) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                            dailySchedule.take(6).forEach { day ->
                                                val dayLabel = when (day.dayOffset) {
                                                    0 -> stringResource(R.string.cram_day_today)
                                                    1 -> stringResource(R.string.cram_day_tomorrow)
                                                    else -> JalaliDateFormatter.formatDate(day.dateMillis, language, calendarType)
                                                }
                                                Column(
                                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = dayLabel,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        Text(
                                                            text = stringResource(
                                                                R.string.cram_day_total_poms,
                                                                PersianDigits.formatNumber(day.totalPomodoros, language)
                                                            ),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.tertiary
                                                        )
                                                    }
                                                    day.tasks.forEach { task ->
                                                        val topicPart = task.focusTopicTitle?.let { " • $it" }.orEmpty()
                                                        Text(
                                                            text = "• ${task.courseName} (${PersianDigits.formatNumber(task.pomodoros, language)})$topicPart",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Individual Exam Cards
                        items(state.plans, key = { it.exam.id }) { plan ->
                            ExamPlanCard(
                                plan = plan,
                                language = language,
                                calendarType = calendarType,
                                focusTimer = state.focusTimer,
                                onAddTopic = { title -> viewModel.addTopic(plan.exam.id, title) },
                                onToggleTopic = { topicId -> viewModel.toggleTopic(plan.exam.id, topicId) },
                                onRemoveTopic = { topicId -> viewModel.removeTopic(plan.exam.id, topicId) },
                                onStartPomodoro = { viewModel.startPomodoroForCourse(plan.exam.courseId) },
                                onOpenSurvivalCalc = { onOpenSurvivalCalc(plan.exam.courseId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamPlanCard(
    plan: ExamSurvivalPlan,
    language: AppLanguage,
    calendarType: CalendarType,
    focusTimer: FocusTimerState,
    onAddTopic: (String) -> Unit,
    onToggleTopic: (String) -> Unit,
    onRemoveTopic: (String) -> Unit,
    onStartPomodoro: () -> Unit,
    onOpenSurvivalCalc: () -> Unit
) {
    var draftTopic by remember(plan.exam.id) { mutableStateOf("") }

    val accent = when {
        plan.isUrgent -> MaterialTheme.colorScheme.error
        plan.isBackToBack -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }
    val masteryPct = (plan.masteryFraction * 100f).toInt().coerceIn(0, 100)
    val dateStr = JalaliDateFormatter.formatDate(plan.exam.date, language, calendarType)
    val timeStr = JalaliDateFormatter.formatTimeOfDay(plan.exam.startTime, language)
    val countdownText = if (plan.hoursRemaining <= 48) {
        stringResource(R.string.cram_countdown_hours, PersianDigits.formatNumber(plan.hoursRemaining, language))
    } else {
        stringResource(
            R.string.cram_countdown_days,
            PersianDigits.formatNumber(plan.daysRemaining, language)
        )
    }
    val typeLabel = when (plan.exam.type) {
        AssessmentType.FINAL -> stringResource(R.string.exam_type_final)
        AssessmentType.MIDTERM -> stringResource(R.string.exam_type_midterm)
        AssessmentType.QUIZ -> stringResource(R.string.exam_type_quiz)
        else -> plan.exam.title
    }

    ObsidianGlassCard(
        accentBorder = accent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cram_card_${plan.exam.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = countdownText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = typeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (plan.isBackToBack) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.cram_back_to_back_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = PersianDigits.format(plan.courseName, language),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$dateStr • $timeStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = UniMateIcons.Outlined.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.cram_pomodoros_needed,
                                PersianDigits.formatNumber(plan.recommendedPomodoros, language)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                CircularProgressRing(
                    progress = plan.masteryFraction,
                    centerValue = "${PersianDigits.formatNumber(masteryPct, language)}%",
                    centerLabel = stringResource(R.string.cram_mastery_label),
                    accentColor = if (masteryPct >= 80) MaterialTheme.colorScheme.tertiary else accent,
                    ringSize = 72.dp,
                    strokeWidth = 7.dp
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            Text(
                text = stringResource(R.string.cram_topics_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )

            if (plan.topics.isEmpty()) {
                Text(
                    text = stringResource(R.string.cram_topics_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    plan.topics.forEach { topic ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = topic.isDone,
                                onCheckedChange = { onToggleTopic(topic.id) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("cram_topic_check_${topic.id}")
                            )
                            Text(
                                text = topic.title,
                                style = MaterialTheme.typography.bodySmall,
                                textDecoration = if (topic.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (topic.isDone) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onRemoveTopic(topic.id) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = UniMateIcons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.action_delete),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Inline add topic row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftTopic,
                    onValueChange = { draftTopic = it },
                    placeholder = { Text(stringResource(R.string.cram_add_topic_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cram_topic_input_${plan.exam.id}")
                )
                IconButton(
                    onClick = {
                        if (draftTopic.isNotBlank()) {
                            onAddTopic(draftTopic)
                            draftTopic = ""
                        }
                    },
                    enabled = draftTopic.isNotBlank(),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cram_topic_add_${plan.exam.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.cram_add_topic_action)
                    )
                }
            }

            // Direct Pomodoro + Final Exam Survival Calculator (#3) actions
            val isThisCourseActive = focusTimer.courseId == plan.exam.courseId && focusTimer.mode == FocusMode.WORK
            val isThisCourseRunning = isThisCourseActive && focusTimer.running
            val secondsLeft = if (isThisCourseActive) {
                focusTimer.secondsLeft(focusTimer.tickMillis.takeIf { it > 0L } ?: System.currentTimeMillis())
            } else 0
            val mm = secondsLeft / 60
            val ss = secondsLeft % 60
            val clockText = PersianDigits.format("%02d:%02d".format(mm, ss), language)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.material3.Button(
                    onClick = onStartPomodoro,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("cram_start_pomodoro_${plan.exam.id}")
                ) {
                    Icon(
                        imageVector = UniMateIcons.Outlined.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = when {
                            isThisCourseRunning -> stringResource(R.string.cram_pomodoro_running, clockText)
                            isThisCourseActive -> stringResource(R.string.cram_pomodoro_resume, clockText)
                            else -> stringResource(R.string.cram_pomodoro_start)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    onClick = onOpenSurvivalCalc,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("cram_open_survival_calc_${plan.exam.id}")
                ) {
                    Icon(
                        imageVector = UniMateIcons.Outlined.Calculate,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.survival_short_label),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
