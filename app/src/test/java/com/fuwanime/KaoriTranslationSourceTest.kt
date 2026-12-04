package com.fuwanime

import android.app.Application
import com.fuwanime.data.novel.KaoriParser
import com.fuwanime.data.novel.KaoriTranslationSource
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class KaoriTranslationSourceTest {
    private val feedJson = """
        {
          "feed": {
            "category": [
              {"term": "Isekai Doraku ni Akitara"},
              {"term": "Magical Explorer"}
            ],
            "entry": [
              {
                "title": {"${'$'}t": "Isekai Doraku ni Akitara LN Bahasa Indonesia"},
                "published": {"${'$'}t": "2026-11-01T10:00:00Z"},
                "category": [{"term": "Isekai Doraku ni Akitara"}],
                "media${'$'}thumbnail": {"url": "https://blogger.googleusercontent.com/img/s72-c/cover.jpg"},
                "link": [{"rel": "alternate", "href": "https://kaoritranslation.blogspot.com/2026/11/isekai-doraku-toc.html"}]
              }
            ]
          }
        }
    """.trimIndent()

    @Test
    fun parsesLabelsAndUpgradesThumbnail() {
        val labels = KaoriParser.parseFeedLabels(feedJson)
        assertEquals(listOf("Isekai Doraku ni Akitara", "Magical Explorer"), labels)
        val entries = KaoriParser.parseFeedEntries(feedJson)
        assertEquals(1, entries.size)
        assertEquals("https://blogger.googleusercontent.com/img/s640/cover.jpg", entries[0].thumbnail)
    }

    @Test
    fun parsesTocAndChapterProseWithIllustrations() {
        val tocHtml = """
            <div id="post-body-12345">
              <p>Sinopsis panjang mengenai kisah seorang petualang di dunia lain yang penuh misteri.</p>
              <a href="https://kaoritranslation.blogspot.com/2026/11/prolog.html">Prolog</a>
              <a href="https://kaoritranslation.blogspot.com/2026/11/chapter-1.html">Chapter 1</a>
              <a href="https://kaoritranslation.blogspot.com/2026/11/toc.html">ToC</a>
            </div>
            <div class="post-footer"></div>
        """.trimIndent()
        val chs = KaoriParser.parseTocChapters(tocHtml, "kt:Isekai", "kt")
        assertEquals(2, chs.size)
        assertEquals("Prolog", chs[0].title)
        assertEquals("Chapter 1", chs[1].title)

        val chapterHtml = """
            <h3 class="post-title">Epilog Makna Keberadaannya</h3>
            <div id="post-body-999">
              <img src="https://blogger.googleusercontent.com/img/b/test/s1600/image.png" />
              <p>Paragraf pertama cerita.</p>
              <p>Paragraf kedua cerita.</p>
              <a href="https://kaoritranslation.blogspot.com/2026/11/toc.html">ToC</a>
            </div>
            <div class="post-footer"></div>
        """.trimIndent()
        val parsed = KaoriParser.parseChapterContent(chapterHtml, "Fallback")
        assertEquals("Epilog Makna Keberadaannya", parsed.title)
        assertEquals(listOf("https://blogger.googleusercontent.com/img/b/test/s1600/image.png"), parsed.images)
        assertTrue(parsed.paragraphs.contains("Paragraf pertama cerita."))
        assertTrue(parsed.paragraphs.contains("Paragraf kedua cerita."))
    }

    @Test
    fun sourceBrowseAndSearchViaMockServer() = runBlocking {
        val server = MockWebServer()
        server.enqueue(MockResponse().setBody(feedJson))
        server.enqueue(MockResponse().setBody(feedJson))
        server.start()
        try {
            val src = KaoriTranslationSource(OkHttpClient(), base = server.url("").toString().trimEnd('/'))
            val list = src.browse(1)
            assertEquals(2, list.size)
            assertEquals("kt:Isekai Doraku ni Akitara", list.first().id)
            val hits = src.search("Magical")
            assertTrue(hits.any { it.id == "kt:Magical Explorer" })
        } finally {
            server.shutdown()
        }
    }
}
