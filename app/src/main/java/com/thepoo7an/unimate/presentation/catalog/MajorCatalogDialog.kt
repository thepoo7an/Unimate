package com.thepoo7an.unimate.presentation.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.remember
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
import com.thepoo7an.unimate.domain.model.CourseStatus
import com.thepoo7an.unimate.domain.model.CourseType
import com.thepoo7an.unimate.domain.planning.DegreeCategory
import com.thepoo7an.unimate.domain.planning.MajorCatalogCourse
import com.thepoo7an.unimate.domain.planning.MajorCatalogHelper
import com.thepoo7an.unimate.domain.planning.MajorGroup
import com.thepoo7an.unimate.domain.planning.ResolvedMajorChart
import com.thepoo7an.unimate.domain.search.GlobalSearch
import com.thepoo7an.unimate.presentation.components.TintedIconBadge
import com.thepoo7an.unimate.presentation.util.PersianDigits
import com.thepoo7an.unimate.presentation.theme.UniMateIcons

@Composable
fun MajorCatalogDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    targetSemesterId: String? = null,
    targetSemesterTitle: String? = null,
    passingGrade: Double = 10.0,
    maxGrade: Double = 20.0,
    viewModel: MajorCatalogViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val resolvedSemesterId = targetSemesterId ?: state.activeSemester?.id
    val resolvedSemesterTitle = targetSemesterTitle ?: state.activeSemester?.title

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
                .widthIn(max = 680.dp)
                .heightIn(min = 420.dp, max = 760.dp)
                .testTag("major_catalog_dialog")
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
                        icon = UniMateIcons.Outlined.School,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                if (state.isPickingMajor) R.string.catalog_pick_major_title
                                else R.string.catalog_courses_title
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (state.isPickingMajor) {
                                stringResource(R.string.catalog_pick_major_subtitle)
                            } else {
                                state.activeMajor?.displayName(language).orEmpty()
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("major_catalog_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_cancel)
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                // Feedback banner
                state.feedback?.let { feedback ->
                    CatalogFeedbackBanner(
                        feedback = feedback,
                        language = language,
                        onDismiss = viewModel::clearFeedback
                    )
                }

                if (state.isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (state.isPickingMajor || state.activeMajor == null) {
                    MajorPickerContent(
                        majors = state.majors,
                        savedMajorId = state.savedMajorId,
                        groupFilter = state.majorGroupFilter,
                        query = state.majorQuery,
                        language = language,
                        onGroupChange = viewModel::setMajorGroupFilter,
                        onQueryChange = viewModel::setMajorQuery,
                        onSelectMajor = viewModel::selectMajor,
                        modifier = Modifier.weight(1f)
                    )
                } else if (state.isPastTermsWizardOpen && state.activeMajor != null) {
                    PastTermsWizardContent(
                        major = state.activeMajor!!,
                        language = language,
                        currentTerm = state.wizardCurrentTerm,
                        mode = state.wizardMode,
                        checkedCodes = state.wizardCheckedCodes,
                        gradeInputs = state.wizardGradeInputs,
                        priorGpaInput = state.wizardPriorGpaInput,
                        existingNormalizedNames = state.existingNormalizedCourseNames,
                        isBusy = state.isBusy,
                        onBack = viewModel::closePastTermsWizard,
                        onCurrentTermChange = viewModel::setWizardCurrentTerm,
                        onModeChange = viewModel::setWizardMode,
                        onToggleCourse = viewModel::toggleWizardCourse,
                        onGradeChange = viewModel::setWizardGradeInput,
                        onPriorGpaChange = viewModel::setWizardPriorGpaInput,
                        onConfirmImport = {
                            viewModel.importPastTerms(
                                language = language,
                                passingGrade = passingGrade,
                                maxGrade = maxGrade
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    val activeMajor = state.activeMajor!!
                    MajorCoursesContent(
                        major = activeMajor,
                        language = language,
                        courseQuery = state.courseQuery,
                        termFilter = state.termFilter,
                        selectedCodes = state.selectedCourseCodes,
                        existingNormalizedNames = state.existingNormalizedCourseNames,
                        targetSemesterTitle = resolvedSemesterTitle,
                        hasTargetSemester = resolvedSemesterId != null,
                        isBusy = state.isBusy,
                        onChangeMajor = viewModel::openMajorPicker,
                        onOpenPastTermsWizard = viewModel::openPastTermsWizard,
                        onApplyToRoadmap = { viewModel.applyMajorToRoadmap(language) },
                        onQueryChange = viewModel::setCourseQuery,
                        onTermFilterChange = viewModel::setTermFilter,
                        onToggleCourse = viewModel::toggleCourseSelection,
                        onSelectAllVisible = { visible ->
                            viewModel.selectAllVisible(visible, state.existingNormalizedCourseNames)
                        },
                        onClearSelection = viewModel::clearSelection,
                        onImportSelected = { status ->
                            viewModel.importSelectedCourses(
                                status = status,
                                language = language,
                                overrideSemesterId = resolvedSemesterId
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogFeedbackBanner(
    feedback: CatalogFeedback,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val (bg, fg, icon, text) = when (feedback) {
        is CatalogFeedback.RoadmapApplied -> Tuple4(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Outlined.CheckCircle,
            stringResource(
                R.string.catalog_feedback_roadmap_applied,
                feedback.majorName,
                PersianDigits.formatNumber(feedback.prereqCount, language)
            )
        )
        is CatalogFeedback.CoursesImported -> Tuple4(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            UniMateIcons.Outlined.DoneAll,
            stringResource(
                R.string.catalog_feedback_courses_imported,
                PersianDigits.formatNumber(feedback.count, language),
                PersianDigits.formatNumber(feedback.skipped, language)
            )
        )
        is CatalogFeedback.PastTermsImported -> Tuple4(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            UniMateIcons.Outlined.HistoryEdu,
            stringResource(
                R.string.wizard_feedback_imported,
                PersianDigits.formatNumber(feedback.count, language),
                PersianDigits.formatNumber(feedback.termsCreated, language),
                PersianDigits.formatNumber(feedback.overdueCount, language)
            )
        )
        CatalogFeedback.NoActiveSemester -> Tuple4(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            UniMateIcons.Outlined.WarningAmber,
            stringResource(R.string.catalog_feedback_no_semester)
        )
    }

    Surface(
        color = bg,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = fg,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.action_cancel),
                    tint = fg,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private data class Tuple4<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun MajorPickerContent(
    majors: List<ResolvedMajorChart>,
    savedMajorId: String?,
    groupFilter: MajorGroup?,
    query: String,
    language: AppLanguage,
    onGroupChange: (MajorGroup?) -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectMajor: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredMajors = remember(majors, groupFilter, query) {
        val needle = GlobalSearch.normalize(query)
        majors.filter { major ->
            val matchesGroup = groupFilter == null || major.group == groupFilter
            val matchesQuery = needle.isEmpty() ||
                GlobalSearch.normalize(major.nameFa).contains(needle) ||
                GlobalSearch.normalize(major.nameEn).contains(needle)
            matchesGroup && matchesQuery
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            placeholder = { Text(stringResource(R.string.catalog_search_major_hint)) },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                .testTag("major_catalog_search_input")
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = groupFilter == null,
                    onClick = { onGroupChange(null) },
                    label = { Text(stringResource(R.string.courses_filter_all)) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
            items(MajorGroup.entries) { group ->
                FilterChip(
                    selected = groupFilter == group,
                    onClick = { onGroupChange(group) },
                    label = { Text(stringResource(group.labelRes())) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filteredMajors, key = { it.id }) { major ->
                val isSaved = major.id == savedMajorId
                OutlinedCard(
                    onClick = { onSelectMajor(major.id) },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = if (isSaved) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSaved) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("major_item_${major.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TintedIconBadge(
                            icon = UniMateIcons.AutoMirrored.Outlined.MenuBook,
                            tint = when (major.group) {
                                MajorGroup.ENGINEERING -> MaterialTheme.colorScheme.primary
                                MajorGroup.HUMANITIES -> MaterialTheme.colorScheme.secondary
                                MajorGroup.BASIC_SCIENCES -> MaterialTheme.colorScheme.tertiary
                            }
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = major.displayName(language),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(
                                    R.string.catalog_major_meta,
                                    stringResource(major.group.labelRes()),
                                    PersianDigits.formatNumber(major.courses.size, language),
                                    PersianDigits.formatNumber(major.targets.totalUnits, language)
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSaved) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = stringResource(R.string.catalog_major_current_badge),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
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
private fun MajorCoursesContent(
    major: ResolvedMajorChart,
    language: AppLanguage,
    courseQuery: String,
    termFilter: Int?,
    selectedCodes: Set<String>,
    existingNormalizedNames: Set<String>,
    targetSemesterTitle: String?,
    hasTargetSemester: Boolean,
    isBusy: Boolean,
    onChangeMajor: () -> Unit,
    onOpenPastTermsWizard: () -> Unit,
    onApplyToRoadmap: () -> Unit,
    onQueryChange: (String) -> Unit,
    onTermFilterChange: (Int?) -> Unit,
    onToggleCourse: (String) -> Unit,
    onSelectAllVisible: (List<MajorCatalogCourse>) -> Unit,
    onClearSelection: () -> Unit,
    onImportSelected: (CourseStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleCourses = remember(major, courseQuery, termFilter) {
        val needle = GlobalSearch.normalize(courseQuery)
        major.courses.filter { course ->
            val matchesTerm = termFilter == null || course.recommendedTerm == termFilter
            val matchesQuery = needle.isEmpty() ||
                GlobalSearch.normalize(course.nameFa).contains(needle) ||
                GlobalSearch.normalize(course.nameEn).contains(needle) ||
                GlobalSearch.normalize(course.code).contains(needle)
            matchesTerm && matchesQuery
        }
    }

    val availableTerms = remember(major) {
        major.courses.map { it.recommendedTerm }.distinct().sorted()
    }

    val selectedUnits = remember(major, selectedCodes) {
        major.courses.filter { it.code in selectedCodes }.sumOf { it.units }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Major action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onChangeMajor,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("major_catalog_change_button")
            ) {
                Icon(UniMateIcons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text(stringResource(R.string.catalog_change_major), maxLines = 1)
            }
            OutlinedButton(
                onClick = onApplyToRoadmap,
                enabled = !isBusy,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("major_catalog_apply_roadmap_button")
            ) {
                Icon(UniMateIcons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = stringResource(R.string.catalog_apply_roadmap),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Upper-year quick onboarding CTA
        Surface(
            onClick = onOpenPastTermsWizard,
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.48f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.38f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                .minimumInteractiveComponentSize()
                .testTag("major_catalog_open_wizard_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = UniMateIcons.Outlined.HistoryEdu,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.wizard_entry_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = stringResource(R.string.wizard_entry_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Course search
        OutlinedTextField(
            value = courseQuery,
            onValueChange = onQueryChange,
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            placeholder = { Text(stringResource(R.string.catalog_search_course_hint)) },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("major_catalog_course_search")
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Term filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                FilterChip(
                    selected = termFilter == null,
                    onClick = { onTermFilterChange(null) },
                    label = { Text(stringResource(R.string.courses_filter_all)) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }
            items(availableTerms) { term ->
                FilterChip(
                    selected = termFilter == term,
                    onClick = { onTermFilterChange(term) },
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
                        .testTag("catalog_term_chip_$term")
                )
            }
        }

        // Quick selection controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = { onSelectAllVisible(visibleCourses) },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(stringResource(R.string.catalog_select_visible))
            }
            if (selectedCodes.isNotEmpty()) {
                Text(
                    text = stringResource(
                        R.string.catalog_selected_summary,
                        PersianDigits.formatNumber(selectedCodes.size, language),
                        PersianDigits.formatNumber(selectedUnits, language)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(
                    onClick = onClearSelection,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(stringResource(R.string.catalog_clear_selection))
                }
            }
        }

        // Course checklist
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(visibleCourses, key = { it.code }) { course ->
                val isAlreadyAdded = MajorCatalogHelper.isAlreadyAdded(course, existingNormalizedNames)
                val isChecked = course.code in selectedCodes
                val prereqNames = major.prerequisiteNames(course, language)

                OutlinedCard(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.outlinedCardColors(
                        containerColor = when {
                            isAlreadyAdded -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
                            isChecked -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        }
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isChecked) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isAlreadyAdded) { onToggleCourse(course.code) }
                        .testTag("catalog_course_${course.code}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked || isAlreadyAdded,
                            onCheckedChange = if (isAlreadyAdded) null else ({ onToggleCourse(course.code) }),
                            enabled = !isAlreadyAdded,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = course.displayName(language),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isAlreadyAdded) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MiniPill(
                                    text = stringResource(
                                        R.string.courses_units_label,
                                        PersianDigits.formatNumber(course.units, language)
                                    )
                                )
                                MiniPill(
                                    text = stringResource(course.category.labelRes()),
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                MiniPill(
                                    text = stringResource(
                                        R.string.catalog_term_chip,
                                        PersianDigits.formatNumber(course.recommendedTerm, language)
                                    )
                                )
                                if (course.type == CourseType.PRACTICAL) {
                                    MiniPill(text = stringResource(R.string.course_type_practical))
                                }
                                if (isAlreadyAdded) {
                                    MiniPill(
                                        text = stringResource(R.string.catalog_already_added),
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                            if (prereqNames.isNotEmpty()) {
                                Text(
                                    text = stringResource(
                                        R.string.catalog_prereq_line,
                                        prereqNames.joinToString("، ")
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sticky bottom batch-import bar
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (hasTargetSemester && !targetSemesterTitle.isNullOrBlank()) {
                    stringResource(
                        R.string.catalog_target_semester,
                        PersianDigits.format(targetSemesterTitle, language)
                    )
                } else {
                    stringResource(R.string.catalog_feedback_no_semester)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (hasTargetSemester) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onImportSelected(CourseStatus.PASSED) },
                    enabled = selectedCodes.isNotEmpty() && hasTargetSemester && !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("major_catalog_import_passed_button")
                ) {
                    Text(
                        text = stringResource(R.string.catalog_add_as_passed),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = { onImportSelected(CourseStatus.IN_PROGRESS) },
                    enabled = selectedCodes.isNotEmpty() && hasTargetSemester && !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("major_catalog_import_current_button")
                ) {
                    Icon(UniMateIcons.Outlined.LibraryAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.catalog_add_to_term),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPill(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

private fun MajorGroup.labelRes(): Int = when (this) {
    MajorGroup.ENGINEERING -> R.string.roadmap_preset_engineering
    MajorGroup.HUMANITIES -> R.string.roadmap_preset_humanities
    MajorGroup.BASIC_SCIENCES -> R.string.roadmap_preset_sciences
}

private fun DegreeCategory.labelRes(): Int = when (this) {
    DegreeCategory.GENERAL -> R.string.roadmap_cat_general
    DegreeCategory.BASIC -> R.string.roadmap_cat_basic
    DegreeCategory.CORE -> R.string.roadmap_cat_core
    DegreeCategory.SPECIALIZED -> R.string.roadmap_cat_specialized
}
