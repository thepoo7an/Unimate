package com.thepoo7an.unimate

import com.thepoo7an.unimate.data.news.NewsFilter
import com.thepoo7an.unimate.data.news.NewsSourceType
import com.thepoo7an.unimate.data.news.NewsUrlValidator
import com.thepoo7an.unimate.data.news.RssFeedParser
import com.thepoo7an.unimate.data.news.StudentNewsItem
import com.thepoo7an.unimate.data.news.StudentNewsRepository
import com.thepoo7an.unimate.presentation.news.StudentNewsViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudentNewsTest {

    @Test
    fun parseRss2_sanitizesHtmlAndDecodesEntities() {
        val rss = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
              <channel>
                <title>Academic Feed</title>
                <item>
                  <title>&laquo;زمان&zwnj;بندی انتخاب واحد&raquo; &amp; حذف&zwnj;و&zwnj;اضافه</title>
                  <link>https://www.isna.ir/news/123456</link>
                  <description><![CDATA[<script>alert(1)</script><p>متن <b>تستی</b> خبر &#39;دانشجویی&#39;</p>]]></description>
                  <pubDate>Wed, 01 Jan 2025 08:30:00 +0000</pubDate>
                  <category>دانشگاه</category>
                </item>
                <item>
                  <title>لینک نامعتبر</title>
                  <link>http://untrusted.example.com/news</link>
                  <description>توضیح کوتاه</description>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val items = RssFeedParser.parse(rss, sourceName = "ایسنا", sourceType = NewsSourceType.ISNA, fallbackNowMillis = 1000L)
        assertEquals(2, items.size)

        val first = items[0]
        assertEquals("«زمان\u200cبندی انتخاب واحد» & حذف\u200cو\u200cاضافه", first.title)
        assertEquals("https://www.isna.ir/news/123456", first.url)
        assertFalse(first.summary.contains("script"))
        assertFalse(first.summary.contains("alert"))
        assertTrue(first.summary.contains("متن تستی خبر 'دانشجویی'"))
        assertEquals("دانشگاه", first.category)
        assertTrue(first.publishedAtMillis > 1_700_000_000_000L)

        // Untrusted / non-HTTPS link must be stripped.
        assertEquals("", items[1].url)
        assertEquals(1000L, items[1].publishedAtMillis)
    }

    @Test
    fun parseAtom_extractsHrefAndIsoDate() {
        val atom = """
            <?xml version="1.0" encoding="UTF-8"?>
            <feed xmlns="http://www.w3.org/2005/Atom">
              <entry>
                <id>tag:snn.ir,2025:42</id>
                <title>اطلاعیه خوابگاه‌ها</title>
                <link href="https://snn.ir/fa/news/42" />
                <summary><![CDATA[جزئیات <i>اسکان</i> دانشجویی]]></summary>
                <updated>2025-05-10T10:00:00Z</updated>
              </entry>
            </feed>
        """.trimIndent()

        val items = RssFeedParser.parse(atom, sourceName = "خبرگزاری دانشجو", sourceType = NewsSourceType.SNN)
        assertEquals(1, items.size)
        assertEquals("اطلاعیه خوابگاه‌ها", items[0].title)
        assertEquals("https://snn.ir/fa/news/42", items[0].url)
        assertEquals("جزئیات اسکان دانشجویی", items[0].summary)
        assertTrue(items[0].publishedAtMillis > 1_700_000_000_000L)
    }

    @Test
    fun parseRss_rejectsDoctypeXxePayload() {
        val xxe = """
            <?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE rss [
              <!ENTITY xxe SYSTEM "file:///etc/passwd">
            ]>
            <rss version="2.0">
              <channel>
                <item>
                  <title>&xxe;</title>
                  <link>https://www.isna.ir/news/1</link>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val items = RssFeedParser.parse(xxe, sourceName = "ایسنا", sourceType = NewsSourceType.ISNA)
        assertTrue(items.isEmpty())
    }

    @Test
    fun urlValidator_enforcesHttpsAllowlist() {
        assertTrue(NewsUrlValidator.isSafeExternalUrl("https://raw.githubusercontent.com/thepoo7an/Unimate/main/student_news.json"))
        assertTrue(NewsUrlValidator.isSafeExternalUrl("https://www.isna.ir/rss/tp/5"))
        assertTrue(NewsUrlValidator.isSafeExternalUrl("https://snn.ir/fa/news/100"))
        assertTrue(NewsUrlValidator.isSafeExternalUrl("https://github.com/thepoo7an/Unimate"))

        assertFalse(NewsUrlValidator.isSafeExternalUrl("http://www.isna.ir/rss/tp/5"))
        assertFalse(NewsUrlValidator.isSafeExternalUrl("javascript:alert(1)"))
        assertFalse(NewsUrlValidator.isSafeExternalUrl("file:///data/local/tmp"))
        assertFalse(NewsUrlValidator.isSafeExternalUrl("https://evil.example.com/feed"))
        assertFalse(NewsUrlValidator.isSafeExternalUrl(""))
    }

    @Test
    fun mergeAndSort_deduplicatesAndPutsPinnedFirst() {
        val olderIsna = StudentNewsItem(
            id = "1",
            title = "خبر تکراری",
            url = "https://www.isna.ir/news/99/",
            sourceName = "ایسنا",
            sourceType = NewsSourceType.ISNA,
            publishedAtMillis = 100L
        )
        val pinnedCurated = StudentNewsItem(
            id = "2",
            title = "خبر تکراری منتخب",
            url = "https://www.isna.ir/news/99#top",
            sourceName = "UniMate",
            sourceType = NewsSourceType.UNIMATE,
            publishedAtMillis = 90L,
            isPinned = true
        )
        val newerSnn = StudentNewsItem(
            id = "3",
            title = "خبر جدیدتر",
            url = "https://snn.ir/fa/news/100",
            sourceName = "خبرگزاری دانشجو",
            sourceType = NewsSourceType.SNN,
            publishedAtMillis = 500L
        )
        val olderUnpinned = StudentNewsItem(
            id = "4",
            title = "خبر قدیمی‌تر",
            url = "https://www.isna.ir/news/50",
            sourceName = "ایسنا",
            sourceType = NewsSourceType.ISNA,
            publishedAtMillis = 200L
        )

        val merged = StudentNewsRepository.mergeAndSort(listOf(olderIsna, olderUnpinned, newerSnn, pinnedCurated))
        assertEquals(3, merged.size)
        assertEquals("2", merged[0].id)
        assertEquals("3", merged[1].id)
        assertEquals("4", merged[2].id)
    }

    @Test
    fun viewModelFilterItems_filtersBySourceBookmarkAndSearch() {
        val a = StudentNewsItem("a", "تقویم آموزشی بهار", "جزئیات ثبت‌نام", "", "UniMate", NewsSourceType.UNIMATE, 300L)
        val b = StudentNewsItem("b", "نتایج ارشد", "اعلام شد", "", "ایسنا", NewsSourceType.ISNA, 200L)
        val c = StudentNewsItem("c", "وام دانشجویی", "تسهیلات صندوق رفاه", "", "خبرگزاری دانشجو", NewsSourceType.SNN, 100L)
        val d = StudentNewsItem("d", "فراخوان المپیاد", "ثبت‌نام آغاز شد", "", "خبرگزاری مهر", NewsSourceType.MEHR, 90L)
        val e = StudentNewsItem("e", "آیین‌نامه جدید آموزشی", "ابلاغ وزارت علوم", "", "ایرنا", NewsSourceType.IRNA, 80L)
        val all = listOf(a, b, c, d, e)

        assertEquals(listOf(b), StudentNewsViewModel.filterItems(all, emptySet(), NewsFilter.ISNA, ""))
        assertEquals(listOf(d), StudentNewsViewModel.filterItems(all, emptySet(), NewsFilter.MEHR, ""))
        assertEquals(listOf(e), StudentNewsViewModel.filterItems(all, emptySet(), NewsFilter.IRNA, ""))
        assertEquals(listOf(a, c), StudentNewsViewModel.filterItems(all, setOf("a", "c"), NewsFilter.BOOKMARKED, ""))
        assertEquals(listOf(c), StudentNewsViewModel.filterItems(all, emptySet(), NewsFilter.ALL, "رفاه"))
    }
}
