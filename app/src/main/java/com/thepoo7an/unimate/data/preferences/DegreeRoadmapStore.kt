package com.thepoo7an.unimate.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.thepoo7an.unimate.domain.planning.DegreeCategory
import com.thepoo7an.unimate.domain.planning.DegreeRoadmapTargets
import com.thepoo7an.unimate.domain.planning.PrerequisiteRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Stores Degree Roadmap targets, course category tags, and prerequisites in DataStore. */
@Singleton
class DegreeRoadmapStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val TARGETS = stringPreferencesKey("degree_roadmap_targets")
        val ASSIGNMENTS = stringPreferencesKey("degree_roadmap_assignments")
        val PREREQUISITES = stringPreferencesKey("degree_roadmap_prerequisites")
    }

    private val json = Json { ignoreUnknownKeys = true }

    val targets: Flow<DegreeRoadmapTargets> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            val raw = prefs[Keys.TARGETS].orEmpty()
            if (raw.isBlank()) DegreeRoadmapTargets()
            else runCatching { json.decodeFromString<DegreeRoadmapTargets>(raw) }.getOrDefault(DegreeRoadmapTargets())
        }

    val assignments: Flow<Map<String, DegreeCategory>> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            val raw = prefs[Keys.ASSIGNMENTS].orEmpty()
            if (raw.isBlank()) emptyMap()
            else runCatching { json.decodeFromString<Map<String, DegreeCategory>>(raw) }.getOrDefault(emptyMap())
        }

    val prerequisites: Flow<List<PrerequisiteRule>> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            val raw = prefs[Keys.PREREQUISITES].orEmpty()
            if (raw.isBlank()) emptyList()
            else runCatching { json.decodeFromString<List<PrerequisiteRule>>(raw) }.getOrDefault(emptyList())
        }

    suspend fun saveTargets(value: DegreeRoadmapTargets) {
        dataStore.edit { it[Keys.TARGETS] = json.encodeToString(value) }
    }

    suspend fun setCourseCategory(courseId: String, category: DegreeCategory) {
        dataStore.edit { prefs ->
            val raw = prefs[Keys.ASSIGNMENTS].orEmpty()
            val map = if (raw.isBlank()) mutableMapOf()
            else runCatching { json.decodeFromString<Map<String, DegreeCategory>>(raw).toMutableMap() }
                .getOrDefault(mutableMapOf())
            map[courseId] = category
            prefs[Keys.ASSIGNMENTS] = json.encodeToString(map)
        }
    }

    suspend fun savePrerequisites(rules: List<PrerequisiteRule>) {
        dataStore.edit { it[Keys.PREREQUISITES] = json.encodeToString(rules) }
    }
}
