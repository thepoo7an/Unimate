package com.thepoo7an.unimate.data.update

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.appUpdatesDataStore by preferencesDataStore(name = "app_updates")

data class AppUpdatePrefs(
    val onlineUpdatesEnabled: Boolean = true,
    val lastCheckedAt: Long? = null,
    val lastCatalogSyncedAt: Long? = null,
    val dismissedAnnouncementId: String? = null,
    val remoteConfig: RemoteConfigPayload? = null
)

/** Stores update check preferences, dismissed announcements, and cached data-only remote config. */
@Singleton
class AppUpdateStore @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val keyOnlineEnabled = booleanPreferencesKey("online_updates_enabled")
    private val keyLastCheckedAt = longPreferencesKey("last_checked_at")
    private val keyLastCatalogSyncedAt = longPreferencesKey("last_catalog_synced_at")
    private val keyDismissedAnnouncement = stringPreferencesKey("dismissed_announcement_id")
    private val keyCachedRemoteConfig = stringPreferencesKey("cached_remote_config_json")

    val prefs: Flow<AppUpdatePrefs> = context.appUpdatesDataStore.data.map { p ->
        val cached = p[keyCachedRemoteConfig]?.let { raw ->
            runCatching { json.decodeFromString<RemoteConfigPayload>(raw) }.getOrNull()
        }
        AppUpdatePrefs(
            onlineUpdatesEnabled = p[keyOnlineEnabled] ?: true,
            lastCheckedAt = p[keyLastCheckedAt],
            lastCatalogSyncedAt = p[keyLastCatalogSyncedAt],
            dismissedAnnouncementId = p[keyDismissedAnnouncement],
            remoteConfig = cached
        )
    }

    suspend fun setOnlineUpdatesEnabled(enabled: Boolean) {
        context.appUpdatesDataStore.edit { it[keyOnlineEnabled] = enabled }
    }

    suspend fun recordCheckTimestamp(epochMillis: Long) {
        context.appUpdatesDataStore.edit { it[keyLastCheckedAt] = epochMillis }
    }

    suspend fun recordCatalogSynced(epochMillis: Long) {
        context.appUpdatesDataStore.edit { it[keyLastCatalogSyncedAt] = epochMillis }
    }

    suspend fun saveRemoteConfigJson(rawJson: String) {
        context.appUpdatesDataStore.edit { it[keyCachedRemoteConfig] = rawJson }
    }

    suspend fun dismissAnnouncement(announcementId: String) {
        context.appUpdatesDataStore.edit { it[keyDismissedAnnouncement] = announcementId }
    }
}
