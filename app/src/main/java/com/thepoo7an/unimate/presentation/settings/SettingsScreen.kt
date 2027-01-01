package com.thepoo7an.unimate.presentation.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import android.app.NotificationManager
import android.content.Context
import android.provider.Settings
import androidx.compose.material3.Switch
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.thepoo7an.unimate.presentation.profile.StudentProfileCard
import com.thepoo7an.unimate.presentation.profile.StudentProfileEditDialog
import com.thepoo7an.unimate.presentation.profile.StudentProfileViewModel
import com.thepoo7an.unimate.presentation.share.ScheduleShareDialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.domain.model.AppLanguage
import com.thepoo7an.unimate.domain.model.BackupError
import com.thepoo7an.unimate.domain.model.CalendarType
import com.thepoo7an.unimate.domain.model.RepeatedCoursePolicy
import com.thepoo7an.unimate.domain.model.ThemeMode
import com.thepoo7an.unimate.domain.usecase.GradingRuleValidationError
import com.thepoo7an.unimate.presentation.components.LocalScaffoldContentPadding
import com.thepoo7an.unimate.presentation.components.TintedIconBadge
import com.thepoo7an.unimate.presentation.navigation.AppShellUiState
import com.thepoo7an.unimate.presentation.util.JalaliDateFormatter
import com.thepoo7an.unimate.presentation.util.PersianDigits
import java.time.LocalDate
import com.thepoo7an.unimate.presentation.theme.UniMateIcons

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun SettingsScreen(
    shellState: AppShellUiState.Ready,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectCalendarType: (CalendarType) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    scrollToBackup: Boolean = false,
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val profileViewModel: StudentProfileViewModel = hiltViewModel()
    val profileState by profileViewModel.uiState.collectAsStateWithLifecycle()
    var showProfileDialog by remember { mutableStateOf(false) }
    val rulesState by settingsViewModel.rulesState.collectAsStateWithLifecycle()
    val backupState by settingsViewModel.backupState.collectAsStateWithLifecycle()
    val crashReportState by settingsViewModel.crashReportState.collectAsStateWithLifecycle()
    val automationState by settingsViewModel.automationState.collectAsStateWithLifecycle()
    val updateState by settingsViewModel.updateState.collectAsStateWithLifecycle()
    val updatePrefs by settingsViewModel.updatePrefs.collectAsStateWithLifecycle()
    val installNoticeRes by settingsViewModel.installNoticeRes.collectAsStateWithLifecycle()
    val backupBringIntoViewRequester = remember { BringIntoViewRequester() }
    var showQrShareDialog by remember { mutableStateOf(false) }

    val notificationManager = remember(context) {
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    }
    var hasDndAccess by remember {
        mutableStateOf(notificationManager?.isNotificationPolicyAccessGranted == true)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, notificationManager) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasDndAccess = notificationManager?.isNotificationPolicyAccessGranted == true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (showQrShareDialog) {
        ScheduleShareDialog(
            language = shellState.language,
            onDismiss = { showQrShareDialog = false }
        )
    }

    if (showProfileDialog) {
        StudentProfileEditDialog(
            initialProfile = profileState.profile,
            majors = profileState.majors,
            language = shellState.language,
            isSaving = profileState.isSaving,
            onDismiss = { showProfileDialog = false },
            onSave = { fullName, universityName, studentId, entryYear, degreeLevel, majorId, customMajor, currentTerm ->
                profileViewModel.saveProfile(
                    fullName = fullName,
                    universityName = universityName,
                    studentId = studentId,
                    entryYear = entryYear,
                    degreeLevel = degreeLevel,
                    selectedMajorId = majorId,
                    customMajorName = customMajor,
                    currentTerm = currentTerm,
                    language = shellState.language,
                    onSaved = { showProfileDialog = false }
                )
            }
        )
    }

    LaunchedEffect(scrollToBackup) {
        if (scrollToBackup) {
            backupBringIntoViewRequester.bringIntoView()
        }
    }

    LaunchedEffect(Unit) {
        settingsViewModel.refreshCrashReports()
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            settingsViewModel.exportBackupToUri(uri.toString())
        }
    }

    val calendarExportViewModel: CalendarExportViewModel = hiltViewModel()
    val calendarExportState by calendarExportViewModel.state.collectAsStateWithLifecycle()
    val calendarExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/calendar")
    ) { uri ->
        if (uri != null) {
            calendarExportViewModel.export(uri.toString())
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            settingsViewModel.inspectBackupFromUri(uri.toString())
        }
    }

    val scaffoldPadding = LocalScaffoldContentPadding.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = scaffoldPadding.calculateTopPadding())
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 12.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StudentProfileCard(
            profileState = profileState,
            language = shellState.language,
            onEditClick = { showProfileDialog = true }
        )

        OutlinedCard(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TintedIconBadge(
                        icon = UniMateIcons.Outlined.Palette,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.settings_section_appearance),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = stringResource(R.string.settings_language_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = shellState.language == AppLanguage.PERSIAN,
                        onClick = { onSelectLanguage(AppLanguage.PERSIAN) },
                        label = { Text(stringResource(R.string.settings_language_fa)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_lang_fa")
                    )
                    FilterChip(
                        selected = shellState.language == AppLanguage.ENGLISH,
                        onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                        label = { Text(stringResource(R.string.settings_language_en)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_lang_en")
                    )
                }

                Text(
                    text = stringResource(R.string.settings_calendar_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = shellState.calendarType == CalendarType.JALALI,
                        onClick = { onSelectCalendarType(CalendarType.JALALI) },
                        label = { Text(stringResource(R.string.settings_calendar_jalali)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_calendar_jalali")
                    )
                    FilterChip(
                        selected = shellState.calendarType == CalendarType.GREGORIAN,
                        onClick = { onSelectCalendarType(CalendarType.GREGORIAN) },
                        label = { Text(stringResource(R.string.settings_calendar_gregorian)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_calendar_gregorian")
                    )
                }

                Text(
                    text = stringResource(R.string.settings_theme_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = shellState.themeMode == ThemeMode.SYSTEM,
                        onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
                        label = { Text(stringResource(R.string.settings_theme_system)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_theme_system")
                    )
                    FilterChip(
                        selected = shellState.themeMode == ThemeMode.DARK,
                        onClick = { onSelectThemeMode(ThemeMode.DARK) },
                        label = { Text(stringResource(R.string.settings_theme_dark)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_theme_dark")
                    )
                    FilterChip(
                        selected = shellState.themeMode == ThemeMode.LIGHT,
                        onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                        label = { Text(stringResource(R.string.settings_theme_light)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_theme_light")
                    )
                }
            }
        }

        // Smart Class Notifications, Auto-DND & Offline QR Share
        OutlinedCard(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .testTag("settings_automation_card")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TintedIconBadge(
                        icon = UniMateIcons.Outlined.NotificationsActive,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = stringResource(R.string.settings_section_automation),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(R.string.settings_class_reminders_title),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = stringResource(R.string.settings_class_reminders_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = automationState.classRemindersEnabled,
                        onCheckedChange = settingsViewModel::setClassRemindersEnabled,
                        modifier = Modifier.testTag("settings_class_reminders_switch")
                    )
                }

                if (automationState.classRemindersEnabled) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 10, 15, 30).forEach { mins ->
                            FilterChip(
                                selected = automationState.classReminderMinutesBefore == mins,
                                onClick = { settingsViewModel.setClassReminderMinutesBefore(mins) },
                                label = {
                                    Text(
                                        stringResource(
                                            R.string.settings_class_lead_minutes,
                                            PersianDigits.formatNumber(mins, shellState.language)
                                        )
                                    )
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(R.string.settings_auto_dnd_title),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = stringResource(R.string.settings_auto_dnd_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = automationState.autoDndEnabled,
                        onCheckedChange = settingsViewModel::setAutoDndEnabled,
                        modifier = Modifier.testTag("settings_auto_dnd_switch")
                    )
                }

                if (automationState.autoDndEnabled && !hasDndAccess) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("settings_grant_dnd_button")
                    ) {
                        Icon(
                            imageVector = UniMateIcons.Outlined.DoNotDisturbOn,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_auto_dnd_grant_access),
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showQrShareDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("settings_qr_share_button")
                ) {
                    Icon(
                        imageVector = UniMateIcons.Outlined.QrCode2,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.qr_share_title),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TintedIconBadge(
                        icon = UniMateIcons.Outlined.Tune,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = stringResource(R.string.settings_section_rules),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = stringResource(R.string.settings_rules_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = rulesState.passingGradeInput,
                        onValueChange = settingsViewModel::onPassingGradeChanged,
                        label = { Text(stringResource(R.string.settings_rule_passing_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = rulesState.validationError == GradingRuleValidationError.INVALID_PASSING_GRADE,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_rule_passing_input")
                    )
                    OutlinedTextField(
                        value = rulesState.maxGradeInput,
                        onValueChange = settingsViewModel::onMaxGradeChanged,
                        label = { Text(stringResource(R.string.settings_rule_max_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = rulesState.validationError == GradingRuleValidationError.INVALID_MAX_GRADE,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_rule_max_input")
                    )
                }

                OutlinedTextField(
                    value = rulesState.probationThresholdInput,
                    onValueChange = settingsViewModel::onProbationThresholdChanged,
                    label = { Text(stringResource(R.string.settings_rule_probation_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = rulesState.validationError == GradingRuleValidationError.INVALID_PROBATION_THRESHOLD,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_rule_probation_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = rulesState.maxAbsencesInput,
                        onValueChange = settingsViewModel::onMaxAbsencesChanged,
                        label = { Text(stringResource(R.string.settings_rule_max_absences_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = rulesState.validationError == GradingRuleValidationError.INVALID_MAX_ABSENCES,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_rule_absences_input")
                    )
                    OutlinedTextField(
                        value = rulesState.totalSessionsInput,
                        onValueChange = settingsViewModel::onTotalSessionsChanged,
                        label = { Text(stringResource(R.string.settings_rule_total_sessions_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = rulesState.validationError == GradingRuleValidationError.INVALID_TOTAL_SESSIONS,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_rule_sessions_input")
                    )
                }

                Text(
                    text = stringResource(R.string.settings_rule_repeated_policy_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = rulesState.repeatedCoursePolicy == RepeatedCoursePolicy.LATEST,
                        onClick = { settingsViewModel.onRepeatedPolicyChanged(RepeatedCoursePolicy.LATEST) },
                        label = { Text(stringResource(R.string.settings_rule_repeated_latest)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_policy_latest")
                    )
                    FilterChip(
                        selected = rulesState.repeatedCoursePolicy == RepeatedCoursePolicy.BEST,
                        onClick = { settingsViewModel.onRepeatedPolicyChanged(RepeatedCoursePolicy.BEST) },
                        label = { Text(stringResource(R.string.settings_rule_repeated_best)) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_policy_best")
                    )
                }

                rulesState.validationError?.let { error ->
                    val errorRes = when (error) {
                        GradingRuleValidationError.INVALID_MAX_GRADE -> R.string.settings_rules_error_max
                        GradingRuleValidationError.INVALID_PASSING_GRADE -> R.string.settings_rules_error_passing
                        GradingRuleValidationError.INVALID_PROBATION_THRESHOLD -> R.string.settings_rules_error_probation
                        GradingRuleValidationError.INVALID_TOTAL_SESSIONS -> R.string.settings_rules_error_sessions
                        GradingRuleValidationError.INVALID_MAX_ABSENCES -> R.string.settings_rules_error_absences
                    }
                    Text(
                        text = stringResource(errorRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("settings_rules_error")
                    )
                }

                rulesState.feedback?.let { feedback ->
                    val feedbackRes = when (feedback) {
                        RulesFeedbackType.SAVED -> R.string.settings_rules_saved
                        RulesFeedbackType.RESET -> R.string.settings_rules_reset_done
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_rules_feedback")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(feedbackRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = settingsViewModel::saveGradingRules,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_rules_save_button")
                    ) {
                        Text(text = stringResource(R.string.action_save))
                    }
                    OutlinedButton(
                        onClick = settingsViewModel::resetToDefaults,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_rules_reset_button")
                    ) {
                        Text(text = stringResource(R.string.action_reset_defaults))
                    }
                }
            }
        }

        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .bringIntoViewRequester(backupBringIntoViewRequester)
                .testTag("settings_backup_card")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TintedIconBadge(
                        icon = UniMateIcons.Outlined.Backup,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = stringResource(R.string.settings_section_backup),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = stringResource(R.string.settings_backup_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val lastBackupText = backupState.lastBackupExportAt?.let { exportedAt ->
                    val formattedDate = JalaliDateFormatter.formatDate(
                        epochMillisUtc = exportedAt,
                        language = shellState.language,
                        calendarType = shellState.calendarType
                    )
                    stringResource(R.string.settings_backup_last_date, formattedDate)
                } ?: stringResource(R.string.settings_backup_last_never)
                Text(
                    text = lastBackupText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("settings_last_backup_text")
                )

                backupState.feedback?.let { feedback ->
                    BackupFeedbackBanner(
                        feedback = feedback,
                        language = shellState.language
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            exportBackupLauncher.launch("unimate-backup-${LocalDate.now()}.json")
                        },
                        enabled = !backupState.isBusy,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_export_backup_button")
                    ) {
                        if (backupState.isBusy) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = UniMateIcons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                        Text(text = stringResource(R.string.settings_backup_export_button))
                    }

                    OutlinedButton(
                        onClick = {
                            calendarExportLauncher.launch("unimate-calendar-${LocalDate.now()}.ics")
                        },
                        enabled = calendarExportState != CalendarExportState.Busy,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_export_calendar_button")
                    ) {
                        Text(text = stringResource(R.string.settings_calendar_export_button))
                    }

                    when (calendarExportState) {
                        CalendarExportState.Done -> Text(text = stringResource(R.string.settings_calendar_export_success))
                        CalendarExportState.Failed -> Text(text = stringResource(R.string.settings_calendar_export_failed))
                        else -> Unit
                    }

                    OutlinedButton(
                        onClick = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        enabled = !backupState.isBusy,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_import_backup_button")
                    ) {
                        Icon(
                            imageVector = UniMateIcons.Outlined.UploadFile,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(text = stringResource(R.string.settings_backup_import_button))
                    }
                }
            }
        }

        UpdatesSettingsCard(
            updateState = updateState,
            updatePrefs = updatePrefs,
            installNoticeRes = installNoticeRes,
            language = shellState.language,
            calendarType = shellState.calendarType,
            onToggleOnlineUpdates = settingsViewModel::setOnlineUpdatesEnabled,
            onCheckNow = settingsViewModel::checkForUpdates,
            onDownload = settingsViewModel::downloadUpdate,
            onInstall = { _, file -> settingsViewModel.installUpdate(file) },
            onOpenReleasesPage = settingsViewModel::openReleasesPage,
            onDismissAnnouncement = settingsViewModel::dismissAnnouncement
        )

        val shareSubject = stringResource(R.string.settings_error_report_share_subject)
        val shareChooserTitle = stringResource(R.string.settings_error_report_share_chooser)
        OutlinedCard(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .testTag("settings_crash_report_card")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TintedIconBadge(
                        icon = UniMateIcons.Outlined.BugReport,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = stringResource(R.string.settings_section_error_report),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (crashReportState.hasReports) {
                    Text(
                        text = stringResource(R.string.settings_error_report_available),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val reportText = settingsViewModel.getShareableCrashReportText()
                                if (!reportText.isNullOrBlank()) {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                                        putExtra(Intent.EXTRA_TEXT, reportText)
                                    }
                                    runCatching {
                                        context.startActivity(
                                            Intent.createChooser(sendIntent, shareChooserTitle)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_share_crash_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text(text = stringResource(R.string.settings_error_report_share_button))
                        }

                        OutlinedButton(
                            onClick = settingsViewModel::clearCrashReports,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_clear_crash_button")
                        ) {
                            Icon(
                                imageVector = UniMateIcons.Outlined.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text(text = stringResource(R.string.settings_error_report_clear_button))
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.settings_error_report_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("settings_no_crash_text")
                    )
                }
            }
        }
    }

    backupState.pendingImport?.let { pending ->
        val summary = pending.summary
        AlertDialog(
            onDismissRequest = settingsViewModel::dismissPendingImport,
            title = {
                Text(text = stringResource(R.string.settings_backup_confirm_title))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(
                            R.string.settings_backup_confirm_body,
                            PersianDigits.formatNumber(summary.schemaVersion, shellState.language)
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = stringResource(
                            R.string.settings_backup_confirm_counts,
                            PersianDigits.formatNumber(summary.semesterCount, shellState.language),
                            PersianDigits.formatNumber(summary.courseCount, shellState.language),
                            PersianDigits.formatNumber(summary.sessionCount, shellState.language),
                            PersianDigits.formatNumber(summary.assessmentCount, shellState.language),
                            PersianDigits.formatNumber(summary.attendanceCount, shellState.language),
                            PersianDigits.formatNumber(summary.taskCount, shellState.language),
                            PersianDigits.formatNumber(summary.noteCount, shellState.language)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = settingsViewModel::confirmPendingImport,
                    modifier = Modifier.testTag("settings_backup_confirm_button")
                ) {
                    Text(text = stringResource(R.string.settings_backup_confirm_action))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = settingsViewModel::dismissPendingImport,
                    modifier = Modifier.testTag("settings_backup_cancel_button")
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun BackupFeedbackBanner(
    feedback: BackupFeedback,
    language: AppLanguage
) {
    val isError = feedback is BackupFeedback.Error
    val containerColor = if (isError) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val message = when (feedback) {
        is BackupFeedback.Exported -> stringResource(
            R.string.settings_backup_export_success,
            PersianDigits.formatNumber(feedback.summary.semesterCount, language),
            PersianDigits.formatNumber(feedback.summary.courseCount, language),
            PersianDigits.formatNumber(
                feedback.summary.assessmentCount + feedback.summary.taskCount,
                language
            )
        )
        is BackupFeedback.Restored -> stringResource(
            R.string.settings_backup_restore_success,
            PersianDigits.formatNumber(feedback.summary.semesterCount, language),
            PersianDigits.formatNumber(feedback.summary.courseCount, language),
            PersianDigits.formatNumber(feedback.summary.taskCount, language),
            PersianDigits.formatNumber(feedback.summary.noteCount, language)
        )
        is BackupFeedback.Error -> when (val error = feedback.error) {
            BackupError.InvalidJson -> stringResource(R.string.settings_backup_error_invalid_json)
            BackupError.UnsupportedAppId -> stringResource(R.string.settings_backup_error_app_id)
            is BackupError.UnsupportedSchemaVersion -> stringResource(
                R.string.settings_backup_error_version,
                PersianDigits.formatNumber(error.version, language)
            )
            is BackupError.InvalidGradingRules -> stringResource(R.string.settings_backup_error_rules)
            BackupError.ReferentialIntegrityError -> stringResource(R.string.settings_backup_error_integrity)
            BackupError.InvalidEntityData -> stringResource(R.string.settings_backup_error_entity)
            BackupError.IoFailure -> stringResource(R.string.settings_backup_error_io)
        }
    }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_backup_feedback")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isError) UniMateIcons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor
            )
        }
    }
}
