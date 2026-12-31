package com.thepoo7an.unimate.domain.model

import com.thepoo7an.unimate.domain.usecase.GradingRuleValidationError

object UniMateBackupSchema {
    const val CURRENT_VERSION = 1
    const val EXPECTED_APP_ID = "com.thepoo7an.unimate"
}

data class BackupSummary(
    val schemaVersion: Int,
    val exportedAtUtc: Long,
    val semesterCount: Int,
    val courseCount: Int,
    val sessionCount: Int,
    val assessmentCount: Int,
    val attendanceCount: Int,
    val taskCount: Int,
    val noteCount: Int,
    val focusSessionCount: Int = 0,
    val examTopicCount: Int = 0,
    val hasProfileBackup: Boolean = false
) {
    val totalActiveItems: Int
        get() = semesterCount + courseCount + sessionCount + assessmentCount +
            attendanceCount + taskCount + noteCount + focusSessionCount + examTopicCount
}

sealed interface BackupError {
    data object InvalidJson : BackupError
    data object UnsupportedAppId : BackupError
    data class UnsupportedSchemaVersion(val version: Int) : BackupError
    data class InvalidGradingRules(val error: GradingRuleValidationError) : BackupError
    data object ReferentialIntegrityError : BackupError
    data object InvalidEntityData : BackupError
    data object IoFailure : BackupError
}

sealed interface BackupExportResult {
    data class Success(
        val json: String,
        val summary: BackupSummary
    ) : BackupExportResult

    data class Failure(val error: BackupError) : BackupExportResult
}

sealed interface BackupInspectionResult {
    data class Valid(
        val rawJson: String,
        val summary: BackupSummary
    ) : BackupInspectionResult

    data class Invalid(val error: BackupError) : BackupInspectionResult
}

sealed interface BackupOperationResult {
    data class Success(val summary: BackupSummary) : BackupOperationResult
    data class Failure(val error: BackupError) : BackupOperationResult
}
