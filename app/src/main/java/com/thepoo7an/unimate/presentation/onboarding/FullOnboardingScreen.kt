package com.thepoo7an.unimate.presentation.onboarding

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.data.preferences.DegreeLevel
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.planning.AcademicStanding
import com.thepoo7an.unimate.domain.planning.OnboardingAnalysis
import com.thepoo7an.unimate.domain.planning.OnboardingRecommendation
import com.thepoo7an.unimate.domain.planning.RecommendationKind
import com.thepoo7an.unimate.domain.planning.TermLoadLevel
import com.thepoo7an.unimate.domain.search.GlobalSearch
import com.thepoo7an.unimate.presentation.components.CircularProgressRing
import com.thepoo7an.unimate.presentation.components.ObsidianGlassCard
import com.thepoo7an.unimate.presentation.components.PersianLatticeBackdrop
import com.thepoo7an.unimate.presentation.components.TintedIconBadge
import com.thepoo7an.unimate.presentation.profile.labelRes
import com.thepoo7an.unimate.presentation.theme.UniMateIcons
import com.thepoo7an.unimate.presentation.util.PersianDigits

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullOnboardingScreen(
    state: FullOnboardingUiState,
    language: AppLanguage,
    maxGrade: Double,
    onFullNameChanged: (String) -> Unit,
    onUniversityChanged: (String) -> Unit,
    onDegreeLevelSelected: (DegreeLevel) -> Unit,
    onMajorQueryChanged: (String) -> Unit,
    onSelectCatalogMajor: (String) -> Unit,
    onSelectCustomMajor: () -> Unit,
    onCustomMajorNameChanged: (String) -> Unit,
    onGoToStep1: () -> Unit,
    onBackToStep0: () -> Unit,
    onBackToStep1: () -> Unit,
    onSelectTerm: (Int) -> Unit,
    onToggleCurrentCourse: (String) -> Unit,
    onTogglePriorCoursePassed: (String) -> Unit,
    onMarkAllPriorPassed: () -> Unit,
    onManualUnitsChanged: (Int) -> Unit,
    onManualPassedUnitsChanged: (String) -> Unit,
    onPriorGpaChanged: (String) -> Unit,
    onFinalTermChanged: (Boolean) -> Unit,
    onRunAnalysis: (Double) -> Unit,
    onFinish: (AppLanguage, Double) -> Unit,
    onScanRegistrationPhotos: (List<Uri>) -> Unit = {},
    onClearScannedRegistration: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = state.step > 0 && !state.isSaving) {
        if (state.step == 2) onBackToStep1() else onBackToStep0()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("full_onboarding_screen")
    ) {
        PersianLatticeBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top step header
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TintedIconBadge(
                        icon = UniMateIcons.Outlined.AutoAwesome,
                        tint = MaterialTheme.colorScheme.tertiary,
                        badgeSize = 44,
                        iconSize = 22
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.full_onboard_header_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(
                                R.string.full_onboard_step_counter,
                                PersianDigits.formatNumber(state.step + 1, language),
                                PersianDigits.formatNumber(3, language)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { (state.step + 1) / 3f },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.tertiary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedContent(
                targetState = state.step,
                transitionSpec = {
                    val forward = targetState > initialState
                    (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { if (forward) it / 4 else -it / 4 }) togetherWith
                        (fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { if (forward) -it / 4 else it / 4 })
                },
                label = "onboarding_step_transition",
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
            ) { currentStep ->
                when (currentStep) {
                    0 -> StepIdentityAndMajor(
                        state = state,
                        language = language,
                        onFullNameChanged = onFullNameChanged,
                        onUniversityChanged = onUniversityChanged,
                        onDegreeLevelSelected = onDegreeLevelSelected,
                        onMajorQueryChanged = onMajorQueryChanged,
                        onSelectCatalogMajor = onSelectCatalogMajor,
                        onSelectCustomMajor = onSelectCustomMajor,
                        onCustomMajorNameChanged = onCustomMajorNameChanged,
                        onNext = onGoToStep1
                    )
                    1 -> StepTermAndUnits(
                        state = state,
                        language = language,
                        onSelectTerm = onSelectTerm,
                        onToggleCurrentCourse = onToggleCurrentCourse,
                        onTogglePriorCoursePassed = onTogglePriorCoursePassed,
                        onMarkAllPriorPassed = onMarkAllPriorPassed,
                        onManualUnitsChanged = onManualUnitsChanged,
                        onManualPassedUnitsChanged = onManualPassedUnitsChanged,
                        onPriorGpaChanged = onPriorGpaChanged,
                        onFinalTermChanged = onFinalTermChanged,
                        onScanRegistrationPhotos = onScanRegistrationPhotos,
                        onClearScannedRegistration = onClearScannedRegistration,
                        onBack = onBackToStep0,
                        onAnalyze = { onRunAnalysis(maxGrade) }
                    )
                    else -> StepAnalysisResult(
                        state = state,
                        language = language,
                        onBack = onBackToStep1,
                        onEnterApp = { onFinish(language, maxGrade) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepIdentityAndMajor(
    state: FullOnboardingUiState,
    language: AppLanguage,
    onFullNameChanged: (String) -> Unit,
    onUniversityChanged: (String) -> Unit,
    onDegreeLevelSelected: (DegreeLevel) -> Unit,
    onMajorQueryChanged: (String) -> Unit,
    onSelectCatalogMajor: (String) -> Unit,
    onSelectCustomMajor: () -> Unit,
    onCustomMajorNameChanged: (String) -> Unit,
    onNext: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ObsidianGlassCard(
                accentBorder = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.full_onboard_step1_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.full_onboard_step1_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = state.fullName,
                        onValueChange = onFullNameChanged,
                        label = { Text(stringResource(R.string.full_onboard_name_required)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("full_onboard_input_name")
                    )
                    OutlinedTextField(
                        value = state.universityName,
                        onValueChange = onUniversityChanged,
                        label = { Text(stringResource(R.string.profile_field_university)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("full_onboard_input_university")
                    )
                    Text(
                        text = stringResource(R.string.profile_field_degree_level),
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DegreeLevel.entries.forEach { level ->
                            FilterChip(
                                selected = state.degreeLevel == level,
                                onClick = { onDegreeLevelSelected(level) },
                                label = { Text(stringResource(level.labelRes())) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("full_onboard_degree_${level.storageKey.lowercase()}")
                            )
                        }
                    }
                }
            }

            ObsidianGlassCard(
                accentBorder = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.full_onboard_major_required),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = state.majorQuery,
                        onValueChange = onMajorQueryChanged,
                        placeholder = { Text(stringResource(R.string.catalog_search_major_hint)) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("full_onboard_major_search")
                    )
                    val q = GlobalSearch.normalize(state.majorQuery)
                    val filteredMajors = if (q.isBlank()) {
                        state.majors
                    } else {
                        state.majors.filter {
                            GlobalSearch.normalize(it.nameFa).contains(q) ||
                                GlobalSearch.normalize(it.nameEn).contains(q)
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filteredMajors.forEach { major ->
                            val selected = !state.isCustomMajor && state.selectedMajorId == major.id
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectCatalogMajor(major.id) },
                                label = {
                                    Text(
                                        text = major.displayName(language),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("full_onboard_major_${major.id}")
                            )
                        }
                        FilterChip(
                            selected = state.isCustomMajor,
                            onClick = onSelectCustomMajor,
                            label = { Text(stringResource(R.string.profile_major_other)) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("full_onboard_major_other")
                        )
                    }
                    if (state.isCustomMajor) {
                        OutlinedTextField(
                            value = state.customMajorName,
                            onValueChange = onCustomMajorNameChanged,
                            label = { Text(stringResource(R.string.profile_field_custom_major)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("full_onboard_input_custom_major")
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!state.canProceedFromStep0) {
                Text(
                    text = stringResource(R.string.full_onboard_step1_required_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
            Button(
                onClick = onNext,
                enabled = state.canProceedFromStep0,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("full_onboard_step1_next")
            ) {
                Text(stringResource(R.string.full_onboard_continue))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepTermAndUnits(
    state: FullOnboardingUiState,
    language: AppLanguage,
    onSelectTerm: (Int) -> Unit,
    onToggleCurrentCourse: (String) -> Unit,
    onTogglePriorCoursePassed: (String) -> Unit,
    onMarkAllPriorPassed: () -> Unit,
    onManualUnitsChanged: (Int) -> Unit,
    onManualPassedUnitsChanged: (String) -> Unit,
    onPriorGpaChanged: (String) -> Unit,
    onFinalTermChanged: (Boolean) -> Unit,
    onScanRegistrationPhotos: (List<Uri>) -> Unit,
    onClearScannedRegistration: () -> Unit,
    onBack: () -> Unit,
    onAnalyze: () -> Unit
) {
    val major = state.selectedMajor
    var showAllCatalogTerms by remember(major?.id, state.selectedTerm) { mutableStateOf(false) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 3)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onScanRegistrationPhotos(uris)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ObsidianGlassCard(
                accentBorder = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
                    .testTag("full_onboard_photo_scan_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TintedIconBadge(
                            icon = UniMateIcons.Outlined.PhotoLibrary,
                            tint = MaterialTheme.colorScheme.tertiary,
                            badgeSize = 40,
                            iconSize = 20
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.onboard_scan_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.onboard_scan_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (state.isScanningPhoto) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = stringResource(R.string.onboard_scan_loading),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        FilledTonalButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("full_onboard_scan_button")
                        ) {
                            Icon(
                                imageVector = UniMateIcons.Outlined.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = stringResource(
                                    if (state.hasScannedData) R.string.onboard_scan_replace_cta
                                    else R.string.onboard_scan_cta
                                )
                            )
                        }
                    }

                    if (state.photoScanTimeout || state.photoScanEmpty || state.photoScanError != null) {
                        val errText = when {
                            state.photoScanTimeout -> stringResource(R.string.photo_import_error_timeout)
                            state.photoScanEmpty -> stringResource(R.string.photo_import_error_empty)
                            else -> stringResource(
                                R.string.photo_import_error_generic,
                                state.photoScanError.orEmpty()
                            )
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = errText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (state.hasScannedData) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("full_onboard_scanned_summary")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.onboard_scan_success_summary,
                                            PersianDigits.formatNumber(state.scannedTotalCourseCount, language),
                                            PersianDigits.formatNumber(state.scannedSessions.size, language),
                                            PersianDigits.formatNumber(state.scannedExams.size, language)
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = onClearScannedRegistration,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("full_onboard_scan_clear")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.onboard_scan_clear_cd),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (state.scannedCourses.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        state.scannedCourses.take(6).forEach { dto ->
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.surface
                                            ) {
                                                Text(
                                                    text = "${PersianDigits.format(dto.name, language)} (${PersianDigits.formatNumber(dto.units, language)})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        if (state.scannedCourses.size > 6) {
                                            Text(
                                                text = "+${PersianDigits.formatNumber(state.scannedCourses.size - 6, language)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            ObsidianGlassCard(
                accentBorder = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.full_onboard_step2_term_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..10).forEach { term ->
                            FilterChip(
                                selected = state.selectedTerm == term,
                                onClick = { onSelectTerm(term) },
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
                                    .testTag("full_onboard_term_$term")
                            )
                        }
                    }

                    if (state.selectedTerm >= 2) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = state.priorGpaInput,
                                onValueChange = onPriorGpaChanged,
                                label = { Text(stringResource(R.string.full_onboard_prior_gpa)) },
                                placeholder = { Text(PersianDigits.format("16.5", language)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("full_onboard_prior_gpa")
                            )
                            if (major == null) {
                                OutlinedTextField(
                                    value = state.manualPassedUnitsInput,
                                    onValueChange = onManualPassedUnitsChanged,
                                    label = { Text(stringResource(R.string.full_onboard_passed_units)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("full_onboard_passed_units")
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.planner_final_term_toggle),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = state.isFinalTerm,
                                onCheckedChange = onFinalTermChanged,
                                modifier = Modifier.testTag("full_onboard_final_term_switch")
                            )
                        }
                    }
                }
            }

            if (major != null) {
                ObsidianGlassCard(
                    accentBorder = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.full_onboard_pick_courses_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.full_onboard_units_badge,
                                        PersianDigits.formatNumber(state.currentTermUnits, language)
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        val coursesToShow = if (showAllCatalogTerms) {
                            major.courses.sortedWith(compareBy({ it.recommendedTerm }, { it.code }))
                        } else {
                            major.courses.filter { it.recommendedTerm == state.selectedTerm }
                                .ifEmpty { major.courses.take(8) }
                        }

                        coursesToShow.forEach { course ->
                            val isSelected = course.code in state.selectedCurrentCourseCodes
                            val isPrior = course.recommendedTerm < state.selectedTerm
                            val isMarkedPassed = course.code in state.markedPassedCourseCodes
                            Surface(
                                onClick = {
                                    if (isPrior && showAllCatalogTerms && !isSelected) {
                                        onTogglePriorCoursePassed(course.code)
                                    } else {
                                        onToggleCurrentCourse(course.code)
                                    }
                                },
                                shape = MaterialTheme.shapes.medium,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                    isMarkedPassed -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("full_onboard_course_${course.code}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(
                                        checked = isSelected || isMarkedPassed,
                                        onCheckedChange = null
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
                                            text = "${PersianDigits.formatNumber(course.units, language)} ${stringResource(R.string.course_units_suffix)} • ${stringResource(R.string.catalog_term_chip, PersianDigits.formatNumber(course.recommendedTerm, language))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isMarkedPassed) {
                                        Text(
                                            text = stringResource(R.string.full_onboard_passed_tag),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { showAllCatalogTerms = !showAllCatalogTerms },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    stringResource(
                                        if (showAllCatalogTerms) R.string.full_onboard_show_this_term_only
                                        else R.string.full_onboard_show_all_courses
                                    )
                                )
                            }
                            if (state.selectedTerm >= 2) {
                                TextButton(
                                    onClick = onMarkAllPriorPassed,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("full_onboard_mark_prior_passed")
                                ) {
                                    Text(stringResource(R.string.full_onboard_mark_prior_passed))
                                }
                            }
                        }
                    }
                }
            } else {
                ObsidianGlassCard(
                    accentBorder = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.full_onboard_manual_units_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onManualUnitsChanged(-1) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("full_onboard_units_minus")
                            ) {
                                Text("−", style = MaterialTheme.typography.titleLarge)
                            }
                            Text(
                                text = stringResource(
                                    R.string.full_onboard_units_badge,
                                    PersianDigits.formatNumber(state.manualCurrentUnits, language)
                                ),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedButton(
                                onClick = { onManualUnitsChanged(1) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("full_onboard_units_plus")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(stringResource(R.string.onboarding_back))
            }
            Button(
                onClick = onAnalyze,
                enabled = state.canProceedFromStep1,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("full_onboard_analyze_button")
            ) {
                Text(stringResource(R.string.full_onboard_analyze_cta))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepAnalysisResult(
    state: FullOnboardingUiState,
    language: AppLanguage,
    onBack: () -> Unit,
    onEnterApp: () -> Unit
) {
    val analysis = state.analysis
    if (state.isAnalyzing || analysis == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            ObsidianGlassCard(
                accentBorder = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = stringResource(R.string.full_onboard_analyzing_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.full_onboard_analyzing_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    val firstName = state.fullName.trim().substringBefore(" ")
    val pct = (analysis.progressFraction * 100f).toInt().coerceIn(0, 100)
    val loadLabelRes = when (analysis.loadLevel) {
        TermLoadLevel.LIGHT -> R.string.full_onboard_load_light
        TermLoadLevel.BALANCED -> R.string.full_onboard_load_balanced
        TermLoadLevel.HEAVY -> R.string.full_onboard_load_heavy
        TermLoadLevel.INTENSE -> R.string.full_onboard_load_intense
    }
    val standingLabelRes = when (analysis.standing) {
        AcademicStanding.PROBATION -> R.string.planner_standing_probation
        AcademicStanding.REGULAR -> R.string.planner_standing_regular
        AcademicStanding.HONOR_ROLL -> R.string.planner_standing_honor
        AcademicStanding.FINAL_TERM -> R.string.planner_standing_final
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ObsidianGlassCard(
                accentBorder = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.full_onboard_result_title, firstName),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(standingLabelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(
                                R.string.full_onboard_result_subtitle,
                                PersianDigits.formatNumber(analysis.currentTermUnits, language),
                                PersianDigits.formatNumber(analysis.creditCeiling, language)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    CircularProgressRing(
                        progress = analysis.progressFraction,
                        centerValue = "${PersianDigits.formatNumber(pct, language)}٪",
                        centerLabel = stringResource(R.string.full_onboard_degree_label),
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        ringSize = 86.dp,
                        strokeWidth = 8.dp
                    )
                }
            }

            // 3 compact KPI tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnalysisKpiTile(
                    label = stringResource(R.string.full_onboard_kpi_load),
                    value = stringResource(loadLabelRes),
                    modifier = Modifier.weight(1f)
                )
                AnalysisKpiTile(
                    label = stringResource(R.string.full_onboard_kpi_focus),
                    value = stringResource(
                        R.string.full_onboard_kpi_pomodoro_val,
                        PersianDigits.formatNumber(analysis.dailyPomodoros, language)
                    ),
                    modifier = Modifier.weight(1f)
                )
                AnalysisKpiTile(
                    label = stringResource(R.string.full_onboard_kpi_eta),
                    value = stringResource(
                        R.string.full_onboard_kpi_terms_val,
                        PersianDigits.formatNumber(analysis.estimatedSemestersLeft, language)
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = stringResource(R.string.full_onboard_recommendations_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )

            analysis.recommendations.forEach { rec ->
                RecommendationCard(rec = rec, language = language)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onBack,
                enabled = !state.isSaving,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(stringResource(R.string.onboarding_back))
            }
            Button(
                onClick = onEnterApp,
                enabled = !state.isSaving,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("full_onboard_enter_app")
            ) {
                Text(
                    stringResource(
                        if (state.isSaving) R.string.full_onboard_saving
                        else R.string.full_onboard_enter_cta
                    )
                )
            }
        }
    }
}

@Composable
private fun AnalysisKpiTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecommendationCard(
    rec: OnboardingRecommendation,
    language: AppLanguage
) {
    val text = when (rec.kind) {
        RecommendationKind.OVER_CREDIT_LIMIT -> stringResource(
            R.string.full_onboard_rec_over_limit,
            PersianDigits.formatNumber(rec.primaryValue, language),
            PersianDigits.formatNumber(rec.secondaryValue, language)
        )
        RecommendationKind.HEAVY_CORE_LOAD -> stringResource(
            R.string.full_onboard_rec_heavy_core,
            PersianDigits.formatNumber(rec.primaryValue, language)
        )
        RecommendationKind.OVERDUE_COURSES -> stringResource(
            R.string.full_onboard_rec_overdue,
            PersianDigits.formatNumber(rec.primaryValue, language)
        )
        RecommendationKind.DAILY_FOCUS_PLAN -> stringResource(
            R.string.full_onboard_rec_focus,
            PersianDigits.formatNumber(rec.primaryValue, language)
        )
        RecommendationKind.STUDY_HOURS_PACE -> stringResource(
            R.string.full_onboard_rec_study_hours,
            PersianDigits.formatNumber(rec.primaryValue, language)
        )
        RecommendationKind.GRADUATION_TIMELINE -> stringResource(
            R.string.full_onboard_rec_graduation,
            PersianDigits.formatNumber(rec.primaryValue, language),
            PersianDigits.formatNumber(rec.secondaryValue, language)
        )
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (rec.isWarning) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            1.dp,
            if (rec.isWarning) MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (rec.isWarning) UniMateIcons.Outlined.WarningAmber else Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = if (rec.isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
