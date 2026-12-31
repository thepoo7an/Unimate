package com.thepoo7an.unimate.data.catalog

import android.content.Context
import com.thepoo7an.unimate.domain.planning.MajorCatalogHelper
import com.thepoo7an.unimate.domain.planning.MajorCatalogPayload
import com.thepoo7an.unimate.domain.planning.ResolvedMajorChart
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** Lazily loads the bundled offline Iranian university major charts from app assets. */
@Singleton
class MajorCatalogRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private var cachedMajors: List<ResolvedMajorChart>? = null

    suspend fun getMajors(): List<ResolvedMajorChart> {
        cachedMajors?.let { return it }
        return mutex.withLock {
            cachedMajors?.let { return it }
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = context.assets.open(ASSET_FILE_NAME).bufferedReader().use { it.readText() }
                    val payload = json.decodeFromString<MajorCatalogPayload>(raw)
                    MajorCatalogHelper.resolveMajors(payload)
                }.getOrDefault(emptyList())
            }
            cachedMajors = loaded
            loaded
        }
    }

    suspend fun findById(id: String?): ResolvedMajorChart? {
        if (id.isNullOrBlank()) return null
        return getMajors().firstOrNull { it.id == id }
    }

    companion object {
        const val ASSET_FILE_NAME = "major_charts.json"
    }
}
