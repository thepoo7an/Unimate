package com.thepoo7an.unimate.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thepoo7an.unimate.domain.model.BackupError
import com.thepoo7an.unimate.domain.model.BackupInspectionResult
import com.thepoo7an.unimate.domain.model.BackupOperationResult
import com.thepoo7an.unimate.domain.model.BackupSummary
import com.thepoo7an.unimate.domain.model.GradingRules
import com.thepoo7an.unimate.domain.model.RepeatedCoursePolicy
import com.thepoo7an.unimate.domain.repository.BackupRepository
import com.thepoo7an.unimate.domain.repository.CrashReportRepository
import com.thepoo7an.unimate.domain.repository.SettingsRepository
import com.thepoo7an.unimate.domain.notification.ClassScheduleSync
import com.thepoo7an.unimate.R
import com.thepoo7an.unimate.data.update.ApkUpdateState
import com.thepoo7an.unimate.data.update.AppUpdatePrefs
import com.thepoo7an.unimate.data.update.AppUpdateGateway
import com.thepoo7an.unimate.data.update.AvailableUpdate
import com.thepoo7an.unimate.data.update.InstallLaunchResult
import com.thepoo7an.unimate.domain.usecase.GradingRuleValidationError
import com.thepoo7an.unimate.domain.usecase.GradingRuleValidationResult
import com.thepoo7an.unimate.domain.usecase.ValidateGradingRulesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

enum class RulesFeedbackType {
    SAVED,
    RESET
}

data class SettingsRulesUiState(
    val passingGradeInput: String = "10",
    val maxGradeInput: String = "20",
    val probationThresholdInput: String = "12",
    val totalSessionsInput: String = "16",
    val maxAbsencesInput: String = "3",
    val repeatedCoursePolicy: RepeatedCoursePolicy = RepeatedCoursePolicy.LATEST,
    val validationError: GradingRuleValidationError? = null,
    val feedback: RulesFeedbackType? = null
)

sealed interface BackupFeedback {
    data class Exported(val summary: BackupSummary) : BackupFeedback
    data class Restored(val summary: BackupSummary) : BackupFeedback
    data class Error(val error: BackupError) : BackupFeedback
}

data class PendingBackupImport(
    val rawJson: String,
    val summary: BackupSummary
)

data class SettingsBackupUiState(
    val isBusy: Boolean = false,
    val lastBackupExportAt: Long? = null,
    val pendingImport: PendingBackupImport? = null,
    val feedback: BackupFeedback? = null
)

data class SettingsCrashReportUiState(
    val hasReports: Boolean = false
)

data class SettingsAutomationUiState(
    val classRemindersEnabled: Boolean = false,
    val classReminderMinutesBefore: Int = 10,
    val autoDndEnabled: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val validateGradingRules: ValidateGradingRulesUseCase,
    private val backupRepository: BackupRepository,
    private val crashReportRepository: CrashReportRepository,
    private val classScheduleSync: ClassScheduleSync,
    private val appUpdateRepository: AppUpdateGateway
) : ViewModel() {

    val updateState: StateFlow<ApkUpdateState> = appUpdateRepository.state
    val updatePrefs: StateFlow<AppUpdatePrefs> = appUpdateRepository.prefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppUpdatePrefs())

    private val _installNoticeRes = MutableStateFlow<Int?>(null)
    val installNoticeRes: StateFlow<Int?> = _installNoticeRes.asStateFlow()

    private val _rulesState = MutableStateFlow(SettingsRulesUiState())
    val rulesState: StateFlow<SettingsRulesUiState> = _rulesState.asStateFlow()

    private val _backupState = MutableStateFlow(SettingsBackupUiState())
    val backupState: StateFlow<SettingsBackupUiState> = _backupState.asStateFlow()

    private val _crashReportState = MutableStateFlow(
        SettingsCrashReportUiState(hasReports = crashReportRepository.hasCrashReports())
    )
    val crashReportState: StateFlow<SettingsCrashReportUiState> = _crashReportState.asStateFlow()

    private val _automationState = MutableStateFlow(SettingsAutomationUiState())
    val automationState: StateFlow<SettingsAutomationUiState> = _automationState.asStateFlow()

    init {
        viewModelScope.launch {
            val initialPrefs = settingsRepository.preferences.first()
            applyRulesToInputs(initialPrefs.gradingRules)
            _backupState.update { it.copy(lastBackupExportAt = initialPrefs.lastBackupExportAt) }
            _automationState.value = SettingsAutomationUiState(
                classRemindersEnabled = initialPrefs.classRemindersEnabled,
                classReminderMinutesBefore = initialPrefs.classReminderMinutesBefore,
                autoDndEnabled = initialPrefs.autoDndEnabled
            )
            settingsRepository.preferences.collect { prefs ->
                _backupState.update { it.copy(lastBackupExportAt = prefs.lastBackupExportAt) }
                _automationState.value = SettingsAutomationUiState(
                    classRemindersEnabled = prefs.classRemindersEnabled,
                    classReminderMinutesBefore = prefs.classReminderMinutesBefore,
                    autoDndEnabled = prefs.autoDndEnabled
                )
            }
        }
    }

    fun setClassRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setClassRemindersEnabled(enabled)
            classScheduleSync.rescheduleAll()
        }
    }

    fun setClassReminderMinutesBefore(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setClassReminderMinutesBefore(minutes)
            classScheduleSync.rescheduleAll()
        }
    }

    fun setAutoDndEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoDndEnabled(enabled)
            classScheduleSync.rescheduleAll()
        }
    }

    fun onPassingGradeChanged(value: String) {
        _rulesState.update { it.copy(passingGradeInput = value, validationError = null, feedback = null) }
    }

    fun onMaxGradeChanged(value: String) {
        _rulesState.update { it.copy(maxGradeInput = value, validationError = null, feedback = null) }
    }

    fun onProbationThresholdChanged(value: String) {
        _rulesState.update { it.copy(probationThresholdInput = value, validationError = null, feedback = null) }
    }

    fun onTotalSessionsChanged(value: String) {
        _rulesState.update { it.copy(totalSessionsInput = value, validationError = null, feedback = null) }
    }

    fun onMaxAbsencesChanged(value: String) {
        _rulesState.update { it.copy(maxAbsencesInput = value, validationError = null, feedback = null) }
    }

    fun onRepeatedPolicyChanged(policy: RepeatedCoursePolicy) {
        _rulesState.update { it.copy(repeatedCoursePolicy = policy, validationError = null, feedback = null) }
    }

    fun saveGradingRules() {
        val current = _rulesState.value
        val maxGrade = parseLocalizedDouble(current.maxGradeInput)
        if (maxGrade == null) {
            _rulesState.update {
                it.copy(validationError = GradingRuleValidationError.INVALID_MAX_GRADE, feedback = null)
            }
            return
        }
        val passingGrade = parseLocalizedDouble(current.passingGradeInput)
        if (passingGrade == null) {
            _rulesState.update {
                it.copy(validationError = GradingRuleValidationError.INVALID_PASSING_GRADE, feedback = null)
            }
            return
        }
        val probationThreshold = parseLocalizedDouble(current.probationThresholdInput)
        if (probationThreshold == null) {
            _rulesState.update {
                it.copy(validationError = GradingRuleValidationError.INVALID_PROBATION_THRESHOLD, feedback = null)
            }
            return
        }
        val totalSessions = parseLocalizedInt(current.totalSessionsInput)
        if (totalSessions == null) {
            _rulesState.update {
                it.copy(validationError = GradingRuleValidationError.INVALID_TOTAL_SESSIONS, feedback = null)
            }
            return
        }
        val maxAbsences = parseLocalizedInt(current.maxAbsencesInput)
        if (maxAbsences == null) {
            _rulesState.update {
                it.copy(validationError = GradingRuleValidationError.INVALID_MAX_ABSENCES, feedback = null)
            }
            return
        }

        val candidate = GradingRules(
            passingGrade = passingGrade,
            maxGrade = maxGrade,
            probationThreshold = probationThreshold,
            totalSessionsPerCourse = totalSessions,
            maxAbsences = maxAbsences,
            repeatedCoursePolicy = current.repeatedCoursePolicy
        )

        when (val validation = validateGradingRules(candidate)) {
            is GradingRuleValidationResult.Invalid -> {
                _rulesState.update {
                    it.copy(validationError = validation.error, feedback = null)
                }
            }
            GradingRuleValidationResult.Valid -> {
                viewModelScope.launch {
                    settingsRepository.updateGradingRules(candidate)
                    applyRulesToInputs(candidate, feedback = RulesFeedbackType.SAVED)
                }
            }
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            settingsRepository.resetGradingRulesToDefault()
            applyRulesToInputs(GradingRules(), feedback = RulesFeedbackType.RESET)
        }
    }

    fun exportBackupToUri(uriString: String) {
        if (_backupState.value.isBusy) return
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, feedback = null) }
            val result = backupRepository.exportToUri(uriString)
            _backupState.update {
                when (result) {
                    is BackupOperationResult.Success -> it.copy(
                        isBusy = false,
                        feedback = BackupFeedback.Exported(result.summary)
                    )
                    is BackupOperationResult.Failure -> it.copy(
                        isBusy = false,
                        feedback = BackupFeedback.Error(result.error)
                    )
                }
            }
        }
    }

    fun inspectBackupFromUri(uriString: String) {
        if (_backupState.value.isBusy) return
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, pendingImport = null, feedback = null) }
            val result = backupRepository.inspectBackupFromUri(uriString)
            _backupState.update {
                when (result) {
                    is BackupInspectionResult.Valid -> it.copy(
                        isBusy = false,
                        pendingImport = PendingBackupImport(
                            rawJson = result.rawJson,
                            summary = result.summary
                        )
                    )
                    is BackupInspectionResult.Invalid -> it.copy(
                        isBusy = false,
                        feedback = BackupFeedback.Error(result.error)
                    )
                }
            }
        }
    }

    fun confirmPendingImport() {
        val pending = _backupState.value.pendingImport ?: return
        if (_backupState.value.isBusy) return
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, pendingImport = null, feedback = null) }
            when (val result = backupRepository.restoreFromJson(pending.rawJson)) {
                is BackupOperationResult.Success -> {
                    val refreshedRules = settingsRepository.preferences.first().gradingRules
                    applyRulesToInputs(refreshedRules)
                    _backupState.update {
                        it.copy(
                            isBusy = false,
                            feedback = BackupFeedback.Restored(result.summary)
                        )
                    }
                }
                is BackupOperationResult.Failure -> {
                    _backupState.update {
                        it.copy(
                            isBusy = false,
                            feedback = BackupFeedback.Error(result.error)
                        )
                    }
                }
            }
        }
    }

    fun dismissPendingImport() {
        _backupState.update { it.copy(pendingImport = null) }
    }

    fun clearBackupFeedback() {
        _backupState.update { it.copy(feedback = null) }
    }

    fun refreshCrashReports() {
        _crashReportState.value = SettingsCrashReportUiState(
            hasReports = crashReportRepository.hasCrashReports()
        )
    }

    fun getShareableCrashReportText(): String? {
        return crashReportRepository.getLatestCrashReportText(
            CrashReportRepository.DEFAULT_MAX_SHARE_BYTES
        )
    }

    fun clearCrashReports() {
        crashReportRepository.clearCrashReports()
        refreshCrashReports()
    }

    fun setOnlineUpdatesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            _installNoticeRes.value = null
            appUpdateRepository.setOnlineUpdatesEnabled(enabled)
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            _installNoticeRes.value = null
            appUpdateRepository.checkForUpdatesAndSync(manual = true)
        }
    }

    fun downloadUpdate(update: AvailableUpdate) {
        viewModelScope.launch {
            _installNoticeRes.value = null
            appUpdateRepository.downloadAndVerifyUpdate(update)
        }
    }

    fun installUpdate(apkFile: File) {
        _installNoticeRes.value = when (appUpdateRepository.launchInstaller(apkFile)) {
            InstallLaunchResult.Launched -> null
            InstallLaunchResult.NeedsUnknownSourcesPermission -> R.string.settings_updates_allow_install_hint
            InstallLaunchResult.FileMissing, InstallLaunchResult.Failed -> R.string.settings_updates_install_failed
        }
    }

    fun openReleasesPage(url: String?) {
        if (url.isNullOrBlank()) {
            appUpdateRepository.openReleasesPage()
        } else {
            appUpdateRepository.openReleasesPage(url)
        }
    }

    fun dismissAnnouncement(id: String) {
        viewModelScope.launch {
            appUpdateRepository.dismissAnnouncement(id)
        }
    }

    private fun applyRulesToInputs(
        rules: GradingRules,
        feedback: RulesFeedbackType? = null
    ) {
        _rulesState.value = SettingsRulesUiState(
            passingGradeInput = formatDecimalForInput(rules.passingGrade),
            maxGradeInput = formatDecimalForInput(rules.maxGrade),
            probationThresholdInput = formatDecimalForInput(rules.probationThreshold),
            totalSessionsInput = rules.totalSessionsPerCourse.toString(),
            maxAbsencesInput = rules.maxAbsences.toString(),
            repeatedCoursePolicy = rules.repeatedCoursePolicy,
            validationError = null,
            feedback = feedback
        )
    }

    private fun formatDecimalForInput(value: Double): String {
        return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
    }

    private fun parseLocalizedDouble(raw: String): Double? {
        val normalized = normalizeDigits(raw.trim()).replace('٫', '.').replace(',', '.')
        return normalized.toDoubleOrNull()
    }

    private fun parseLocalizedInt(raw: String): Int? {
        val normalized = normalizeDigits(raw.trim())
        return normalized.toIntOrNull()
    }

    private fun normalizeDigits(input: String): String {
        return buildString(input.length) {
            for (ch in input) {
                when (ch) {
                    in '۰'..'۹' -> append(('0'.code + (ch.code - '۰'.code)).toChar())
                    in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                    else -> append(ch)
                }
            }
        }
    }
}
