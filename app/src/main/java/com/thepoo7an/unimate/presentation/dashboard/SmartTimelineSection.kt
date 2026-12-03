package com.thepoo7an.unimate.presentation.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.usecase.ExamClusterAlert
import com.thepoo7an.unimate.domain.usecase.SmartTimelineItem
import com.thepoo7an.unimate.domain.usecase.TimelineItemType
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits
import java.time.Instant
import java.time.ZoneId

@Composable
fun ExamClusterAlertBanner(
    alert: ExamClusterAlert,
    shellState: AppShellUiState.Ready,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_exam_cluster_banner")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.dashboard_exam_cluster_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = stringResource(
                        R.string.dashboard_exam_cluster_desc,
                        PersianDigits.format(alert.firstCourseName, shellState.language),
                        PersianDigits.format(alert.secondCourseName, shellState.language),
                        PersianDigits.formatNumber(alert.hoursBetween, shellState.language)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@Composable
fun SmartTimelineCard(
    items: List<SmartTimelineItem>,
    shellState: AppShellUiState.Ready,
    onOpenCalendar: () -> Unit,
    onMarkTaskDone: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_smart_timeline_card")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Timeline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.dashboard_timeline_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                TextButton(
                    onClick = onOpenCalendar,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(text = stringResource(R.string.dashboard_upcoming_cta))
                }
            }

            if (items.isEmpty()) {
                Text(
                    text = stringResource(R.string.dashboard_timeline_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEach { item ->
                        SmartTimelineItemRow(
                            item = item,
                            shellState = shellState,
                            onMarkTaskDone = onMarkTaskDone
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartTimelineItemRow(
    item: SmartTimelineItem,
    shellState: AppShellUiState.Ready,
    onMarkTaskDone: (String) -> Unit
) {
    val badgeText = when (item.type) {
        TimelineItemType.CLASS -> stringResource(R.string.dashboard_timeline_class_badge)
        TimelineItemType.EXAM -> stringResource(R.string.dashboard_upcoming_exam_badge)
        TimelineItemType.TASK -> if (item.isOverdue) {
            stringResource(R.string.dashboard_timeline_overdue_badge)
        } else {
            stringResource(R.string.dashboard_upcoming_task_badge)
        }
    }

    val badgeContainer = when {
        item.isOverdue -> MaterialTheme.colorScheme.errorContainer
        item.type == TimelineItemType.EXAM -> MaterialTheme.colorScheme.primaryContainer
        item.type == TimelineItemType.TASK -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val badgeContent = when {
        item.isOverdue -> MaterialTheme.colorScheme.onErrorContainer
        item.type == TimelineItemType.EXAM -> MaterialTheme.colorScheme.onPrimaryContainer
        item.type == TimelineItemType.TASK -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    val minuteVal = item.minuteOfDay ?: run {
        val zoned = Instant.ofEpochMilli(item.sortTimestampMillis).atZone(ZoneId.systemDefault())
        zoned.hour * 60 + zoned.minute
    }
    val timeStr = JalaliDateFormatter.formatTimeOfDay(minuteVal, shellState.language)
    val dayPrefix = if (item.isToday) {
        stringResource(R.string.dashboard_timeline_today_prefix)
    } else {
        JalaliDateFormatter.formatDate(
            epochMillisUtc = item.sortTimestampMillis,
            language = shellState.language,
            calendarType = shellState.calendarType
        )
    }
    val locSuffix = item.location?.let { " • ${PersianDigits.format(it, shellState.language)}" }.orEmpty()
    val seatSuffix = item.seatNumber?.let {
        " • ${stringResource(R.string.exam_seat_badge, PersianDigits.format(it, shellState.language))}"
    }.orEmpty()
    val displayTitle = if (item.type == TimelineItemType.CLASS) {
        item.title
    } else {
        val prefix = item.courseName?.let { "$it — " }.orEmpty()
        "$prefix${item.title}"
    }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timeline_item_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = badgeContainer
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeContent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = PersianDigits.format(displayTitle, shellState.language),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "$dayPrefix • $timeStr$locSuffix$seatSuffix",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (item.isOverdue) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            if (item.type == TimelineItemType.TASK && item.taskId != null) {
                TextButton(
                    onClick = { onMarkTaskDone(item.taskId) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("timeline_mark_done_${item.taskId}")
                ) {
                    Text(text = stringResource(R.string.dashboard_timeline_mark_done))
                }
            }
        }
    }
}
