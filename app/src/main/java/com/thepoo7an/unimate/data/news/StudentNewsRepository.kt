package com.thepoo7an.unimate.data.news

import android.content.Context
import com.thepoo7an.unimate.data.update.AppUpdateStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.time.LocalDate
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.HttpsURLConnection

/**
 * Fetches read-only student news from HTTPS allowlisted sources (curated UniMate JSON + live
 * university RSS feeds), caches them locally on device, and stores user bookmarks privately.
 *
 * No student data, device identifiers, or tracking headers are ever transmitted.
 */
@Singleton
class StudentNewsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val updateStore: AppUpdateStore
) : StudentNewsGateway {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val refreshMutex = Mutex()
    private val cacheLock = Any()

    private val _items = MutableStateFlow<List<StudentNewsItem>>(emptyList())
    override val items: StateFlow<List<StudentNewsItem>> = _items.asStateFlow()

    private val _lastUpdatedMillis = MutableStateFlow<Long?>(null)
    override val lastUpdatedMillis: StateFlow<Long?> = _lastUpdatedMillis.asStateFlow()

    private val _bookmarkedIds = MutableStateFlow<Set<String>>(emptySet())
    override val bookmarkedIds: StateFlow<Set<String>> = _bookmarkedIds.asStateFlow()

    private val _readIds = MutableStateFlow<Set<String>>(emptySet())
    override val readIds: StateFlow<Set<String>> = _readIds.asStateFlow()

    override val unreadCount: Flow<Int> = combine(_items, _readIds) { list, read ->
        list.count { it.id !in read }
    }

    private var cacheLoaded = false

    override suspend fun loadCached() {
        withContext(Dispatchers.IO) {
            if (cacheLoaded) return@withContext
            val newsDir = ensureNewsDir()
            val cacheFile = File(newsDir, CACHE_FILE_NAME)
            val bookmarkFile = File(newsDir, BOOKMARKS_FILE_NAME)
            val readFile = File(newsDir, READ_IDS_FILE_NAME)

            val loadedCache = if (cacheFile.exists()) {
                runCatching {
                    json.decodeFromString<NewsCachePayload>(cacheFile.readText(Charsets.UTF_8))
                }.getOrNull()
            } else null

            val loadedBookmarks = if (bookmarkFile.exists()) {
                runCatching {
                    json.decodeFromString<List<String>>(bookmarkFile.readText(Charsets.UTF_8)).toSet()
                }.getOrNull().orEmpty()
            } else emptySet()

            val loadedReadIds = if (readFile.exists()) {
                runCatching {
                    json.decodeFromString<List<String>>(readFile.readText(Charsets.UTF_8)).toSet()
                }.getOrNull().orEmpty()
            } else emptySet()

            synchronized(cacheLock) {
                if (loadedCache != null) {
                    _items.value = mergeAndSort(loadedCache.items)
                    _lastUpdatedMillis.value = loadedCache.lastUpdatedMillis.takeIf { it > 0L }
                }
                _bookmarkedIds.value = loadedBookmarks
                _readIds.value = loadedReadIds
                cacheLoaded = true
            }
        }
    }

    override suspend fun refreshIfStale() {
        loadCached()
        val enabled = updateStore.prefs.first().onlineUpdatesEnabled
        if (!enabled) return
        val last = _lastUpdatedMillis.value ?: 0L
        val isEmpty = _items.value.isEmpty()
        if (isEmpty || System.currentTimeMillis() - last >= STALE_INTERVAL_MS) {
            refresh(manual = false)
        }
    }

    override suspend fun refresh(manual: Boolean): NewsRefreshResult {
        if (!manual && !updateStore.prefs.first().onlineUpdatesEnabled) {
            return NewsRefreshResult(succeeded = false, fetchedCount = 0)
        }
        if (!refreshMutex.tryLock()) {
            return NewsRefreshResult(succeeded = true, fetchedCount = _items.value.size)
        }
        return try {
            loadCached()
            val (anySucceeded, fetchedItems) = withContext(Dispatchers.IO) {
                coroutineScope {
                    val jobs = listOf(
                        async { fetchCuratedJson() },
                        async {
                            fetchRssFeed(
                                url = ISNA_RSS_URL,
                                sourceName = SOURCE_NAME_ISNA,
                                sourceType = NewsSourceType.ISNA
                            )
                        },
                        async {
                            fetchRssFeed(
                                url = SNN_RSS_URL,
                                sourceName = SOURCE_NAME_SNN,
                                sourceType = NewsSourceType.SNN
                            )
                        },
                        async {
                            fetchRssFeed(
                                url = MEHR_STUDENT_RSS_URL,
                                sourceName = SOURCE_NAME_MEHR,
                                sourceType = NewsSourceType.MEHR
                            )
                        },
                        async {
                            fetchRssFeed(
                                url = MEHR_HIGHER_ED_RSS_URL,
                                sourceName = SOURCE_NAME_MEHR,
                                sourceType = NewsSourceType.MEHR
                            )
                        },
                        async {
                            fetchRssFeed(
                                url = IRNA_HIGHER_ED_RSS_URL,
                                sourceName = SOURCE_NAME_IRNA,
                                sourceType = NewsSourceType.IRNA
                            )
                        }
                    )
                    val results = jobs.awaitAll()
                    val ok = results.any { it != null }
                    val combined = results.filterNotNull().flatten()
                    ok to combined
                }
            }

            if (!anySucceeded) {
                NewsRefreshResult(succeeded = false, fetchedCount = 0)
            } else {
                val merged = mergeAndSort(fetchedItems)
                val now = System.currentTimeMillis()
                if (merged.isNotEmpty()) {
                    _items.value = merged
                    _lastUpdatedMillis.value = now
                    withContext(Dispatchers.IO) {
                        saveCacheAtomic(NewsCachePayload(lastUpdatedMillis = now, items = merged))
                    }
                } else if (_items.value.isEmpty()) {
                    _lastUpdatedMillis.value = now
                }
                NewsRefreshResult(succeeded = true, fetchedCount = merged.size)
            }
        } finally {
            refreshMutex.unlock()
        }
    }

    override suspend fun toggleBookmark(itemId: String) {
        if (itemId.isBlank()) return
        val updated = synchronized(cacheLock) {
            val current = _bookmarkedIds.value
            val next = if (itemId in current) current - itemId else current + itemId
            _bookmarkedIds.value = next
            next
        }
        withContext(Dispatchers.IO) {
            val target = File(ensureNewsDir(), BOOKMARKS_FILE_NAME)
            writeTextAtomic(target, json.encodeToString(updated.toList()))
        }
    }

    override suspend fun markAsRead(itemId: String) {
        if (itemId.isBlank()) return
        val updated = synchronized(cacheLock) {
            val current = _readIds.value
            if (itemId in current) return
            val next = (current + itemId).toList().takeLast(MAX_READ_IDS).toSet()
            _readIds.value = next
            next
        }
        withContext(Dispatchers.IO) {
            val target = File(ensureNewsDir(), READ_IDS_FILE_NAME)
            writeTextAtomic(target, json.encodeToString(updated.toList()))
        }
    }

    override suspend fun markAllRead() {
        val allIds = _items.value.map { it.id }
        if (allIds.isEmpty()) return
        val updated = synchronized(cacheLock) {
            val next = (_readIds.value + allIds).toList().takeLast(MAX_READ_IDS).toSet()
            _readIds.value = next
            next
        }
        withContext(Dispatchers.IO) {
            val target = File(ensureNewsDir(), READ_IDS_FILE_NAME)
            writeTextAtomic(target, json.encodeToString(updated.toList()))
        }
    }

    private fun fetchCuratedJson(): List<StudentNewsItem>? {
        val raw = fetchHttpsText(CURATED_NEWS_URL, accept = "application/json") ?: return null
        val payload = runCatching { json.decodeFromString<RemoteNewsPayload>(raw) }.getOrNull()
            ?: return null
        val now = System.currentTimeMillis()
        return payload.items.mapNotNull { dto ->
            val title = NewsHtmlSanitizer.toPlainText(dto.title, maxLength = 200)
            if (title.isBlank()) return@mapNotNull null
            val summary = NewsHtmlSanitizer.toPlainText(dto.summary, maxLength = 340)
            val safeUrl = dto.url.trim().takeIf { NewsUrlValidator.isSafeExternalUrl(it) }.orEmpty()
            val category = NewsHtmlSanitizer.toPlainText(dto.category, maxLength = 40)
            val publishedMillis = parseFlexibleDateMillis(dto.publishedAt) ?: now
            val idSeed = dto.id.trim().ifBlank { safeUrl.ifBlank { "UNIMATE:$title" } }
            StudentNewsItem(
                id = stableId(idSeed),
                title = title,
                summary = summary,
                url = safeUrl,
                sourceName = SOURCE_NAME_UNIMATE,
                sourceType = NewsSourceType.UNIMATE,
                publishedAtMillis = publishedMillis,
                category = category,
                isPinned = dto.isPinned
            )
        }
    }

    private fun fetchRssFeed(
        url: String,
        sourceName: String,
        sourceType: NewsSourceType
    ): List<StudentNewsItem>? {
        val xml = fetchHttpsText(url, accept = "application/rss+xml, application/xml, text/xml;q=0.9, */*;q=0.1")
            ?: return null
        return RssFeedParser.parse(
            xmlContent = xml,
            sourceName = sourceName,
            sourceType = sourceType
        )
    }

    private fun fetchHttpsText(initialUrl: String, accept: String): String? {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS + 1) {
            if (!NewsUrlValidator.isAllowedFeedUrl(currentUrl)) return null
            val conn = runCatching {
                (URL(currentUrl).openConnection() as? HttpsURLConnection)?.apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Accept", accept)
                    setRequestProperty("User-Agent", USER_AGENT)
                }
            }.getOrNull() ?: return null

            try {
                val code = conn.responseCode
                if (code in 301..308 && code != 304) {
                    val location = conn.getHeaderField("Location")?.trim().orEmpty()
                    if (location.isEmpty()) return null
                    currentUrl = runCatching { URI(currentUrl).resolve(location).toString() }
                        .getOrNull() ?: return null
                    return@repeat
                }
                if (code !in 200..299) return null
                val input = conn.inputStream ?: return null
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                input.use { stream ->
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_FEED_BYTES) return null
                        output.write(buffer, 0, read)
                    }
                }
                return output.toString(Charsets.UTF_8.name())
            } catch (_: Exception) {
                return null
            } finally {
                conn.disconnect()
            }
        }
        return null
    }

    private fun ensureNewsDir(): File = File(context.filesDir, NEWS_DIR_NAME).apply { mkdirs() }

    private fun saveCacheAtomic(payload: NewsCachePayload) {
        val target = File(ensureNewsDir(), CACHE_FILE_NAME)
        writeTextAtomic(target, json.encodeToString(payload))
    }

    private fun writeTextAtomic(target: File, content: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        runCatching {
            tmp.writeText(content, Charsets.UTF_8)
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }.onFailure {
            runCatching { tmp.delete() }
        }
    }

    private fun parseFlexibleDateMillis(raw: String?): Long? {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty()) return null
        return RssFeedParser.parseDateToMillis(clean)
            ?: runCatching {
                LocalDate.parse(clean).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            }.getOrNull()
    }

    private fun stableId(seed: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val CURATED_NEWS_URL = "https://raw.githubusercontent.com/thepoo7an/Unimate/main/student_news.json"
        const val ISNA_RSS_URL = "https://www.isna.ir/rss/tp/5"
        const val SNN_RSS_URL = "https://snn.ir/fa/rss/11/mostcommented"
        const val MEHR_STUDENT_RSS_URL = "https://www.mehrnews.com/rss/tp/178"
        const val MEHR_HIGHER_ED_RSS_URL = "https://www.mehrnews.com/rss/tp/177"
        const val IRNA_HIGHER_ED_RSS_URL = "https://www.irna.ir/rss/tp/1001931"

        private const val SOURCE_NAME_UNIMATE = "UniMate"
        private const val SOURCE_NAME_ISNA = "ایسنا"
        private const val SOURCE_NAME_SNN = "خبرگزاری دانشجو"
        private const val SOURCE_NAME_MEHR = "خبرگزاری مهر"
        private const val SOURCE_NAME_IRNA = "ایرنا"

        private const val NEWS_DIR_NAME = "news"
        private const val CACHE_FILE_NAME = "cached_news.json"
        private const val BOOKMARKS_FILE_NAME = "bookmarks.json"
        private const val READ_IDS_FILE_NAME = "read_ids.json"
        private const val MAX_READ_IDS = 300
        private const val USER_AGENT = "UniMate/1.0 (+https://github.com/thepoo7an/Unimate)"
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 15_000
        private const val MAX_REDIRECTS = 4
        private const val MAX_FEED_BYTES = 1 * 1024 * 1024 // 1 MB
        private const val STALE_INTERVAL_MS = 30L * 60L * 1000L // 30 minutes
        private const val MAX_CACHED_ITEMS = 80

        /**
         * Deduplicates items by normalized URL (falling back to normalized title) while preferring
         * pinned/curated entries, then sorts pinned items first followed by newest timestamp.
         */
        internal fun mergeAndSort(items: List<StudentNewsItem>): List<StudentNewsItem> {
            val seen = LinkedHashMap<String, StudentNewsItem>()
            for (item in items) {
                val key = dedupeKey(item)
                val existing = seen[key]
                if (existing == null || shouldReplace(existing, item)) {
                    seen[key] = item
                }
            }
            return seen.values
                .sortedWith(
                    compareByDescending<StudentNewsItem> { it.isPinned }
                        .thenByDescending { it.publishedAtMillis }
                )
                .take(MAX_CACHED_ITEMS)
        }

        private fun dedupeKey(item: StudentNewsItem): String {
            val urlNorm = item.url.trim()
                .substringBefore('#')
                .trimEnd('/')
                .lowercase()
            if (urlNorm.isNotEmpty()) return "url:$urlNorm"
            val titleNorm = item.title.trim()
                .lowercase()
                .replace(Regex("\\s+"), " ")
            return "title:$titleNorm"
        }

        private fun shouldReplace(existing: StudentNewsItem, candidate: StudentNewsItem): Boolean {
            if (candidate.isPinned && !existing.isPinned) return true
            if (candidate.sourceType == NewsSourceType.UNIMATE && existing.sourceType != NewsSourceType.UNIMATE) return true
            return candidate.publishedAtMillis > existing.publishedAtMillis
        }
    }
}
