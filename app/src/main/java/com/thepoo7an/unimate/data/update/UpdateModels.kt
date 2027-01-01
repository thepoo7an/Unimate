package com.thepoo7an.unimate.data.update

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.File
import java.net.URI

/** Subset of GitHub Releases API response for `/repos/{owner}/{repo}/releases/latest`. */
@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubReleaseAssetDto> = emptyList()
)

@Serializable
data class GitHubReleaseAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val browserDownloadUrl: String = ""
)

/**
 * Data-only remote configuration JSON (no executable code).
 * Allows toggling pre-built features, posting announcements, and signaling updated major charts.
 */
@Serializable
data class RemoteConfigPayload(
    val schemaVersion: Int = 1,
    val announcementId: String = "",
    val announcementFa: String = "",
    val announcementEn: String = "",
    val minRecommendedVersion: String = "",
    val catalogVersion: Int = 0,
    val featureFlags: Map<String, Boolean> = emptyMap(),
    val updatedAt: String = ""
)

data class AvailableUpdate(
    val versionName: String,
    val releaseTitle: String,
    val changelog: String,
    val htmlUrl: String,
    val apkName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val checksumFileUrl: String?
)

sealed interface ApkUpdateState {
    data object Idle : ApkUpdateState
    data object Checking : ApkUpdateState
    data class UpToDate(val currentVersion: String, val catalogUpdated: Boolean) : ApkUpdateState
    data class UpdateAvailable(val update: AvailableUpdate) : ApkUpdateState
    data class Downloading(val update: AvailableUpdate, val progressPercent: Int) : ApkUpdateState
    data class ReadyToInstall(val update: AvailableUpdate, val apkFile: File) : ApkUpdateState
    data class ChecksumMissing(val update: AvailableUpdate) : ApkUpdateState
    data class Error(val message: String, val fallbackUrl: String? = null) : ApkUpdateState
}

/** Strict allowlist for HTTPS update and data sync URLs. */
object AllowedHostValidator {
    private val ALLOWED_HOSTS = setOf(
        "api.github.com",
        "github.com",
        "raw.githubusercontent.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com"
    )

    fun isAllowedHttpsUrl(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        return host in ALLOWED_HOSTS
    }
}

/** Pure-Kotlin semantic version comparator (`1.2.0`, `v1.3.1`, `1.4.0-rc.1`). */
object UpdateVersionComparator {

    fun normalize(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").substringBefore('+').substringBefore('-')

    /** Returns `> 0` when [candidate] is newer than [current]. */
    fun compare(candidate: String, current: String): Int {
        val a = normalize(candidate).split('.').map { it.toIntOrNull() ?: 0 }
        val b = normalize(current).split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(a.size, b.size, 3)
        for (i in 0 until maxLen) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    fun isNewer(candidate: String, current: String): Boolean = compare(candidate, current) > 0
}

/** Parses standard `SHA256SUMS.txt` lines (`<64-hex>  <filename>` or `<64-hex> *<filename>`). */
object Sha256ChecksumParser {
    private val LINE_REGEX = Regex("^([0-9a-fA-F]{64})\\s+\\*?(.+)$")

    fun findExpectedHash(checksumsContent: String, targetFileName: String): String? {
        val wantedBase = targetFileName.substringAfterLast('/').trim()
        for (rawLine in checksumsContent.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            val match = LINE_REGEX.matchEntire(line) ?: continue
            val hash = match.groupValues[1].lowercase()
            val file = match.groupValues[2].trim().substringAfterLast('/')
            if (file.equals(wantedBase, ignoreCase = true)) {
                return hash
            }
        }
        return null
    }
}
