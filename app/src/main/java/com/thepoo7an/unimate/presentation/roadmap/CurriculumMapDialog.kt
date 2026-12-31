package com.thepoo7an.unimate.presentation.roadmap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.Course
import com.thepoo7an.unimate.domain.planning.CurriculumMapBuilder
import com.thepoo7an.unimate.domain.planning.CurriculumMapNode
import com.thepoo7an.unimate.domain.planning.CurriculumNodeStatus
import com.thepoo7an.unimate.domain.planning.ResolvedMajorChart
import com.thepoo7an.unimate.presentation.components.ObsidianGlassCard
import com.thepoo7an.unimate.presentation.components.TintedIconBadge
import com.thepoo7an.unimate.presentation.theme.UniMateIcons
import com.thepoo7an.unimate.presentation.util.PersianDigits

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CurriculumMapDialog(
    major: ResolvedMajorChart,
    courses: List<Course>,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val map = remember(major.id, courses) {
        CurriculumMapBuilder.build(major, courses)
    }
    var selectedCode by remember(major.id) { mutableStateOf<String?>(null) }
    val allNodesByCode = remember(map) {
        map.terms.flatMap { it.nodes }.associateBy { it.course.code }
    }
    val selectedNode = selectedCode?.let { allNodesByCode[it] }
    val highlightPrereqs = remember(selectedNode) {
        selectedNode?.course?.prerequisiteCodes?.toSet().orEmpty()
    }
    val highlightUnlocks = remember(selectedNode) {
        selectedNode?.unlocksCodes?.toSet().orEmpty()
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
                .fillMaxWidth(0.96f)
                .widthIn(max = 760.dp)
                .heightIn(max = 760.dp)
                .testTag("curriculum_map_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TintedIconBadge(
                        icon = UniMateIcons.Outlined.Timeline,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.tree_map_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = major.displayName(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("curriculum_map_close")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_cancel))
                    }
                }

                // Legend row
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LegendChip(
                        label = stringResource(
                            R.string.tree_map_legend_passed,
                            PersianDigits.formatNumber(map.passedCount, language)
                        ),
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    LegendChip(
                        label = stringResource(
                            R.string.tree_map_legend_active,
                            PersianDigits.formatNumber(map.inProgressCount, language)
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    LegendChip(
                        label = stringResource(
                            R.string.tree_map_legend_available,
                            PersianDigits.formatNumber(map.availableCount, language)
                        ),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    LegendChip(
                        label = stringResource(
                            R.string.tree_map_legend_locked,
                            PersianDigits.formatNumber(map.lockedCount, language)
                        ),
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    modifier = Modifier.padding(top = 8.dp)
                )

                // Term-by-term scrollable grid
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    map.terms.forEach { termCol ->
                        Column(
                            modifier = Modifier.width(168.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.catalog_term_chip,
                                        PersianDigits.formatNumber(termCol.termNumber, language)
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            termCol.nodes.forEach { node ->
                                val isSelected = selectedCode == node.course.code
                                val isPrereqHighlight = node.course.code in highlightPrereqs
                                val isUnlockHighlight = node.course.code in highlightUnlocks
                                CurriculumNodeCard(
                                    node = node,
                                    language = language,
                                    isSelected = isSelected,
                                    isPrereqHighlight = isPrereqHighlight,
                                    isUnlockHighlight = isUnlockHighlight,
                                    onClick = {
                                        selectedCode = if (isSelected) null else node.course.code
                                    }
                                )
                            }
                        }
                    }
                }

                // Detail drawer for tapped node
                if (selectedNode != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ObsidianGlassCard(
                        accentBorder = statusColor(selectedNode.status),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                            .testTag("curriculum_map_detail_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = selectedNode.course.displayName(language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${PersianDigits.formatNumber(selectedNode.course.units, language)} ${stringResource(R.string.course_units_suffix)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (selectedNode.course.prerequisiteCodes.isNotEmpty()) {
                                val prereqNames = selectedNode.course.prerequisiteCodes.mapNotNull { code ->
                                    major.courseByCode(code)?.displayName(language)
                                }
                                Text(
                                    text = stringResource(R.string.tree_map_prereqs_line, prereqNames.joinToString("، ")),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selectedNode.unlocksCodes.isNotEmpty()) {
                                val unlockNames = selectedNode.unlocksCodes.mapNotNull { code ->
                                    major.courseByCode(code)?.displayName(language)
                                }
                                Text(
                                    text = stringResource(R.string.tree_map_unlocks_line, unlockNames.joinToString("، ")),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            if (selectedNode.isBottleneck) {
                                Text(
                                    text = stringResource(R.string.tree_map_bottleneck_hint),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.tree_map_tap_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CurriculumNodeCard(
    node: CurriculumMapNode,
    language: AppLanguage,
    isSelected: Boolean,
    isPrereqHighlight: Boolean,
    isUnlockHighlight: Boolean,
    onClick: () -> Unit
) {
    val baseColor = statusColor(node.status)
    val borderColor = when {
        isSelected -> baseColor
        isPrereqHighlight -> MaterialTheme.colorScheme.error
        isUnlockHighlight -> MaterialTheme.colorScheme.tertiary
        else -> baseColor.copy(alpha = 0.45f)
    }
    val borderWidth = if (isSelected || isPrereqHighlight || isUnlockHighlight) 2.dp else 1.dp

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = when {
            isSelected -> baseColor.copy(alpha = 0.18f)
            isPrereqHighlight -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
            isUnlockHighlight -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(borderWidth, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("tree_node_${node.course.code}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = when (node.status) {
                        CurriculumNodeStatus.PASSED -> Icons.Outlined.CheckCircle
                        CurriculumNodeStatus.LOCKED -> Icons.Outlined.Lock
                        else -> UniMateIcons.Outlined.School
                    },
                    contentDescription = null,
                    tint = baseColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = node.course.displayName(language),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${PersianDigits.formatNumber(node.course.units, language)} ${stringResource(R.string.course_units_suffix)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (node.isBottleneck) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = stringResource(R.string.tree_map_bottleneck_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendChip(label: String, color: Color) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun statusColor(status: CurriculumNodeStatus): Color = when (status) {
    CurriculumNodeStatus.PASSED -> MaterialTheme.colorScheme.tertiary
    CurriculumNodeStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primary
    CurriculumNodeStatus.FAILED -> MaterialTheme.colorScheme.error
    CurriculumNodeStatus.AVAILABLE -> MaterialTheme.colorScheme.secondary
    CurriculumNodeStatus.LOCKED -> MaterialTheme.colorScheme.outline
}
