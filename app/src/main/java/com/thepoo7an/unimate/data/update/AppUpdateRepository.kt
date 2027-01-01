package com.thepoo7an.unimate.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.thepoo7an.unimate.BuildConfig
import com.thepoo7an.unimate.data.catalog.MajorCatalogRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.HttpsURLConnection

private const val TAG = "AppUpdateRepository"
private const val LATEST_RELEASE_API = "https://api.github.com/repos/thepoo7an/Unimate/releases/latest"
private const val REMOTE_CONFIG_URL = "https://raw.githubusercontent.com/thepoo7an/Unimate/main/remote_config.json"
private const val REMOTE_CATALOG_URL = "https://raw.githubusercontent.com/thepoo7an/Unimate/main/app/src/main/assets/major_charts.json"
const val RELEASES_PAGE_URL = "https://github.com/thepoo7an/Unimate/releases/latest"

private const val CONNECT_TIMEOUT_MS = 10_000
private const val READ_TIMEOUT_MS = 20_000
private const val MAX_REDIRECTS = 5
private const val MAX_JSON_BYTES = 2 * 1024 * 1024 // 2 MB
private const val MAX_APK_BYTES = 150L * 1024L * 1024L // 150 MB
private const val AUTO_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L // 6 hours
private const val UPDATES_CACHE_DIR = "updates"
private const val UPDATE_APK_NAME = "unimate-update.apk"

/**
 * Handles privacy-respecting GitHub Releases updates (with mandatory SHA-256 verification before
 * installing) plus data-only JSON syncing for `remote_config.json` and `major_charts.json`.
 *
 * No student data, identifiers, or telemetry are ever sent; no executable code is loaded dynamically.
 */
@Singleton
class AppUpdateRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val updateStore: AppUpdateStore,
    private val majorCatalogRepository: MajorCatalogRepository
) : AppUpdateGateway {
    private val json = Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow<ApkUpdateState>(ApkUpdateState.Idle)
    override val state: StateFlow<ApkUpdateState> = _state.asStateFlow()

    override val prefs: Flow<AppUpdatePrefs> = updateStore.prefs

    override suspend fun setOnlineUpdatesEnabled(enabled: Boolean) {
        updateStore.setOnlineUpdatesEnabled(enabled)
        if (!enabled) {
            _state.value = ApkUpdateState.Idle
        }
    }

    override suspend fun dismissAnnouncement(id: String) {
        updateStore.dismissAnnouncement(id)
    }

    /** Runs a quiet check at startup only if enabled and the last check is older than 6 hours. */
    override suspend fun checkSilentlyIfDue() {
        val currentPrefs = updateStore.prefs.first()
        if (!currentPrefs.onlineUpdatesEnabled) return
        val last = currentPrefs.lastCheckedAt ?: 0L
        if (System.currentTimeMillis() - last < AUTO_CHECK_INTERVAL_MS) return
        checkForUpdatesAndSync(manual = false)
    }

    override suspend fun checkForUpdatesAndSync(manual: Boolean) {
        if (_state.value is ApkUpdateState.Downloading || _state.value is ApkUpdateState.Checking) return
        if (!manual && !updateStore.prefs.first().onlineUpdatesEnabled) return

        _state.value = ApkUpdateState.Checking
        val result = withContext(Dispatchers.IO) {
            val catalogSynced = syncRemoteConfigAndCatalog()
            val releaseOutcome = fetchLatestRelease()
            releaseOutcome to catalogSynced
        }

        val (releaseOutcome, catalogSynced) = result
        updateStore.recordCheckTimestamp(System.currentTimeMillis())

        when (releaseOutcome) {
            is ReleaseFetchResult.Found -> {
                val release = releaseOutcome.release
                val currentVersion = BuildConfig.VERSION_NAME
                if (UpdateVersionComparator.isNewer(release.tagName, currentVersion)) {
                    val apkAsset = pickBestApkAsset(release.assets)
                    val checksumAsset = release.assets.firstOrNull {
                        it.name.equals("SHA256SUMS.txt", ignoreCase = true)
                    }
                    if (apkAsset != null && AllowedHostValidator.isAllowedHttpsUrl(apkAsset.browserDownloadUrl)) {
                        val safeHtmlUrl = release.htmlUrl.takeIf { AllowedHostValidator.isAllowedHttpsUrl(it) }
                            ?: RELEASES_PAGE_URL
                        val safeChecksumUrl = checksumAsset?.browserDownloadUrl
                            ?.takeIf { AllowedHostValidator.isAllowedHttpsUrl(it) }
                        _state.value = ApkUpdateState.UpdateAvailable(
                            AvailableUpdate(
                                versionName = UpdateVersionComparator.normalize(release.tagName),
                                releaseTitle = release.name.ifBlank { release.tagName },
                                changelog = release.body.trim().take(2000),
                                htmlUrl = safeHtmlUrl,
                                apkName = apkAsset.name,
                                apkDownloadUrl = apkAsset.browserDownloadUrl,
                                apkSizeBytes = apkAsset.size,
                                checksumFileUrl = safeChecksumUrl
                            )
                        )
                    } else {
                        _state.value = ApkUpdateState.UpToDate(currentVersion, catalogSynced)
                    }
                } else {
                    _state.value = ApkUpdateState.UpToDate(currentVersion, catalogSynced)
                }
            }
            is ReleaseFetchResult.Failed -> {
                if (manual) {
                    _state.value = ApkUpdateState.Error(
                        message = releaseOutcome.reason,
                        fallbackUrl = RELEASES_PAGE_URL
                    )
                } else {
                    _state.value = ApkUpdateState.Idle
                }
            }
        }
    }

    override suspend fun downloadAndVerifyUpdate(update: AvailableUpdate) {
        if (_state.value is ApkUpdateState.Downloading) return
        val checksumUrl = update.checksumFileUrl
        if (checksumUrl.isNullOrBlank() || !AllowedHostValidator.isAllowedHttpsUrl(checksumUrl)) {
            _state.value = ApkUpdateState.ChecksumMissing(update)
            return
        }

        _state.value = ApkUpdateState.Downloading(update, progressPercent = 0)
        val outcome = withContext(Dispatchers.IO) {
            runCatching {
                val checksumText = fetchText(checksumUrl, accept = "text/plain")
                    ?: return@runCatching DownloadOutcome.ChecksumMissing
                val expectedHash = Sha256ChecksumParser.findExpectedHash(checksumText, update.apkName)
                    ?: return@runCatching DownloadOutcome.ChecksumMissing

                val targetDir = File(context.cacheDir, UPDATES_CACHE_DIR).apply { mkdirs() }
                val tmpFile = File(targetDir, "$UPDATE_APK_NAME.part")
                val outFile = File(targetDir, UPDATE_APK_NAME)
                if (tmpFile.exists()) tmpFile.delete()
                if (outFile.exists()) outFile.delete()

                val digest = MessageDigest.getInstance("SHA-256")
                val conn = openAllowlistedConnection(update.apkDownloadUrl, accept = "application/vnd.android.package-archive")
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        throw IllegalStateException("خطای ارتباط با سرور (کد $code)")
                    }
                    val totalBytes = conn.contentLengthLong.takeIf { it > 0 } ?: update.apkSizeBytes
                    var downloaded = 0L
                    var lastReportedPct = -1
                    conn.inputStream.use { input ->
                        FileOutputStream(tmpFile).use { output ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                downloaded += read
                                if (downloaded > MAX_APK_BYTES) {
                                    throw IllegalStateException("حجم فایل به‌روزرسانی بیش از حد مجاز است.")
                                }
                                digest.update(buf, 0, read)
                                output.write(buf, 0, read)
                                if (totalBytes > 0) {
                                    val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99)
                                    if (pct != lastReportedPct) {
                                        lastReportedPct = pct
                                        _state.value = ApkUpdateState.Downloading(update, pct)
                                    }
                                }
                            }
                        }
                    }
                } finally {
                    conn.disconnect()
                }

                val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actualHash.equals(expectedHash, ignoreCase = true)) {
                    tmpFile.delete()
                    return@runCatching DownloadOutcome.ChecksumMismatch
                }
                if (!tmpFile.renameTo(outFile)) {
                    tmpFile.copyTo(outFile, overwrite = true)
                    tmpFile.delete()
                }
                DownloadOutcome.Verified(outFile)
            }.getOrElse { e ->
                Log.w(TAG, "APK download failed", e)
                DownloadOutcome.Error(e.localizedMessage ?: e.javaClass.simpleName)
            }
        }

        _state.value = when (outcome) {
            is DownloadOutcome.Verified -> ApkUpdateState.ReadyToInstall(update, outcome.file)
            DownloadOutcome.ChecksumMissing -> ApkUpdateState.ChecksumMissing(update)
            DownloadOutcome.ChecksumMismatch -> ApkUpdateState.Error(
                message = "تأیید اصالت فایل (SHA-256) ناموفق بود و دانلود برای امنیت لغو شد.",
                fallbackUrl = update.htmlUrl
            )
            is DownloadOutcome.Error -> ApkUpdateState.Error(
                message = outcome.reason,
                fallbackUrl = update.htmlUrl
            )
        }
    }

    /** Launches Android's system package installer (or the permission prompt on Android 8+). */
    override fun launchInstaller(apkFile: File): InstallLaunchResult {
        if (!apkFile.exists()) return InstallLaunchResult.FileMissing
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return runCatching {
                context.startActivity(permIntent)
                InstallLaunchResult.NeedsUnknownSourcesPermission
            }.getOrElse { InstallLaunchResult.Failed }
        }

        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            InstallLaunchResult.Launched
        }.getOrElse { e ->
            Log.e(TAG, "Failed launching APK installer", e)
            InstallLaunchResult.Failed
        }
    }

    override fun openReleasesPage(url: String) {
        val safeUrl = url.takeIf { AllowedHostValidator.isAllowedHttpsUrl(it) } ?: RELEASES_PAGE_URL
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private suspend fun syncRemoteConfigAndCatalog(): Boolean {
        val configRaw = runCatching { fetchText(REMOTE_CONFIG_URL, accept = "application/json") }.getOrNull()
        if (configRaw != null) {
            val parsed = runCatching { json.decodeFromString<RemoteConfigPayload>(configRaw) }.getOrNull()
            if (parsed != null && parsed.schemaVersion >= 1) {
                updateStore.saveRemoteConfigJson(configRaw)
            }
        }
        val catalogRaw = runCatching { fetchText(REMOTE_CATALOG_URL, accept = "application/json") }.getOrNull()
        if (catalogRaw != null) {
            val updated = majorCatalogRepository.saveRemoteCatalog(catalogRaw)
            if (updated) {
                updateStore.recordCatalogSynced(System.currentTimeMillis())
                return true
            }
        }
        return false
    }

    private fun fetchLatestRelease(): ReleaseFetchResult = runCatching {
        val raw = fetchText(LATEST_RELEASE_API, accept = "application/vnd.github+json")
            ?: return ReleaseFetchResult.Failed("دریافت اطلاعات نسخه جدید از گیت‌هاب انجام نشد.")
        val dto = json.decodeFromString<GitHubReleaseDto>(raw)
        if (dto.draft || dto.tagName.isBlank()) {
            ReleaseFetchResult.Failed("هنوز نسخه منتشرشده‌ای یافت نشد.")
        } else {
            ReleaseFetchResult.Found(dto)
        }
    }.getOrElse { e ->
        Log.w(TAG, "Failed checking GitHub Releases", e)
        ReleaseFetchResult.Failed(e.localizedMessage ?: "خطا در اتصال به شبکه")
    }

    private fun pickBestApkAsset(assets: List<GitHubReleaseAssetDto>): GitHubReleaseAssetDto? =
        selectBestApkAsset(assets, Build.SUPPORTED_ABIS?.toList().orEmpty())

    private fun fetchText(rawUrl: String, accept: String): String? {
        val conn = openAllowlistedConnection(rawUrl, accept)
        return try {
            val code = conn.responseCode
            if (code !in 200..299) return null
            conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_JSON_BYTES) return null
                    out.write(buf, 0, read)
                }
                out.toString(Charsets.UTF_8.name())
            }
        } finally {
            conn.disconnect()
        }
    }

    /** Opens an HTTPS connection while verifying every redirect against [AllowedHostValidator]. */
    private fun openAllowlistedConnection(initialUrl: String, accept: String): HttpsURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS + 1) {
            require(AllowedHostValidator.isAllowedHttpsUrl(currentUrl)) {
                "نشانی به‌روزرسانی مجاز نیست."
            }
            val conn = (URL(currentUrl).openConnection() as HttpsURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty("Accept", accept)
                setRequestProperty("User-Agent", "UniMate-Android/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val next = conn.getHeaderField("Location")
                conn.disconnect()
                require(!next.isNullOrBlank()) { "پاسخ تغییر مسیر معتبر نیست." }
                currentUrl = URI(currentUrl).resolve(next.trim()).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("تعداد تغییر مسیرهای اتصال به گیت‌هاب بیش از حد مجاز بود.")
    }

    private sealed interface ReleaseFetchResult {
        data class Found(val release: GitHubReleaseDto) : ReleaseFetchResult
        data class Failed(val reason: String) : ReleaseFetchResult
    }

    private sealed interface DownloadOutcome {
        data class Verified(val file: File) : DownloadOutcome
        data object ChecksumMissing : DownloadOutcome
        data object ChecksumMismatch : DownloadOutcome
        data class Error(val reason: String) : DownloadOutcome
    }

    companion object {
        private val ABI_TOKENS = listOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86", "arm64", "armv7")

        /**
         * Selects the smallest compatible release APK for the current device using [supportedAbis]
         * in priority order, falling back to `universal`, then an untagged single APK.
         * Never selects a mismatched architecture APK when a universal or untagged APK is missing.
         */
        internal fun selectBestApkAsset(
            assets: List<GitHubReleaseAssetDto>,
            supportedAbis: List<String>
        ): GitHubReleaseAssetDto? {
            val apks = assets.filter {
                it.name.endsWith(".apk", ignoreCase = true) &&
                    !it.name.contains("debug", ignoreCase = true)
            }
            if (apks.isEmpty()) return null

            for (rawAbi in supportedAbis) {
                val abi = rawAbi.trim().lowercase()
                val match = apks.firstOrNull { assetMatchesAbi(it.name, abi) }
                if (match != null) return match
            }

            apks.firstOrNull { it.name.contains("universal", ignoreCase = true) }?.let { return it }

            return apks.firstOrNull { asset ->
                val lower = asset.name.lowercase()
                ABI_TOKENS.none { token -> lower.contains(token) }
            }
        }

        private fun assetMatchesAbi(fileName: String, abi: String): Boolean {
            val lower = fileName.lowercase()
            return when (abi) {
                "arm64-v8a" -> lower.contains("arm64-v8a") || lower.contains("arm64")
                "armeabi-v7a" -> lower.contains("armeabi-v7a") || lower.contains("armv7")
                "x86_64" -> lower.contains("x86_64")
                // Guard against matching "x86" inside "x86_64".
                "x86" -> lower.contains("x86") && !lower.contains("x86_64")
                else -> false
            }
        }
    }
}

enum class InstallLaunchResult {
    Launched,
    NeedsUnknownSourcesPermission,
    FileMissing,
    Failed
}
