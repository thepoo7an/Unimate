package com.thepoo7an.unimate.presentation.importer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.data.ai.ScheduleConflictReport
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.presentation.components.ObsidianGlassCard
import com.thepoo7an.unimate.presentation.theme.UniMateIcons
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits

/**
 * Prominent preview warning banner listing overlapping weekly sessions and close/simultaneous exams.
 */
@Composable
fun ConflictWarningBanner(
    report: ScheduleConflictReport,
    language: AppLanguage,
    calendarType: CalendarType,
    modifier: Modifier = Modifier
) {
    if (!report.hasConflicts) return
    ObsidianGlassCard(
        accentBorder = MaterialTheme.colorScheme.error,
        modifier = modifier
            .widthIn(max = 680.dp)
            .fillMaxWidth()
            .testTag("photo_import_conflict_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = UniMateIcons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(
                        R.string.photo_import_conflicts_title,
                        PersianDigits.formatNumber(report.totalCount, language)
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
            report.sessionConflicts.take(4).forEach { conflict ->
                val dayName = JalaliDateFormatter.dayOfWeekName(conflict.first.dayOfWeek, language)
                val startTime = JalaliDateFormatter.formatTimeOfDay(
                    maxOf(conflict.first.startMinutes, conflict.second.startMinutes),
                    language
                )
                Text(
                    text = stringResource(
                        R.string.photo_import_conflict_session_item,
                        conflict.first.courseName,
                        conflict.second.courseName,
                        "$dayName $startTime"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            report.examConflicts.take(4).forEach { conflict ->
                val dateText = JalaliDateFormatter.formatDate(conflict.first.dateMillis, language, calendarType)
                Text(
                    text = stringResource(
                        R.string.photo_import_conflict_exam_item,
                        conflict.first.courseName,
                        conflict.second.courseName,
                        dateText
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun CourseCatalogStatusBadge(
    matched: Boolean,
    modifier: Modifier = Modifier
) {
    val containerColor = if (matched) {
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.error.copy(alpha = 0.10f)
    }
    val contentColor = if (matched) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.error
    }
    val labelRes = if (matched) {
        R.string.photo_import_course_badge_matched
    } else {
        R.string.photo_import_course_badge_review
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        border = BorderStroke(0.5.dp, contentColor.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
