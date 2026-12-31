package com.thepoo7an.unimate.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Remembers the app version code for which the permission explanation was last shown.
 * The explanation is shown again when the version code changes (app update) and on first run (0).
 */
@Singleton
class PermissionPromptStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private val key = intPreferencesKey("permissions_prompted_version_code")

    val lastPromptedVersionCode: Flow<Int> = dataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { prefs -> prefs[key] ?: 0 }

    suspend fun markPrompted(versionCode: Int) {
        dataStore.edit { prefs -> prefs[key] = versionCode }
    }
}
