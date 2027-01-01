package com.thepoo7an.unimate.data.news

import kotlinx.serialization.Serializable
import java.net.URI

@Serializable
enum class NewsSourceType {
    UNIMATE,
    ISNA,
    SNN,
    MEHR,
    IRNA
}

enum class NewsFilter {
    ALL,
    UNIMATE,
    ISNA,
    SNN,
    MEHR,
    IRNA,
    BOOKMARKED
}

@Serializable
data class StudentNewsItem(
    val id: String,
    val title: String,
    val summary: String = "",
    val url: String = "",
    val sourceName: String,
    val sourceType: NewsSourceType,
    val publishedAtMillis: Long = 0L,
    val category: String = "",
    val isPinned: Boolean = false
)

@Serializable
data class NewsCachePayload(
    val schemaVersion: Int = 1,
    val lastUpdatedMillis: Long = 0L,
    val items: List<StudentNewsItem> = emptyList()
)

@Serializable
data class RemoteNewsPayload(
    val schemaVersion: Int = 1,
    val updatedAt: String = "",
    val items: List<RemoteNewsItemDto> = emptyList()
)

@Serializable
data class RemoteNewsItemDto(
    val id: String = "",
    val title: String = "",
    val summary: String = "",
    val url: String = "",
    val category: String = "",
    val publishedAt: String = "",
    val isPinned: Boolean = false
)

/** Strict HTTPS allowlist for student news feeds and clickable article links. */
object NewsUrlValidator {
    private val ALLOWED_HOSTS = setOf(
        "raw.githubusercontent.com",
        "github.com",
        "isna.ir",
        "www.isna.ir",
        "snn.ir",
        "www.snn.ir",
        "msrt.ir",
        "www.msrt.ir",
        "sanjesh.org",
        "www.sanjesh.org",
        "mehrnews.com",
        "www.mehrnews.com",
        "irna.ir",
        "www.irna.ir"
    )

    fun isAllowedFeedUrl(rawUrl: String): Boolean = isSafeExternalUrl(rawUrl)

    fun isSafeExternalUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        return host in ALLOWED_HOSTS
    }
}

/** Strips HTML tags/scripts and decodes common entities into plain text for safe Compose rendering. */
object NewsHtmlSanitizer {
    private val SCRIPT_STYLE_REGEX = Regex("<(script|style)[^>]*>[\\s\\S]*?</\\1>", RegexOption.IGNORE_CASE)
    private val TAG_REGEX = Regex("<[^>]+>")
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val NUMERIC_ENTITY_REGEX = Regex("&#(\\d+);")
    private val HEX_ENTITY_REGEX = Regex("&#x([0-9a-fA-F]+);")

    fun toPlainText(raw: String, maxLength: Int = 420): String {
        if (raw.isBlank()) return ""
        var text = SCRIPT_STYLE_REGEX.replace(raw, " ")
        text = TAG_REGEX.replace(text, " ")
        text = decodeEntities(text)
        text = WHITESPACE_REGEX.replace(text, " ").trim()
        return if (text.length > maxLength) text.take(maxLength - 1).trimEnd() + "…" else text
    }

    private fun decodeEntities(input: String): String {
        var out = input
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#39;", "'")
            .replace("&zwnj;", "\u200c")
            .replace("&laquo;", "«")
            .replace("&raquo;", "»")
            .replace("&ndash;", "–")
            .replace("&mdash;", "—")
        out = NUMERIC_ENTITY_REGEX.replace(out) { m ->
            val code = m.groupValues[1].toIntOrNull()
            if (code != null && code in 32..0x10FFFF) String(Character.toChars(code)) else " "
        }
        out = HEX_ENTITY_REGEX.replace(out) { m ->
            val code = m.groupValues[1].toIntOrNull(16)
            if (code != null && code in 32..0x10FFFF) String(Character.toChars(code)) else " "
        }
        return out
    }
}
