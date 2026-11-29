package com.thepoo7an.unimate.domain.repository

import com.thepoo7an.unimate.domain.model.BackupExportResult
import com.thepoo7an.unimate.domain.model.BackupInspectionResult
import com.thepoo7an.unimate.domain.model.BackupOperationResult

/**
 * Handles offline versioned JSON export, schema validation, and transactional local restore.
 */
interface BackupRepository {
    suspend fun exportToJson(): BackupExportResult
    suspend fun exportToUri(uriString: String): BackupOperationResult
    suspend fun inspectBackupJson(rawJson: String): BackupInspectionResult
    suspend fun inspectBackupFromUri(uriString: String): BackupInspectionResult
    suspend fun restoreFromJson(rawJson: String): BackupOperationResult
}
