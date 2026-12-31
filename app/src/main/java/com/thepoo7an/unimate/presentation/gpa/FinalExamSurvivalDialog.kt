package com.thepoo7an.unimate.presentation.gpa

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.planning.SurvivalStatus
import com.thepoo7an.unimate.presentation.components.CircularProgressRing
import com.thepoo7an.unimate.presentation.components.ObsidianGlassCard
import com.thepoo7an.unimate.presentation.components.TintedIconBadge
import com.thepoo7an.unimate.presentation.util.PersianDigits
import com.thepoo7an.unimate.presentation.theme.UniMateIcons

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FinalExamSurvivalDialog(
    language: AppLanguage,
    passingGrade: Double = 10.0,
    maxGrade: Double = 20.0,
    initialCourseId: String? = null,
    onDismiss: () -> Unit,
    viewModel: FinalExamSurvivalViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialCourseId, maxGrade) {
        viewModel.setTargetGrade(passingGrade, maxGrade)
        if (initialCourseId != null) {
            viewModel.selectCourse(initialCourseId)
        }
    }

    val result = state.result
    val accentColor = when (result.status) {
        SurvivalStatus.SAFE_ALREADY_ACHIEVED -> MaterialTheme.colorScheme.tertiary
        SurvivalStatus.ACHIEVABLE -> MaterialTheme.colorScheme.primary
        SurvivalStatus.CRITICAL -> MaterialTheme.colorScheme.secondary
        SurvivalStatus.IMPOSSIBLE -> MaterialTheme.colorScheme.error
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
                .widthIn(max = 620.dp)
                .heightIn(min = 400.dp, max = 740.dp)
                .testTag("final_survival_dialog")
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
                        icon = UniMateIcons.Outlined.Calculate,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.survival_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.survival_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("final_survival_close_button")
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
                    // Result hero card with glowing gauge
                    item(key = "result_hero") {
                        ObsidianGlassCard(
                            accentBorder = accentColor,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = accentColor.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = stringResource(
                                                when (result.status) {
                                                    SurvivalStatus.SAFE_ALREADY_ACHIEVED -> R.string.survival_status_safe
                                                    SurvivalStatus.ACHIEVABLE -> R.string.survival_status_achievable
                                                    SurvivalStatus.CRITICAL -> R.string.survival_status_critical
                                                    SurvivalStatus.IMPOSSIBLE -> R.string.survival_status_impossible
                                                }
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = when (result.status) {
                                            SurvivalStatus.SAFE_ALREADY_ACHIEVED -> stringResource(R.string.survival_msg_safe)
                                            SurvivalStatus.IMPOSSIBLE -> stringResource(
                                                R.string.survival_msg_impossible,
                                                PersianDigits.formatDecimal(result.maxAchievableGrade, 2, language)
                                            )
                                            else -> stringResource(
                                                R.string.survival_msg_needed,
                                                PersianDigits.formatDecimal(result.requiredFinalScore, 2, language),
                                                PersianDigits.formatDecimal(maxGrade, 0, language)
                                            )
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.survival_meta_line,
                                            PersianDigits.formatDecimal(result.earnedPointsOutOfMax, 2, language),
                                            PersianDigits.formatDecimal(result.finalWeightPercent, 0, language)
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                CircularProgressRing(
                                    progress = if (result.status == SurvivalStatus.SAFE_ALREADY_ACHIEVED) 1f else result.requiredFinalFraction,
                                    centerValue = if (result.status == SurvivalStatus.SAFE_ALREADY_ACHIEVED) "✓"
                                    else PersianDigits.formatDecimal(result.requiredFinalScore.coerceAtMost(maxGrade), 1, language),
                                    centerLabel = "/ ${PersianDigits.formatDecimal(maxGrade, 0, language)}",
                                    accentColor = accentColor,
                                    ringSize = 84.dp,
                                    strokeWidth = 8.dp
                                )
                            }
                        }
                    }

                    // Course quick picker
                    if (state.courses.isNotEmpty()) {
                        item(key = "course_picker") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(state.courses, key = { it.id }) { course ->
                                    FilterChip(
                                        selected = state.selectedCourseId == course.id,
                                        onClick = { viewModel.selectCourse(course.id) },
                                        label = { Text(course.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }

                    // Target grade preset chips
                    item(key = "target_chips") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.survival_target_label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            val presets = listOf(passingGrade, 12.0, 15.0, 17.0, maxGrade).distinct().filter { it <= maxGrade }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                presets.forEach { target ->
                                    FilterChip(
                                        selected = kotlin.math.abs(state.targetGrade - target) < 0.05,
                                        onClick = { viewModel.setTargetGrade(target, maxGrade) },
                                        label = {
                                            Text(
                                                if (kotlin.math.abs(target - passingGrade) < 0.05) {
                                                    stringResource(
                                                        R.string.survival_target_pass,
                                                        PersianDigits.formatDecimal(target, 0, language)
                                                    )
                                                } else {
                                                    PersianDigits.formatDecimal(target, 0, language)
                                                }
                                            )
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("survival_target_${target.toInt()}")
                                    )
                                }
                            }
                        }
                    }

                    // Score components list
                    items(state.components, key = { it.id }) { comp ->
                        OutlinedCard(
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = comp.label,
                                    onValueChange = { viewModel.updateComponent(comp.id, label = it) },
                                    label = { Text(stringResource(R.string.survival_comp_name)) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.3f)
                                )
                                OutlinedTextField(
                                    value = comp.weightText,
                                    onValueChange = { viewModel.updateComponent(comp.id, weight = it) },
                                    label = { Text(stringResource(R.string.survival_comp_weight)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(68.dp)
                                )
                                OutlinedTextField(
                                    value = comp.scoreText,
                                    onValueChange = { viewModel.updateComponent(comp.id, score = it) },
                                    label = { Text(stringResource(R.string.survival_comp_score)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .width(74.dp)
                                        .testTag("survival_score_${comp.id}")
                                )
                                IconButton(onClick = { viewModel.removeComponent(comp.id) }) {
                                    Icon(
                                        UniMateIcons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.action_delete),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    item(key = "add_row") {
                        val defaultRowLabel = stringResource(R.string.survival_comp_default)
                        TextButton(
                            onClick = { viewModel.addComponent(defaultRowLabel) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(stringResource(R.string.survival_add_component))
                        }
                    }
                }
            }
        }
    }
}
