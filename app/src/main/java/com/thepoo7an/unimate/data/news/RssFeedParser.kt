package com.thepoo7an.unimate.data.news

import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import java.io.StringReader
import java.security.MessageDigest
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Pure-Kotlin RSS 2.0 / Atom parser hardened against XXE attacks.
 * Sanitizes HTML snippets and validates every item URL against [NewsUrlValidator].
 */
object RssFeedParser {

    private const val MAX_ITEMS_PER_FEED = 25

    fun parse(
        xmlContent: String,
        sourceName: String,
        sourceType: NewsSourceType,
        fallbackNowMillis: Long = System.currentTimeMillis()
    ): List<StudentNewsItem> {
        if (xmlContent.isBlank()) return emptyList()
        val normalizedXml = normalizeHtmlNamedEntities(xmlContent)
        val factory = createHardenedFactory()
        val document = runCatching {
            factory.newDocumentBuilder().parse(InputSource(StringReader(normalizedXml)))
        }.getOrNull() ?: return emptyList()

        val root = document.documentElement ?: return emptyList()
        val items = mutableListOf<StudentNewsItem>()

        val rssItems = root.getElementsByTagName("item")
        if (rssItems.length > 0) {
            val count = minOf(rssItems.length, MAX_ITEMS_PER_FEED)
            for (i in 0 until count) {
                val node = rssItems.item(i) as? Element ?: continue
                parseRssItem(node, sourceName, sourceType, fallbackNowMillis)?.let(items::add)
            }
            return items
        }

        // Fallback for Atom feeds.
        val atomEntries = root.getElementsByTagName("entry")
        val count = minOf(atomEntries.length, MAX_ITEMS_PER_FEED)
        for (i in 0 until count) {
            val node = atomEntries.item(i) as? Element ?: continue
            parseAtomEntry(node, sourceName, sourceType, fallbackNowMillis)?.let(items::add)
        }
        return items
    }

    private fun parseRssItem(
        el: Element,
        sourceName: String,
        sourceType: NewsSourceType,
        fallbackNowMillis: Long
    ): StudentNewsItem? {
        val rawTitle = childText(el, "title") ?: return null
        val title = NewsHtmlSanitizer.toPlainText(rawTitle, maxLength = 200)
        if (title.isBlank()) return null

        val rawLink = childText(el, "link").orEmpty().trim()
        val safeUrl = rawLink.takeIf { NewsUrlValidator.isSafeExternalUrl(it) }.orEmpty()
        val rawDesc = childText(el, "description").orEmpty()
        val summary = NewsHtmlSanitizer.toPlainText(rawDesc, maxLength = 340)
        val rawDate = childText(el, "pubDate") ?: childText(el, "dc:date")
        val publishedMillis = parseDateToMillis(rawDate) ?: fallbackNowMillis
        val category = NewsHtmlSanitizer.toPlainText(childText(el, "category").orEmpty(), maxLength = 40)
        val rawId = childText(el, "guid") ?: safeUrl.ifBlank { "$sourceType:$title" }

        return StudentNewsItem(
            id = stableId(rawId),
            title = title,
            summary = summary,
            url = safeUrl,
            sourceName = sourceName,
            sourceType = sourceType,
            publishedAtMillis = publishedMillis,
            category = category
        )
    }

    private fun parseAtomEntry(
        el: Element,
        sourceName: String,
        sourceType: NewsSourceType,
        fallbackNowMillis: Long
    ): StudentNewsItem? {
        val rawTitle = childText(el, "title") ?: return null
        val title = NewsHtmlSanitizer.toPlainText(rawTitle, maxLength = 200)
        if (title.isBlank()) return null

        val rawLink = extractAtomLink(el).orEmpty().trim()
        val safeUrl = rawLink.takeIf { NewsUrlValidator.isSafeExternalUrl(it) }.orEmpty()
        val rawDesc = childText(el, "summary") ?: childText(el, "content").orEmpty()
        val summary = NewsHtmlSanitizer.toPlainText(rawDesc, maxLength = 340)
        val rawDate = childText(el, "updated") ?: childText(el, "published")
        val publishedMillis = parseDateToMillis(rawDate) ?: fallbackNowMillis
        val rawId = childText(el, "id") ?: safeUrl.ifBlank { "$sourceType:$title" }

        return StudentNewsItem(
            id = stableId(rawId),
            title = title,
            summary = summary,
            url = safeUrl,
            sourceName = sourceName,
            sourceType = sourceType,
            publishedAtMillis = publishedMillis
        )
    }

    private fun extractAtomLink(el: Element): String? {
        val links = el.getElementsByTagName("link")
        for (i in 0 until links.length) {
            val link = links.item(i) as? Element ?: continue
            val href = link.getAttribute("href")
            if (!href.isNullOrBlank()) return href
        }
        return childText(el, "link")
    }

    private fun childText(parent: Element, tagName: String): String? {
        val nodes = parent.getElementsByTagName(tagName)
        if (nodes.length == 0) return null
        val node = nodes.item(0) ?: return null
        val sb = StringBuilder()
        var child: Node? = node.firstChild
        while (child != null) {
            sb.append(child.nodeValue.orEmpty())
            child = child.nextSibling
        }
        val text = sb.toString().trim()
        return text.ifEmpty { node.textContent?.trim()?.takeIf { it.isNotEmpty() } }
    }

    internal fun parseDateToMillis(raw: String?): Long? {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty()) return null
        return runCatching { ZonedDateTime.parse(clean, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(clean).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching { Instant.parse(clean).toEpochMilli() }.getOrNull()
            ?: runCatching {
                val rfcNoComma = DateTimeFormatter.ofPattern("EEE dd MMM yyyy HH:mm:ss Z", Locale.ROOT)
                ZonedDateTime.parse(clean, rfcNoComma).toInstant().toEpochMilli()
            }.getOrNull()
    }

    private fun stableId(seed: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    private fun normalizeHtmlNamedEntities(xml: String): String =
        xml.replace("&nbsp;", "&#160;")
            .replace("&zwnj;", "&#8204;")
            .replace("&zwj;", "&#8205;")
            .replace("&laquo;", "&#171;")
            .replace("&raquo;", "&#187;")
            .replace("&ndash;", "&#8211;")
            .replace("&mdash;", "&#8212;")
            .replace("&lsquo;", "&#8216;")
            .replace("&rsquo;", "&#8217;")
            .replace("&ldquo;", "&#8220;")
            .replace("&rdquo;", "&#8221;")
            .replace("&hellip;", "&#8230;")

    private fun createHardenedFactory(): DocumentBuilderFactory =
        DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            isExpandEntityReferences = false
            isValidating = false
            runCatching { setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
            runCatching { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
        }
}
