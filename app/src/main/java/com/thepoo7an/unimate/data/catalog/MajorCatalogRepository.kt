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
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lazily loads Iranian university major charts.
 * Uses a validated cached copy synced from GitHub if present, otherwise falls back seamlessly
 * to the bundled offline `assets/major_charts.json`.
 */
@Singleton
class MajorCatalogRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private var cachedMajors: List<ResolvedMajorChart>? = null

    suspend fun getMajors(): List<ResolvedMajorChart> {
        cachedMajors?.let { return it }
        return mutex.withLock {
            cachedMajors?.let { return it }
            val loaded = withContext(Dispatchers.IO) {
                loadRemoteCatalog() ?: loadBundledCatalog()
            }
            cachedMajors = loaded
            loaded
        }
    }

    suspend fun findById(id: String?): ResolvedMajorChart? {
        if (id.isNullOrBlank()) return null
        return getMajors().firstOrNull { it.id == id }
    }

    /** Validates and persists an updated `major_charts.json` payload strictly inside app storage. */
    suspend fun saveRemoteCatalog(rawJson: String): Boolean = mutex.withLock {
        val parsed = runCatching {
            val payload = json.decodeFromString<MajorCatalogPayload>(rawJson)
            MajorCatalogHelper.resolveMajors(payload)
        }.getOrNull()
        if (parsed.isNullOrEmpty()) return@withLock false
        val saved = withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, REMOTE_DIR).apply { mkdirs() }
                val tmp = File(dir, "$REMOTE_FILE_NAME.tmp")
                val target = File(dir, REMOTE_FILE_NAME)
                tmp.writeText(rawJson)
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
                true
            }.getOrDefault(false)
        }
        if (saved) {
            cachedMajors = parsed
        }
        saved
    }

    private fun loadRemoteCatalog(): List<ResolvedMajorChart>? = runCatching {
        val file = File(File(context.filesDir, REMOTE_DIR), REMOTE_FILE_NAME)
        if (!file.exists() || file.length() <= 0L) return null
        val payload = json.decodeFromString<MajorCatalogPayload>(file.readText())
        MajorCatalogHelper.resolveMajors(payload).takeIf { it.isNotEmpty() }
    }.getOrNull()

    private fun loadBundledCatalog(): List<ResolvedMajorChart> = runCatching {
        val raw = context.assets.open(ASSET_FILE_NAME).bufferedReader().use { it.readText() }
        val payload = json.decodeFromString<MajorCatalogPayload>(raw)
        MajorCatalogHelper.resolveMajors(payload)
    }.getOrDefault(emptyList())

    companion object {
        const val ASSET_FILE_NAME = "major_charts.json"
        private const val REMOTE_DIR = "catalog"
        private const val REMOTE_FILE_NAME = "remote_major_charts.json"
    }
}
