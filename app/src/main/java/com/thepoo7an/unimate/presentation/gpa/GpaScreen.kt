package com.thepoo7an.unimate.presentation.gpa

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.RepeatedCoursePolicy
import com.thepoo7an.unimate.presentation.components.LocalScaffoldContentPadding
import com.thepoo7an.unimate.presentation.components.ObsidianGlassCard
import com.thepoo7an.unimate.presentation.components.TintedIconBadge
import com.thepoo7an.unimate.presentation.components.UniMateEmptyStateCard
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.util.PersianDigits
import kotlin.math.abs
import com.thepoo7an.unimate.presentation.theme.UniMateIcons

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GpaScreen(
    shellState: AppShellUiState.Ready,
    onNavigateToCourses: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GpaViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSurvivalDialog by remember { mutableStateOf(false) }
    val rules = state.gradingRules
    val placeholder = stringResource(R.string.gpa_value_placeholder)

    if (showSurvivalDialog) {
        FinalExamSurvivalDialog(
            language = shellState.language,
            passingGrade = rules.passingGrade,
            maxGrade = rules.maxGrade,
            onDismiss = { showSurvivalDialog = false }
        )
    }

    val semesterGpaText = state.officialSemester.gpa?.let {
        PersianDigits.formatDecimal(it, 2, shellState.language)
    } ?: placeholder
    val cumulativeGpaText = state.officialCumulative.gpa?.let {
        PersianDigits.formatDecimal(it, 2, shellState.language)
    } ?: placeholder

    val activeSemesterGpa = if (state.hasActiveSimulation) {
        state.predictedSemester.gpa
    } else {
        state.officialSemester.gpa
    }
    val showProbationWarning = if (state.hasActiveSimulation) {
        state.predictedSemester.isProbation
    } else {
        state.officialSemester.isProbation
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
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (state.semesters.size > 1) {
            item {
                LazyRow(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .testTag("gpa_semester_switcher"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.semesters, key = { it.id }) { semester ->
                        FilterChip(
                            selected = state.selectedSemester?.id == semester.id,
                            onClick = { viewModel.selectSemester(semester.id) },
                            label = {
                                Text(
                                    text = PersianDigits.format(semester.title, shellState.language),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("gpa_semester_chip_${semester.id}")
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GpaMetricCard(
                    label = stringResource(R.string.gpa_semester_label),
                    value = semesterGpaText,
                    subtitle = stringResource(
                        R.string.gpa_semester_units_label,
                        PersianDigits.formatNumber(state.officialSemester.gradedUnits, shellState.language)
                    ),
                    isAlert = state.officialSemester.isProbation,
                    testTag = "gpa_semester_card",
                    modifier = Modifier.weight(1f)
                )
                GpaMetricCard(
                    label = stringResource(R.string.gpa_cumulative_label),
                    value = cumulativeGpaText,
                    subtitle = stringResource(
                        R.string.gpa_cumulative_units_label,
                        PersianDigits.formatNumber(state.officialCumulative.gradedUnits, shellState.language)
                    ),
                    isAlert = state.officialCumulative.isProbation,
                    testTag = "gpa_cumulative_card",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.semesters.isNotEmpty()) {
            item(key = "gpa_trend_chart") {
                GpaTrendChartCard(
                    points = state.semesterTrendPoints,
                    gradingRules = rules,
                    language = shellState.language,
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }
        }

        item(key = "final_exam_survival_entry") {
            ObsidianGlassCard(
                onClick = { showSurvivalDialog = true },
                accentBorder = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("gpa_open_survival_calc_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TintedIconBadge(
                        icon = UniMateIcons.Outlined.Calculate,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.survival_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.survival_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.survival_short_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (showProbationWarning && activeSemesterGpa != null) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .testTag("gpa_probation_warning_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = UniMateIcons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.gpa_probation_warning_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = stringResource(
                                    R.string.gpa_probation_warning_desc,
                                    PersianDigits.formatDecimal(activeSemesterGpa, 2, shellState.language),
                                    PersianDigits.formatNumber(rules.probationThreshold, shellState.language)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(
                                R.string.gpa_probation_rule,
                                PersianDigits.formatNumber(rules.probationThreshold, shellState.language),
                                PersianDigits.formatNumber(rules.maxGrade, shellState.language)
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (rules.repeatedCoursePolicy == RepeatedCoursePolicy.LATEST) {
                                stringResource(R.string.gpa_policy_latest)
                            } else {
                                stringResource(R.string.gpa_policy_best)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (state.semesterCourses.isEmpty()) {
            item {
                UniMateEmptyStateCard(
                    icon = UniMateIcons.Outlined.AutoGraph,
                    title = stringResource(R.string.gpa_empty_title),
                    description = stringResource(R.string.gpa_empty_desc),
                    actionLabel = stringResource(R.string.gpa_go_to_courses),
                    actionTestTag = "gpa_go_to_courses_button",
                    onActionClick = onNavigateToCourses,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .testTag("gpa_empty_card")
                )
            }
        } else {
            val inProgressCourses = state.breakdownItems.filter {
                it.course.status == CourseStatus.IN_PROGRESS && it.course.countInGpa
            }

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
                        .testTag("gpa_what_if_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = UniMateIcons.Outlined.AutoGraph,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.gpa_what_if_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (state.hasActiveSimulation) {
                                TextButton(
                                    onClick = viewModel::resetSimulation,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("gpa_what_if_reset_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(text = stringResource(R.string.gpa_what_if_reset))
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.gpa_what_if_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (state.hasActiveSimulation) {
                            val predSemStr = state.predictedSemester.gpa?.let {
                                PersianDigits.formatDecimal(it, 2, shellState.language)
                            } ?: placeholder
                            val predCumStr = state.predictedCumulative.gpa?.let {
                                PersianDigits.formatDecimal(it, 2, shellState.language)
                            } ?: placeholder

                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gpa_what_if_prediction_summary")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.gpa_what_if_predicted_semester, predSemStr),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = stringResource(R.string.gpa_what_if_predicted_cumulative, predCumStr),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        if (inProgressCourses.isEmpty()) {
                            Text(
                                text = stringResource(R.string.gpa_what_if_no_courses),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                inProgressCourses.forEach { item ->
                                    val sliderValue = (item.hypotheticalGrade ?: rules.passingGrade)
                                        .toFloat()
                                        .coerceIn(0f, rules.maxGrade.toFloat())
                                    val isSimulated = item.hypotheticalGrade != null

                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = PersianDigits.format(item.course.name, shellState.language),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                    Text(
                                                        text = stringResource(
                                                            R.string.course_units_badge,
                                                            PersianDigits.formatNumber(item.course.units, shellState.language)
                                                        ),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                if (isSimulated) {
                                                    IconButton(
                                                        onClick = { viewModel.clearHypotheticalGrade(item.course.id) },
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("gpa_sim_clear_${item.course.id}")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Close,
                                                            contentDescription = stringResource(R.string.action_cancel)
                                                        )
                                                    }
                                                }
                                            }

                                            Slider(
                                                value = sliderValue,
                                                onValueChange = { next ->
                                                    viewModel.setHypotheticalGrade(
                                                        courseId = item.course.id,
                                                        grade = next.toDouble(),
                                                        maxGrade = rules.maxGrade
                                                    )
                                                },
                                                valueRange = 0f..rules.maxGrade.toFloat(),
                                                modifier = Modifier.testTag("gpa_sim_slider_${item.course.id}")
                                            )

                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                val hypothetical = item.hypotheticalGrade
                                                if (hypothetical != null) {
                                                    Text(
                                                        text = stringResource(
                                                            R.string.gpa_what_if_grade_value,
                                                            PersianDigits.formatDecimal(hypothetical, 2, shellState.language),
                                                            PersianDigits.formatNumber(rules.maxGrade, shellState.language)
                                                        ),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    item.semesterImpact?.let { impact ->
                                                        Text(
                                                            text = formatImpactText(impact, shellState.language),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (impact >= 0) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.error
                                                            }
                                                        )
                                                    }
                                                } else {
                                                    Text(
                                                        text = stringResource(R.string.gpa_breakdown_pending),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
            }

            item {
                TargetGpaCard(
                    targetGpaInput = state.targetGpaInput,
                    targetGpaResult = state.targetGpaResult,
                    gradingRules = rules,
                    language = shellState.language,
                    onInputChange = viewModel::updateTargetGpaInput,
                    onSelectPreset = viewModel::selectTargetPreset,
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }

            item {
                GradeNeedCard(
                    language = shellState.language,
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }

            item {
                Text(
                    text = stringResource(R.string.gpa_breakdown_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                )
            }

            items(state.breakdownItems, key = { it.course.id }) { item ->
                val course = item.course
                val badgeText = when {
                    !course.countInGpa || course.status == CourseStatus.DROPPED ->
                        stringResource(R.string.gpa_breakdown_excluded)
                    course.status == CourseStatus.IN_PROGRESS && item.hypotheticalGrade != null ->
                        stringResource(
                            R.string.gpa_what_if_grade_value,
                            PersianDigits.formatDecimal(item.hypotheticalGrade, 2, shellState.language),
                            PersianDigits.formatNumber(rules.maxGrade, shellState.language)
                        )
                    course.status == CourseStatus.IN_PROGRESS || course.finalGrade == null ->
                        stringResource(R.string.gpa_breakdown_pending)
                    else ->
                        stringResource(
                            R.string.course_grade_badge,
                            PersianDigits.formatDecimal(course.finalGrade, 2, shellState.language)
                        )
                }

                OutlinedCard(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .testTag("gpa_breakdown_card_${course.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = PersianDigits.format(course.name, shellState.language),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = stringResource(
                                    R.string.course_units_badge,
                                    PersianDigits.formatNumber(course.units, shellState.language)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun formatImpactText(impact: Double, language: AppLanguage): String {
    return when {
        abs(impact) < 0.005 -> stringResource(R.string.gpa_what_if_impact_neutral)
        impact > 0 -> stringResource(
            R.string.gpa_what_if_impact_positive,
            PersianDigits.formatDecimal(impact, 2, language)
        )
        else -> stringResource(
            R.string.gpa_what_if_impact_negative,
            PersianDigits.formatDecimal(impact, 2, language)
        )
    }
}

@Composable
private fun GpaMetricCard(
    label: String,
    value: String,
    subtitle: String,
    isAlert: Boolean,
    testTag: String,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (isAlert) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isAlert) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            }
        ),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = if (isAlert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
