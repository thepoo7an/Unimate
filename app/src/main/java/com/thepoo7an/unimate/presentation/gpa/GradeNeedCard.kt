package com.thepoo7an.unimate.presentation.gpa

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.usecase.GradeNeedResult
import com.thepoo7an.unimate.presentation.util.PersianDigits

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GradeNeedCard(
    language: AppLanguage,
    modifier: Modifier = Modifier,
    viewModel: GradeNeedViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    OutlinedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("gpa_grade_need_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.grade_need_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(R.string.grade_need_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (state.courses.isEmpty()) {
                Text(
                    text = stringResource(R.string.grade_need_no_courses),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.courses.forEach { course ->
                    FilterChip(
                        selected = course.id == state.selectedCourseId,
                        onClick = { viewModel.selectCourse(course.id) },
                        label = { Text(text = course.name) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("grade_need_course_${course.id}")
                    )
                }
            }

            OutlinedTextField(
                value = state.targetInput,
                onValueChange = viewModel::updateTarget,
                singleLine = true,
                label = { Text(text = stringResource(R.string.grade_need_target_label)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("grade_need_target_input")
            )

            val message = gradeNeedMessage(state.result, state.targetInput, state.maxGrade, language)
            if (message != null) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("grade_need_result")
                )
            }
        }
    }
}

@Composable
private fun gradeNeedMessage(
    result: GradeNeedResult?,
    rawTarget: String,
    maxGrade: Double,
    language: AppLanguage
): String? {
    val target = PersianDigits.normalizeToAscii(rawTarget.trim()).toDoubleOrNull()
    return when (result) {
        null -> null
        GradeNeedResult.InvalidInput -> stringResource(R.string.grade_need_invalid)
        GradeNeedResult.NoWeights -> stringResource(R.string.grade_need_no_weights)
        is GradeNeedResult.WeightsNotHundred -> stringResource(
            R.string.grade_need_not_hundred,
            PersianDigits.formatNumber(result.weightSum, language)
        )
        is GradeNeedResult.NoRemaining -> stringResource(R.string.grade_need_no_remaining)
        is GradeNeedResult.AlreadyReached -> stringResource(R.string.grade_need_reached)
        is GradeNeedResult.Unreachable -> stringResource(
            R.string.grade_need_unreachable,
            PersianDigits.formatNumber(result.maxPossible, language)
        )
        is GradeNeedResult.Ok -> stringResource(
            R.string.grade_need_ok,
            PersianDigits.formatNumber(target ?: 0.0, language),
            PersianDigits.formatNumber(result.requiredOnMaxGrade, language),
            PersianDigits.formatNumber(maxGrade, language),
            PersianDigits.formatNumber(result.requiredPercent, language)
        )
    }
}
