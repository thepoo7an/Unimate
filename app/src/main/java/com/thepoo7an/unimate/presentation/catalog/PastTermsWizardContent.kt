package com.thepoo7an.unimate.presentation.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.planning.MajorCatalogHelper
import com.thepoo7an.unimate.domain.planning.PastImportMode
import com.thepoo7an.unimate.domain.planning.ResolvedMajorChart
import com.thepoo7an.unimate.presentation.util.PersianDigits
import com.thepoo7an.unimate.presentation.theme.UniMateIcons

/**
 * 60-second quick wizard for upper-year students (e.g., starting at Term 5) to pre-populate
 * completed courses from earlier terms either as a fast archive or term-by-term with inline grades.
 */
@Composable
fun PastTermsWizardContent(
    major: ResolvedMajorChart,
    language: AppLanguage,
    currentTerm: Int,
    mode: PastImportMode,
    checkedCodes: Set<String>,
    gradeInputs: Map<String, String>,
    priorGpaInput: String,
    existingNormalizedNames: Set<String>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCurrentTermChange: (Int) -> Unit,
    onModeChange: (PastImportMode) -> Unit,
    onToggleCourse: (String) -> Unit,
    onGradeChange: (String, String) -> Unit,
    onPriorGpaChange: (String) -> Unit,
    onConfirmImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val priorCoursesByTerm = remember(major, currentTerm) {
        major.courses
            .filter { it.recommendedTerm < currentTerm }
            .groupBy { it.recommendedTerm }
            .toSortedMap()
    }

    val allPriorCourses = remember(priorCoursesByTerm) {
        priorCoursesByTerm.values.flatten()
    }
    val checkedUnits = remember(allPriorCourses, checkedCodes) {
        allPriorCourses.filter { it.code in checkedCodes }.sumOf { it.units }
    }
    val overdueCount = remember(allPriorCourses, checkedCodes, existingNormalizedNames) {
        allPriorCourses.count {
            it.code !in checkedCodes && !MajorCatalogHelper.isAlreadyAdded(it, existingNormalizedNames)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Sub-header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(stringResource(R.string.wizard_back_to_courses))
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = stringResource(R.string.wizard_badge_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(end = 10.dp)
            )
        }

        // Current Term Picker (2..8)
        Text(
            text = stringResource(R.string.wizard_current_term_question),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items((2..8).toList()) { term ->
                FilterChip(
                    selected = currentTerm == term,
                    onClick = { onCurrentTermChange(term) },
                    label = {
                        Text(
                            stringResource(
                                R.string.catalog_term_chip,
                                PersianDigits.formatNumber(term, language)
                            )
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("wizard_current_term_$term")
                )
            }
        }

        // Mode selector: Fast Archive vs Exact Per-Term
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = mode == PastImportMode.ARCHIVE,
                onClick = { onModeChange(PastImportMode.ARCHIVE) },
                label = {
                    Text(
                        stringResource(R.string.wizard_mode_archive),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("wizard_mode_archive_chip")
            )
            FilterChip(
                selected = mode == PastImportMode.PER_TERM,
                onClick = { onModeChange(PastImportMode.PER_TERM) },
                label = {
                    Text(
                        stringResource(R.string.wizard_mode_per_term),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("wizard_mode_per_term_chip")
            )
        }

        Text(
            text = stringResource(
                if (mode == PastImportMode.ARCHIVE) R.string.wizard_mode_archive_desc
                else R.string.wizard_mode_per_term_desc,
                PersianDigits.formatNumber(currentTerm - 1, language)
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        if (mode == PastImportMode.ARCHIVE) {
            OutlinedTextField(
                value = priorGpaInput,
                onValueChange = onPriorGpaChange,
                label = { Text(stringResource(R.string.wizard_prior_gpa_label)) },
                placeholder = { Text(stringResource(R.string.wizard_prior_gpa_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("wizard_prior_gpa_input")
            )
        }

        // Pre-checked prior-term courses grouped by term
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            priorCoursesByTerm.forEach { (termNumber, coursesInTerm) ->
                item(key = "hdr_$termNumber") {
                    Text(
                        text = stringResource(
                            R.string.catalog_term_chip,
                            PersianDigits.formatNumber(termNumber, language)
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                }
                items(coursesInTerm, key = { "wiz_${it.code}" }) { course ->
                    val isAlreadyAdded = MajorCatalogHelper.isAlreadyAdded(course, existingNormalizedNames)
                    val isChecked = course.code in checkedCodes
                    OutlinedCard(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = when {
                                isAlreadyAdded -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f)
                                isChecked -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.22f)
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ),
                        border = BorderStroke(
                            1.dp,
                            when {
                                isChecked && !isAlreadyAdded -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.48f)
                                !isChecked && !isAlreadyAdded -> MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isAlreadyAdded) { onToggleCourse(course.code) }
                            .testTag("wizard_course_${course.code}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked || isAlreadyAdded,
                                onCheckedChange = if (isAlreadyAdded) null else ({ onToggleCourse(course.code) }),
                                enabled = !isAlreadyAdded,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = course.displayName(language),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(
                                        if (isAlreadyAdded) R.string.catalog_already_added
                                        else R.string.courses_units_label,
                                        PersianDigits.formatNumber(course.units, language)
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (!isChecked && !isAlreadyAdded) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            if (mode == PastImportMode.PER_TERM && isChecked && !isAlreadyAdded) {
                                Spacer(modifier = Modifier.width(6.dp))
                                OutlinedTextField(
                                    value = gradeInputs[course.code].orEmpty(),
                                    onValueChange = { onGradeChange(course.code, it) },
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.wizard_grade_hint),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier
                                        .width(78.dp)
                                        .testTag("wizard_grade_${course.code}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Summary + primary confirm footer
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        R.string.wizard_summary_passed,
                        PersianDigits.formatNumber(checkedCodes.size, language),
                        PersianDigits.formatNumber(checkedUnits, language)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.tertiary
                )
                if (overdueCount > 0) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = UniMateIcons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.wizard_summary_overdue,
                                    PersianDigits.formatNumber(overdueCount, language)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onConfirmImport,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("wizard_confirm_import_button")
            ) {
                Icon(
                    imageVector = UniMateIcons.Outlined.HistoryEdu,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(stringResource(R.string.wizard_confirm_button))
            }
        }
    }
}
