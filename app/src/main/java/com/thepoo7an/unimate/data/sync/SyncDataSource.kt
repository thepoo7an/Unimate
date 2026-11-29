package com.thepoo7an.unimate.data.sync

/**
 * Boundary contract for future cloud synchronization (Supabase in Phase 6).
 * Version 1 operates 100% offline with no active implementation.
 */
interface SyncDataSource {
    suspend fun pushPendingChanges(lastSyncTimestampUtc: Long): SyncBatchResult
    suspend fun pullRemoteChanges(sinceTimestampUtc: Long): SyncBatchResult
}

data class SyncBatchResult(
    val pushedCount: Int,
    val pulledCount: Int,
    val conflictCount: Int,
    val serverTimestampUtc: Long
)
