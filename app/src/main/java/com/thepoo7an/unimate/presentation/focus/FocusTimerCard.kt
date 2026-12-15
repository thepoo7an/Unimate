package com.thepoo7an.unimate.presentation.focus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.presentation.util.PersianDigits

/** Focus section of the calendar screen. Injects its own ViewModel. */
@Composable
fun FocusTimerSection(
    language: AppLanguage,
    modifier: Modifier = Modifier,
    viewModel: FocusTimerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    FocusTimerCard(
        state = state,
        language = language,
        onToggle = viewModel::toggle,
        onFinish = viewModel::finish,
        onReset = viewModel::reset,
        onSelectCourse = viewModel::selectCourse,
        modifier = modifier
    )
}

@Composable
fun FocusTimerCard(
    state: FocusUiState,
    language: AppLanguage,
    onToggle: () -> Unit,
    onFinish: () -> Unit,
    onReset: () -> Unit,
    onSelectCourse: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val timer = state.timer
    val running = timer.running
    val seconds = timer.secondsLeft(System.currentTimeMillis())
    val clock = PersianDigits.format(
        "%02d:%02d".format(seconds / 60, seconds % 60),
        language
    )
    val minutesUnit = stringResource(R.string.study_minutes_unit)
    val summary = state.summary
    val names = state.courses.associate { it.id to it.name }
    val noCourse = stringResource(R.string.focus_no_course)

    OutlinedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier.testTag("focus_timer_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.focus_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(R.string.focus_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(
                    if (timer.mode == FocusMode.WORK) R.string.focus_mode_work else R.string.focus_mode_break
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = clock,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("focus_clock")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = timer.courseId == null,
                    onClick = { onSelectCourse(null) },
                    enabled = !running,
                    label = { Text(noCourse) }
                )
                state.courses.forEach { course ->
                    FilterChip(
                        selected = timer.courseId == course.id,
                        onClick = { onSelectCourse(course.id) },
                        enabled = !running,
                        label = { Text(course.name) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onToggle, modifier = Modifier.testTag("focus_toggle")) {
                    Text(stringResource(if (running) R.string.focus_pause else R.string.focus_start))
                }
                FilledTonalButton(onClick = onFinish, modifier = Modifier.testTag("focus_finish")) {
                    Text(stringResource(R.string.focus_save_finish))
                }
                OutlinedButton(onClick = onReset) {
                    Text(stringResource(R.string.focus_reset))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.focus_today_line, PersianDigits.formatNumber(summary.todayMinutes, language)),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.focus_week_line, PersianDigits.formatNumber(summary.weekMinutes, language)),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.focus_total_line, PersianDigits.formatNumber(summary.totalMinutes, language)),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = stringResource(R.string.focus_per_course),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            if (summary.perCourse.isEmpty()) {
                Text(
                    text = stringResource(R.string.focus_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                summary.perCourse.forEach { row ->
                    val label = row.courseId?.let { names[it] } ?: noCourse
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = label, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${PersianDigits.formatNumber(row.minutes, language)} $minutesUnit",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
