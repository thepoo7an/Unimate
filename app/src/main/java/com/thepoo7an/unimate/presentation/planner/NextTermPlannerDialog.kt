package com.thepoo7an.unimate.presentation.planner

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.planning.AcademicStanding
import com.thepoo7an.unimate.domain.planning.PlannerCandidateCourse
import com.thepoo7an.unimate.presentation.components.ObsidianGlassCard
import com.thepoo7an.unimate.presentation.components.TintedIconBadge
import com.thepoo7an.unimate.presentation.util.PersianDigits
import com.thepoo7an.unimate.presentation.theme.UniMateIcons

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NextTermPlannerDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onOpenMajorCatalog: (() -> Unit)? = null,
    viewModel: NextTermPlannerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summary = state.summary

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
                .widthIn(max = 640.dp)
                .heightIn(min = 420.dp, max = 780.dp)
                .testTag("next_term_planner_dialog")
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
                        icon = UniMateIcons.AutoMirrored.Outlined.PlaylistAddCheck,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                R.string.planner_title,
                                PersianDigits.formatNumber(state.nextTerm, language)
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.planner_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("next_term_planner_close_button")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_cancel))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                val major = state.major
                if (major == null && !state.isLoading) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TintedIconBadge(
                            icon = UniMateIcons.Outlined.School,
                            tint = MaterialTheme.colorScheme.primary,
                            badgeSize = 52,
                            iconSize = 26
                        )
                        Text(
                            text = stringResource(R.string.planner_no_major_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.planner_no_major_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (onOpenMajorCatalog != null) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenMajorCatalog()
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("planner_pick_major_button")
                            ) {
                                Text(stringResource(R.string.planner_pick_major_cta))
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Feedback banner
                        val feedback = state.feedback
                        if (feedback is PlannerFeedback.TermImported) {
                            item(key = "planner_feedback") {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.planner_feedback_imported,
                                                PersianDigits.formatNumber(feedback.courseCount, language),
                                                PersianDigits.formatNumber(feedback.totalUnits, language),
                                                PersianDigits.formatNumber(feedback.termNumber, language)
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        // Credit ceiling hero
                        item(key = "credit_ceiling_hero") {
                            val accent = when {
                                summary.isOverLimit -> MaterialTheme.colorScheme.error
                                summary.standing == AcademicStanding.PROBATION -> MaterialTheme.colorScheme.error
                                summary.standing == AcademicStanding.HONOR_ROLL ||
                                    summary.standing == AcademicStanding.FINAL_TERM -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.primary
                            }
                            val standingLabel = when (summary.standing) {
                                AcademicStanding.PROBATION -> stringResource(R.string.planner_standing_probation)
                                AcademicStanding.REGULAR -> stringResource(R.string.planner_standing_regular)
                                AcademicStanding.HONOR_ROLL -> stringResource(R.string.planner_standing_honor)
                                AcademicStanding.FINAL_TERM -> stringResource(R.string.planner_standing_final)
                            }
                            val progress = if (summary.creditLimit > 0) {
                                (summary.selectedUnits.toFloat() / summary.creditLimit.toFloat()).coerceIn(0f, 1f)
                            } else 0f

                            ObsidianGlassCard(
                                accentBorder = accent,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = stringResource(
                                                    R.string.planner_units_ratio,
                                                    PersianDigits.formatNumber(summary.selectedUnits, language),
                                                    PersianDigits.formatNumber(summary.creditLimit, language)
                                                ),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = accent
                                            )
                                            val gpaText = state.effectiveGpa?.let {
                                                PersianDigits.formatDecimal(it, 2, language)
                                            } ?: "—"
                                            Text(
                                                text = stringResource(R.string.planner_gpa_basis, gpaText),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = accent.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = standingLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = accent,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = accent,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    if (summary.isOverLimit) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = UniMateIcons.Outlined.WarningAmber,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = stringResource(
                                                    R.string.planner_over_limit_warning,
                                                    PersianDigits.formatNumber(-summary.remainingUnits, language)
                                                ),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                                    // Current term quick selector
                                    Text(
                                        text = stringResource(R.string.planner_current_term_label),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        (1..8).forEach { term ->
                                            FilterChip(
                                                selected = state.currentTerm == term,
                                                onClick = { viewModel.setCurrentTerm(term) },
                                                label = {
                                                    Text(
                                                        stringResource(
                                                            R.string.catalog_term_chip,
                                                            PersianDigits.formatNumber(term, language)
                                                        )
                                                    )
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            )
                                        }
                                    }

                                    // Switches: Final term (24 units) + Activate new term
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.planner_final_term_toggle),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Switch(
                                            checked = state.isFinalTerm,
                                            onCheckedChange = viewModel::toggleFinalTerm,
                                            modifier = Modifier.testTag("planner_final_term_switch")
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.planner_activate_term_toggle),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Switch(
                                            checked = state.activateNewTerm,
                                            onCheckedChange = viewModel::toggleActivateNewTerm,
                                            modifier = Modifier.testTag("planner_activate_switch")
                                        )
                                    }
                                }
                            }
                        }

                        // Header row for candidate courses
                        item(key = "candidates_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.planner_candidates_title,
                                        PersianDigits.formatNumber(summary.candidates.size, language)
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (state.selectedCodes.isNotEmpty()) {
                                    TextButton(
                                        onClick = viewModel::clearSelection,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Text(stringResource(R.string.catalog_clear_selection))
                                    }
                                }
                            }
                        }

                        if (summary.candidates.isEmpty()) {
                            item(key = "candidates_empty") {
                                Text(
                                    text = stringResource(R.string.planner_all_cleared),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        } else {
                            items(summary.candidates, key = { it.course.code }) { candidate ->
                                CandidateCourseCard(
                                    candidate = candidate,
                                    isSelected = candidate.course.code in state.selectedCodes,
                                    language = language,
                                    onToggle = { viewModel.toggleCourse(candidate.course.code) }
                                )
                            }
                        }
                    }

                    // Bottom sticky CTA
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { viewModel.createNextTermAndImport(language) },
                            enabled = state.selectedCodes.isNotEmpty() && !summary.isOverLimit && !state.isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("planner_create_term_button")
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.planner_create_term_cta,
                                    PersianDigits.formatNumber(state.nextTerm, language),
                                    PersianDigits.formatNumber(summary.selectedUnits, language)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CandidateCourseCard(
    candidate: PlannerCandidateCourse,
    isSelected: Boolean,
    language: AppLanguage,
    onToggle: () -> Unit
) {
    val accent = when {
        candidate.isOverdue -> MaterialTheme.colorScheme.error
        candidate.isNextTerm && candidate.isUnlocked -> MaterialTheme.colorScheme.tertiary
        !candidate.isUnlocked -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.primary
    }

    ObsidianGlassCard(
        onClick = onToggle,
        accentBorder = if (isSelected) MaterialTheme.colorScheme.primary else accent,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("planner_candidate_${candidate.course.code}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggle() },
                modifier = Modifier.minimumInteractiveComponentSize()
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = candidate.course.displayName(language),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = stringResource(
                                R.string.roadmap_overdue_meta,
                                PersianDigits.formatNumber(candidate.course.recommendedTerm, language),
                                PersianDigits.formatNumber(candidate.course.units, language)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (candidate.isOverdue) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = stringResource(R.string.planner_badge_overdue),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (candidate.isNextTerm) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = stringResource(R.string.planner_badge_next_term),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (!candidate.isUnlocked) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.size(3.dp))
                                Text(
                                    text = stringResource(
                                        R.string.planner_badge_locked,
                                        candidate.missingPrerequisites.joinToString("، ")
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
