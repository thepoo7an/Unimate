package com.thepoo7an.unimate.presentation.roadmap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.planning.DegreeCategory
import com.thepoo7an.unimate.domain.planning.DegreeRoadmapTargets
import com.thepoo7an.unimate.presentation.catalog.MajorCatalogDialog
import com.thepoo7an.unimate.presentation.components.CircularProgressRing
import com.thepoo7an.unimate.presentation.components.LocalScaffoldContentPadding
import com.thepoo7an.unimate.presentation.components.ObsidianGlassCard
import com.thepoo7an.unimate.presentation.components.TintedIconBadge
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.planner.NextTermPlannerDialog
import com.thepoo7an.unimate.presentation.util.PersianDigits
import com.thepoo7an.unimate.presentation.theme.UniMateIcons

@Composable
fun DegreeRoadmapScreen(
    shellState: AppShellUiState.Ready,
    modifier: Modifier = Modifier,
    viewModel: DegreeRoadmapViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showEditTargetsDialog by remember { mutableStateOf(false) }
    var showAddPrereqDialog by remember { mutableStateOf(false) }
    var showMajorCatalogDialog by remember { mutableStateOf(false) }
    var showNextTermDialog by remember { mutableStateOf(false) }
    var showCurriculumMapDialog by remember { mutableStateOf(false) }

    val summary = state.summary
    val percent = (summary.completionFraction * 100f).toInt().coerceIn(0, 100)

    val scaffoldPadding = LocalScaffoldContentPadding.current
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("degree_roadmap_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 14.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 14.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            OutlinedCard(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TintedIconBadge(
                                icon = UniMateIcons.Outlined.School,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = stringResource(R.string.roadmap_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = stringResource(
                                R.string.roadmap_units_progress,
                                PersianDigits.formatNumber(summary.totalPassedUnits, shellState.language),
                                PersianDigits.formatNumber(summary.totalTargetUnits, shellState.language)
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(
                                R.string.roadmap_eta_semesters,
                                PersianDigits.formatNumber(summary.totalRemainingUnits, shellState.language),
                                PersianDigits.formatNumber(summary.estimatedRemainingSemesters, shellState.language)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.currentTerm != null || state.priorCumulativeGpa != null) {
                            val parts = buildList {
                                state.currentTerm?.let { t ->
                                    add(
                                        stringResource(
                                            R.string.catalog_term_chip,
                                            PersianDigits.formatNumber(t, shellState.language)
                                        )
                                    )
                                }
                                state.priorCumulativeGpa?.let { g ->
                                    add(
                                        stringResource(
                                            R.string.roadmap_prior_gpa_badge,
                                            PersianDigits.formatDecimal(g, 2, shellState.language)
                                        )
                                    )
                                }
                            }
                            Text(
                                text = parts.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            Button(
                                onClick = { showMajorCatalogDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("roadmap_open_major_catalog_button")
                            ) {
                                Icon(
                                    imageVector = UniMateIcons.Outlined.LibraryAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.catalog_open_button_short),
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = { showNextTermDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("roadmap_open_next_term_planner_button")
                            ) {
                                Icon(
                                    imageVector = UniMateIcons.AutoMirrored.Outlined.PlaylistAddCheck,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.planner_short_label),
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    if (state.selectedMajor != null) showCurriculumMapDialog = true
                                    else showMajorCatalogDialog = true
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("roadmap_open_tree_map_button")
                            ) {
                                Icon(
                                    imageVector = UniMateIcons.Outlined.Timeline,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.tree_map_short_label),
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    if (state.selectedMajor != null) showCurriculumMapDialog = true
                                    else showMajorCatalogDialog = true
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("roadmap_open_tree_map_button")
                            ) {
                                Icon(
                                    imageVector = UniMateIcons.Outlined.Timeline,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.tree_map_short_label),
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = { showEditTargetsDialog = true },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.roadmap_edit_targets),
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                        }
                    }

                    CircularProgressRing(
                        progress = summary.completionFraction,
                        centerValue = "${PersianDigits.formatNumber(percent, shellState.language)}%",
                        centerLabel = stringResource(R.string.roadmap_complete_label),
                        ringSize = 86.dp,
                        strokeWidth = 8.dp,
                        accentColor = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        // Category breakdown cards
        items(summary.categories, key = { it.category.name }) { cat ->
            val accent = when (cat.category) {
                DegreeCategory.GENERAL -> MaterialTheme.colorScheme.secondary
                DegreeCategory.BASIC -> MaterialTheme.colorScheme.primary
                DegreeCategory.CORE -> MaterialTheme.colorScheme.tertiary
                DegreeCategory.SPECIALIZED -> MaterialTheme.colorScheme.primary
            }
            OutlinedCard(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(cat.category.labelRes()),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(
                                R.string.roadmap_category_ratio,
                                PersianDigits.formatNumber(cat.passedUnits, shellState.language),
                                PersianDigits.formatNumber(cat.targetUnits, shellState.language)
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { cat.fraction },
                        color = accent,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = stringResource(
                            R.string.roadmap_category_meta,
                            PersianDigits.formatNumber(cat.inProgressUnits, shellState.language),
                            PersianDigits.formatNumber(cat.remainingUnits, shellState.language)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Overdue courses from earlier terms
        if (state.overdueCourses.isNotEmpty()) {
            item(key = "overdue_header") {
                Row(
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = UniMateIcons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.roadmap_overdue_title,
                            PersianDigits.formatNumber(state.overdueCourses.size, shellState.language)
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            items(state.overdueCourses, key = { "overdue_${it.code}" }) { course ->
                ObsidianGlassCard(
                    shape = MaterialTheme.shapes.medium,
                    accentBorder = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .testTag("roadmap_overdue_${course.code}")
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
                                text = course.displayName(shellState.language),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(
                                    R.string.roadmap_overdue_meta,
                                    PersianDigits.formatNumber(course.recommendedTerm, shellState.language),
                                    PersianDigits.formatNumber(course.units, shellState.language)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = stringResource(R.string.roadmap_overdue_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // Prerequisites section
        item {
            Row(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.roadmap_prereq_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(
                    onClick = { showAddPrereqDialog = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.roadmap_add_prereq))
                }
            }
        }

        if (summary.prerequisites.isEmpty()) {
            item {
                OutlinedCard(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.roadmap_prereq_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(summary.prerequisites, key = { it.rule.id }) { item ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (item.isMet) {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (item.isMet) Icons.Outlined.CheckCircle else Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = if (item.isMet) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.rule.courseName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(
                                    if (item.isMet) R.string.roadmap_prereq_met else R.string.roadmap_prereq_missing,
                                    item.rule.requiredCourseName
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.removePrerequisite(item.rule.id) }) {
                            Icon(
                                imageVector = UniMateIcons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Course category tagging
        if (state.courses.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.roadmap_assign_courses),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(top = 6.dp)
                )
            }
            items(state.courses, key = { "tag_${it.id}" }) { course ->
                val assigned = state.assignments[course.id] ?: DegreeCategory.SPECIALIZED
                OutlinedCard(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = course.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = stringResource(
                                    R.string.courses_units_label,
                                    PersianDigits.formatNumber(course.units, shellState.language)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DegreeCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = assigned == cat,
                                    onClick = { viewModel.setCourseCategory(course.id, cat) },
                                    label = { Text(stringResource(cat.labelRes())) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditTargetsDialog) {
        EditRoadmapTargetsDialog(
            current = state.targets,
            onDismiss = { showEditTargetsDialog = false },
            onSave = { g, b, c, s ->
                viewModel.saveTargets(g, b, c, s)
                showEditTargetsDialog = false
            },
            onPreset = { preset ->
                viewModel.applyPreset(preset)
                showEditTargetsDialog = false
            }
        )
    }

    if (showAddPrereqDialog) {
        AddPrerequisiteDialog(
            onDismiss = { showAddPrereqDialog = false },
            onSave = { course, req ->
                viewModel.addPrerequisite(course, req)
                showAddPrereqDialog = false
            }
        )
    }

    if (showMajorCatalogDialog) {
        MajorCatalogDialog(
            language = shellState.language,
            passingGrade = shellState.gradingRules.passingGrade,
            maxGrade = shellState.gradingRules.maxGrade,
            onDismiss = { showMajorCatalogDialog = false }
        )
    }

    val majorForMap = state.selectedMajor
    if (showCurriculumMapDialog && majorForMap != null) {
        CurriculumMapDialog(
            major = majorForMap,
            courses = state.courses,
            language = shellState.language,
            onDismiss = { showCurriculumMapDialog = false }
        )
    }

    if (showNextTermDialog) {
        NextTermPlannerDialog(
            language = shellState.language,
            onDismiss = { showNextTermDialog = false },
            onOpenMajorCatalog = { showMajorCatalogDialog = true }
        )
    }
}

private fun DegreeCategory.labelRes(): Int = when (this) {
    DegreeCategory.GENERAL -> R.string.roadmap_cat_general
    DegreeCategory.BASIC -> R.string.roadmap_cat_basic
    DegreeCategory.CORE -> R.string.roadmap_cat_core
    DegreeCategory.SPECIALIZED -> R.string.roadmap_cat_specialized
}

@Composable
private fun EditRoadmapTargetsDialog(
    current: DegreeRoadmapTargets,
    onDismiss: () -> Unit,
    onSave: (Int, Int, Int, Int) -> Unit,
    onPreset: (DegreeRoadmapTargets) -> Unit
) {
    var general by remember { mutableStateOf(current.generalUnits.toString()) }
    var basic by remember { mutableStateOf(current.basicUnits.toString()) }
    var core by remember { mutableStateOf(current.coreUnits.toString()) }
    var specialized by remember { mutableStateOf(current.specializedUnits.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.roadmap_edit_targets)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = false,
                        onClick = { onPreset(DegreeRoadmapTargets.IAU_ENGINEERING) },
                        label = { Text(stringResource(R.string.roadmap_preset_engineering)) }
                    )
                    FilterChip(
                        selected = false,
                        onClick = { onPreset(DegreeRoadmapTargets.HUMANITIES) },
                        label = { Text(stringResource(R.string.roadmap_preset_humanities)) }
                    )
                    FilterChip(
                        selected = false,
                        onClick = { onPreset(DegreeRoadmapTargets.BASIC_SCIENCES) },
                        label = { Text(stringResource(R.string.roadmap_preset_sciences)) }
                    )
                }
                OutlinedTextField(
                    value = general,
                    onValueChange = { general = it },
                    label = { Text(stringResource(R.string.roadmap_cat_general)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = basic,
                    onValueChange = { basic = it },
                    label = { Text(stringResource(R.string.roadmap_cat_basic)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = core,
                    onValueChange = { core = it },
                    label = { Text(stringResource(R.string.roadmap_cat_core)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = specialized,
                    onValueChange = { specialized = it },
                    label = { Text(stringResource(R.string.roadmap_cat_specialized)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    general.toIntOrNull() ?: current.generalUnits,
                    basic.toIntOrNull() ?: current.basicUnits,
                    core.toIntOrNull() ?: current.coreUnits,
                    specialized.toIntOrNull() ?: current.specializedUnits
                )
            }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun AddPrerequisiteDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var course by remember { mutableStateOf("") }
    var required by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.roadmap_add_prereq)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = course,
                    onValueChange = { course = it },
                    label = { Text(stringResource(R.string.roadmap_prereq_target_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = required,
                    onValueChange = { required = it },
                    label = { Text(stringResource(R.string.roadmap_prereq_required_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(course, required) },
                enabled = course.isNotBlank() && required.isNotBlank()
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
