package com.thepoo7an.unimate.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.thepoo7an.unimate.domain.planning.DraftCourse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Stores course registration draft courses and sections in DataStore (no Room migration). */
@Singleton
class ScheduleBuilderStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private val key = stringPreferencesKey("schedule_builder_drafts")
    private val json = Json { ignoreUnknownKeys = true }

    val draftCourses: Flow<List<DraftCourse>> = dataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { prefs ->
            val raw = prefs[key].orEmpty()
            if (raw.isBlank()) {
                emptyList()
            } else {
                runCatching { json.decodeFromString<List<DraftCourse>>(raw) }.getOrDefault(emptyList())
            }
        }

    suspend fun save(courses: List<DraftCourse>) {
        dataStore.edit { prefs ->
            prefs[key] = json.encodeToString(courses)
        }
    }
}
