package com.thepoo7an.unimate.presentation.gpa

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.usecase.TargetGpaResult
import com.thepoo7an.unimate.domain.usecase.TargetGpaStatus
import com.thepoo7an.unimate.presentation.util.PersianDigits
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TargetGpaCard(
    targetGpaInput: String,
    targetGpaResult: TargetGpaResult?,
    gradingRules: GradingRules,
    language: AppLanguage,
    onInputChange: (String) -> Unit,
    onSelectPreset: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = if (abs(gradingRules.maxGrade - 20.0) < 0.01) {
        listOf(gradingRules.probationThreshold, 15.0, 17.0, 18.5).distinct()
    } else {
        listOf(
            gradingRules.probationThreshold,
            gradingRules.maxGrade * 0.75,
            gradingRules.maxGrade * 0.85
        ).distinct()
    }.filter { it <= gradingRules.maxGrade }

    val parsedCurrent = PersianDigits.normalizeToAscii(targetGpaInput.trim()).toDoubleOrNull()

    OutlinedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("gpa_target_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.TrackChanges,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.gpa_target_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = stringResource(R.string.gpa_target_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { preset ->
                    val isSelected = parsedCurrent != null && abs(parsedCurrent - preset) < 0.01
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(text = PersianDigits.formatNumber(preset, language)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("gpa_target_preset_${preset.toInt()}")
                    )
                }
            }

            OutlinedTextField(
                value = targetGpaInput,
                onValueChange = onInputChange,
                singleLine = true,
                label = {
                    Text(
                        text = stringResource(
                            R.string.gpa_target_input_label,
                            PersianDigits.formatNumber(gradingRules.maxGrade, language)
                        )
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gpa_target_input")
            )

            if (targetGpaResult != null) {
                val (containerColor, contentColor, message) = when (targetGpaResult.status) {
                    TargetGpaStatus.ACHIEVABLE -> {
                        val reqStr = PersianDigits.formatDecimal(targetGpaResult.requiredAverageGrade ?: 0.0, 2, language)
                        val targetStr = PersianDigits.formatDecimal(targetGpaResult.targetGpa, 2, language)
                        val unitsStr = PersianDigits.formatNumber(targetGpaResult.remainingUnits, language)
                        val maxStr = PersianDigits.formatDecimal(targetGpaResult.maxAchievableGpa ?: 0.0, 2, language)
                        Triple(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.onPrimaryContainer,
                            stringResource(R.string.gpa_target_achievable, targetStr, reqStr, unitsStr, maxStr)
                        )
                    }
                    TargetGpaStatus.ALREADY_ACHIEVED -> {
                        val targetStr = PersianDigits.formatDecimal(targetGpaResult.targetGpa, 2, language)
                        val maxStr = PersianDigits.formatDecimal(targetGpaResult.maxAchievableGpa ?: 0.0, 2, language)
                        Triple(
                            MaterialTheme.colorScheme.secondaryContainer,
                            MaterialTheme.colorScheme.onSecondaryContainer,
                            stringResource(R.string.gpa_target_already_achieved, targetStr, maxStr)
                        )
                    }
                    TargetGpaStatus.UNACHIEVABLE -> {
                        val unitsStr = PersianDigits.formatNumber(targetGpaResult.remainingUnits, language)
                        val reqStr = PersianDigits.formatDecimal(targetGpaResult.requiredAverageGrade ?: 0.0, 2, language)
                        val maxStr = PersianDigits.formatDecimal(targetGpaResult.maxAchievableGpa ?: 0.0, 2, language)
                        Triple(
                            MaterialTheme.colorScheme.errorContainer,
                            MaterialTheme.colorScheme.onErrorContainer,
                            stringResource(R.string.gpa_target_unachievable, unitsStr, reqStr, maxStr)
                        )
                    }
                    TargetGpaStatus.NO_REMAINING_COURSES -> Triple(
                        MaterialTheme.colorScheme.surfaceContainerLow,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                        stringResource(R.string.gpa_target_no_remaining)
                    )
                    TargetGpaStatus.INVALID_TARGET -> Triple(
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.onErrorContainer,
                        stringResource(
                            R.string.gpa_target_invalid,
                            PersianDigits.formatNumber(gradingRules.maxGrade, language)
                        )
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = containerColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gpa_target_result_banner")
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = contentColor,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
