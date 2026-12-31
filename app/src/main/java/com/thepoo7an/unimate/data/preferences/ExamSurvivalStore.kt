package com.thepoo7an.unimate.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.thepoo7an.unimate.domain.planning.ExamTopicItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Stores per-exam study topic/chapter mastery checklists locally in DataStore. */
@Singleton
class ExamSurvivalStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val EXAM_TOPICS = stringPreferencesKey("exam_survival_topics_json")
    }

    private val json = Json { ignoreUnknownKeys = true }

    val topicsByExamId: Flow<Map<String, List<ExamTopicItem>>> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            val raw = prefs[Keys.EXAM_TOPICS].orEmpty()
            if (raw.isBlank()) emptyMap()
            else runCatching {
                json.decodeFromString<Map<String, List<ExamTopicItem>>>(raw)
            }.getOrDefault(emptyMap())
        }

    suspend fun getAll(): Map<String, List<ExamTopicItem>> = topicsByExamId.first()

    suspend fun replaceAll(map: Map<String, List<ExamTopicItem>>) {
        dataStore.edit { prefs ->
            if (map.isEmpty()) {
                prefs.remove(Keys.EXAM_TOPICS)
            } else {
                prefs[Keys.EXAM_TOPICS] = json.encodeToString(map)
            }
        }
    }

    suspend fun addTopic(examId: String, title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        editMap { map ->
            val list = map[examId].orEmpty().toMutableList()
            list.add(ExamTopicItem(id = UUID.randomUUID().toString(), title = trimmed, isDone = false))
            map[examId] = list
        }
    }

    suspend fun toggleTopic(examId: String, topicId: String) {
        editMap { map ->
            val list = map[examId].orEmpty().map {
                if (it.id == topicId) it.copy(isDone = !it.isDone) else it
            }
            map[examId] = list
        }
    }

    suspend fun removeTopic(examId: String, topicId: String) {
        editMap { map ->
            val list = map[examId].orEmpty().filterNot { it.id == topicId }
            if (list.isEmpty()) map.remove(examId) else map[examId] = list
        }
    }

    private suspend fun editMap(block: (MutableMap<String, List<ExamTopicItem>>) -> Unit) {
        dataStore.edit { prefs ->
            val raw = prefs[Keys.EXAM_TOPICS].orEmpty()
            val map = if (raw.isBlank()) mutableMapOf()
            else runCatching {
                json.decodeFromString<Map<String, List<ExamTopicItem>>>(raw).toMutableMap()
            }.getOrDefault(mutableMapOf())
            block(map)
            prefs[Keys.EXAM_TOPICS] = json.encodeToString(map)
        }
    }
}
