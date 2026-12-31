package com.thepoo7an.unimate.presentation.timetable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.WeekType
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.theme.CourseAccentColors
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits

/**
 * Compact weekly grid timetable (Saturday–Thursday, plus Friday if scheduled).
 * Displays all sessions matching the active week parity in proportional time blocks.
 */
@Composable
fun WeeklyTimetableGrid(
    sessions: List<TimetableSessionItem>,
    shellState: AppShellUiState.Ready,
    onSessionClick: (TimetableSessionItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleDays = remember(sessions) {
        val hasFriday = sessions.any { it.session.dayOfWeek == AcademicDay.FRIDAY.dayIndex }
        if (hasFriday) AcademicDay.entries else AcademicDay.entries.filter { it != AcademicDay.FRIDAY }
    }

    val (startHour, endHour) = remember(sessions) {
        val minStart = sessions.minOfOrNull { it.session.startTime } ?: (8 * 60)
        val maxEnd = sessions.maxOfOrNull { it.session.endTime } ?: (18 * 60)
        val first = (minStart / 60).coerceIn(0, 8)
        val last = ((maxEnd + 59) / 60).coerceIn(18, 24)
        first to last.coerceAtLeast(first + 4)
    }

    val hourHeight: Dp = 58.dp
    val dayColumnWidth: Dp = 96.dp
    val timeAxisWidth: Dp = 52.dp
    val totalHeight: Dp = hourHeight * (endHour - startHour)
    val horizontalScroll = rememberScrollState()

    val sessionsByDay = remember(sessions) {
        sessions.groupBy { it.session.dayOfWeek }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("timetable_weekly_grid")
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Sticky time axis
            Column(modifier = Modifier.width(timeAxisWidth)) {
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Box(modifier = Modifier.height(totalHeight).fillMaxWidth()) {
                    for (hour in startHour until endHour) {
                        val yOffset = hourHeight * (hour - startHour)
                        Text(
                            text = PersianDigits.format("%02d:00".format(hour), shellState.language),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = yOffset + 2.dp)
                        )
                    }
                }
            }

            VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            // Horizontally scrollable day columns
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(horizontalScroll)
            ) {
                visibleDays.forEachIndexed { idx, day ->
                    val daySessions = sessionsByDay[day.dayIndex].orEmpty()
                    Column(modifier = Modifier.width(dayColumnWidth)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(40.dp)
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = stringResource(day.shortLabelRes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        Box(
                            modifier = Modifier
                                .height(totalHeight)
                                .fillMaxWidth()
                        ) {
                            // Hour grid lines
                            for (hour in startHour until endHour) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
                                    modifier = Modifier.offset(y = hourHeight * (hour - startHour))
                                )
                            }

                            // Session blocks
                            daySessions.forEach { item ->
                                val accent = CourseAccentColors.accentFor(
                                    key = item.course.id,
                                    colorScheme = MaterialTheme.colorScheme
                                )
                                val topMinutes = (item.session.startTime - startHour * 60).coerceAtLeast(0)
                                val durationMinutes = (item.session.endTime - item.session.startTime).coerceAtLeast(30)
                                val blockTop = hourHeight * (topMinutes / 60f)
                                val blockHeight = (hourHeight * (durationMinutes / 60f)).coerceAtLeast(34.dp)
                                val parityBadge = when (item.session.weekType) {
                                    WeekType.ODD -> stringResource(R.string.parity_odd)
                                    WeekType.EVEN -> stringResource(R.string.parity_even)
                                    WeekType.EVERY -> null
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 3.dp, vertical = 1.dp)
                                        .offset(y = blockTop)
                                        .height(blockHeight)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSessionClick(item) }
                                        .testTag("grid_session_${item.session.id}")
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .fillMaxHeight()
                                                .background(accent)
                                        )
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 5.dp, vertical = 3.dp),
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Text(
                                                text = PersianDigits.format(item.course.name, shellState.language),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (item.session.location.isNotBlank() && blockHeight >= 46.dp) {
                                                Text(
                                                    text = PersianDigits.format(item.session.location, shellState.language),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (parityBadge != null && blockHeight >= 58.dp) {
                                                Text(
                                                    text = parityBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = accent,
                                                    maxLines = 1
                                                )
                                            } else if (blockHeight >= 60.dp) {
                                                Text(
                                                    text = JalaliDateFormatter.formatTimeOfDay(
                                                        item.session.startTime,
                                                        shellState.language
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accent,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (idx < visibleDays.lastIndex) {
                        VerticalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        )
                    }
                }
            }
        }
    }
}
