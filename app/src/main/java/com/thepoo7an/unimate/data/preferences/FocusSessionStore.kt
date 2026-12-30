package com.thepoo7an.unimate.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.thepoo7an.unimate.domain.planning.FocusSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

data class PersistedFocusTimerState(
    val mode: String = "WORK",
    val remainingSeconds: Int = 25 * 60,
    val endAtMillis: Long? = null,
    val courseId: String? = null
)

/**
 * Focus sessions and active Pomodoro timer state persisted in DataStore.
 * Kept out of Room so the database schema stays at version 1.
 */
@Singleton
class FocusSessionStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val SESSIONS = stringPreferencesKey("focus_sessions")
        val TIMER_MODE = stringPreferencesKey("focus_timer_mode")
        val TIMER_REMAINING = intPreferencesKey("focus_timer_remaining_seconds")
        val TIMER_END_AT = longPreferencesKey("focus_timer_end_at_millis")
        val TIMER_COURSE_ID = stringPreferencesKey("focus_timer_course_id")
    }

    val sessions: Flow<List<FocusSession>> = dataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { prefs -> decode(prefs[Keys.SESSIONS].orEmpty()) }

    suspend fun getAll(): List<FocusSession> = sessions.first()

    suspend fun add(session: FocusSession) {
        dataStore.edit { prefs ->
            prefs[Keys.SESSIONS] = encode(decode(prefs[Keys.SESSIONS].orEmpty()) + session)
        }
    }

    suspend fun replaceAll(sessions: List<FocusSession>) {
        dataStore.edit { prefs ->
            prefs[Keys.SESSIONS] = encode(sessions)
        }
    }

    suspend fun readTimerState(): PersistedFocusTimerState {
        val prefs = dataStore.data
            .catch { throwable ->
                if (throwable is IOException) emit(emptyPreferences()) else throw throwable
            }
            .first()
        val endAt = prefs[Keys.TIMER_END_AT]
        return PersistedFocusTimerState(
            mode = prefs[Keys.TIMER_MODE] ?: "WORK",
            remainingSeconds = prefs[Keys.TIMER_REMAINING] ?: (25 * 60),
            endAtMillis = endAt?.takeIf { it > 0L },
            courseId = prefs[Keys.TIMER_COURSE_ID]?.ifBlank { null }
        )
    }

    suspend fun saveTimerState(state: PersistedFocusTimerState) {
        dataStore.edit { prefs ->
            prefs[Keys.TIMER_MODE] = state.mode
            prefs[Keys.TIMER_REMAINING] = state.remainingSeconds
            if (state.endAtMillis != null && state.endAtMillis > 0L) {
                prefs[Keys.TIMER_END_AT] = state.endAtMillis
            } else {
                prefs.remove(Keys.TIMER_END_AT)
            }
            if (!state.courseId.isNullOrBlank()) {
                prefs[Keys.TIMER_COURSE_ID] = state.courseId
            } else {
                prefs.remove(Keys.TIMER_COURSE_ID)
            }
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
