package com.thepoo7an.unimate.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.thepoo7an.unimate.domain.planning.FocusSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Focus sessions in DataStore, one per line as `courseId<TAB>minutes<TAB>endedAtMillis`.
 * Kept out of Room so the database schema does not change. Like the web app, these sessions
 * are not part of the JSON backup.
 */
@Singleton
class FocusSessionStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private val key = stringPreferencesKey("focus_sessions")

    val sessions: Flow<List<FocusSession>> = dataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { prefs -> decode(prefs[key].orEmpty()) }

    suspend fun add(session: FocusSession) {
        dataStore.edit { prefs ->
            prefs[key] = encode(decode(prefs[key].orEmpty()) + session)
        }
    }

    companion object {
        fun encode(sessions: List<FocusSession>): String =
            sessions.joinToString(separator = "\n") { s ->
                listOf(
                    (s.courseId ?: "").replace('\t', ' ').replace('\n', ' '),
                    s.minutes.toString(),
                    s.endedAtMillis.toString()
                ).joinToString(separator = "\t")
            }

        fun decode(raw: String): List<FocusSession> =
            raw.lineSequence()
                .filter { it.isNotBlank() }
                .mapNotNull { line ->
                    val parts = line.split('\t')
                    if (parts.size != 3) return@mapNotNull null
                    val minutes = parts[1].toIntOrNull() ?: return@mapNotNull null
                    val endedAt = parts[2].toLongOrNull() ?: return@mapNotNull null
                    FocusSession(parts[0].ifBlank { null }, minutes, endedAt)
                }
                .toList()
    }
}
