package com.thepoo7an.unimate.presentation.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.domain.planning.PlanExam
import com.thepoo7an.unimate.domain.planning.StudyPlanBuilder
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits
import java.time.ZoneId

/**
 * Exam countdown and a 7-day study plan. Shown only when there are upcoming ungraded exams.
 * Mirrors the countdown card in web/js/screens/calendar.js.
 */
@Composable
fun ExamCountdownCard(
    exams: List<ExamItem>,
    language: AppLanguage,
    calendarType: CalendarType,
    modifier: Modifier = Modifier
) {
    val zone = ZoneId.systemDefault()
    val now = System.currentTimeMillis()

    val upcoming = remember(exams) {
        exams
            .filter { it.assessment.score == null && StudyPlanBuilder.daysUntil(it.assessment.date, now, zone) >= 0 }
            .sortedWith(compareBy({ it.assessment.date }, { it.assessment.startTime }))
    }
    if (upcoming.isEmpty()) return

    val plan = remember(upcoming) {
        StudyPlanBuilder.build(
            exams = upcoming.map { PlanExam(it.assessment.id, it.assessment.courseId, it.assessment.date) },
            nowMillis = now,
            zone = zone
        )
    }
    val courseNames = remember(exams) { exams.associate { it.course.id to it.course.name } }
    val minutesUnit = stringResource(R.string.study_minutes_unit)

    OutlinedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier.testTag("exam_countdown_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.study_countdown_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            upcoming.take(5).forEach { item ->
                val days = StudyPlanBuilder.daysUntil(item.assessment.date, now, zone)
                val label = if (days == 0L) {
                    stringResource(R.string.study_countdown_today)
                } else {
                    stringResource(R.string.study_countdown_days, PersianDigits.formatNumber(days, language))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${item.course.name} — ${item.assessment.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = stringResource(R.string.study_plan_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = stringResource(R.string.study_plan_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val freeDay = stringResource(R.string.study_plan_free_day)
            plan.forEach { day ->
                val dayMillis = day.date.atStartOfDay(zone).toInstant().toEpochMilli()
                val dateLabel = JalaliDateFormatter.formatDate(dayMillis, language, calendarType)
                val itemsLabel = if (day.items.isEmpty()) {
                    freeDay
                } else {
                    day.items.joinToString(separator = " • ") { item ->
                        "${courseNames[item.courseId].orEmpty()} ${PersianDigits.formatNumber(item.minutes, language)} $minutesUnit"
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = itemsLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
