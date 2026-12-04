package com.fuwanime

import com.fuwanime.data.manga.KiryuuSource
import com.fuwanime.data.manga.MangaStatus
import com.fuwanime.data.manga.isKiryuuId
import com.fuwanime.data.manga.parseKiryuuChapters
import com.fuwanime.data.manga.parseKiryuuDetail
import com.fuwanime.data.manga.parseKiryuuList
import com.fuwanime.data.manga.parseKiryuuPages
import com.fuwanime.data.manga.sourceRank
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KiryuuSourceTest {
    @Test
    fun parseListAndRank() {
        val html = """
            <div>
              <div class="flex rounded-lg">
                <a href="https://v7.kiryuu.to/manga/solo-leveling/" class="w-23">
                  <img src="https://v7.kiryuu.to/wp-content/uploads/2021/06/sl.png" alt="Solo Leveling">
                </a>
              </div>
              <div>
                <a href="https://v7.kiryuu.to/manga/solo-max-level-newbie/">
                  <img data-src="https://v7.kiryuu.to/wp-content/uploads/2022/01/smln.jpg" alt="Solo Max-Level Newbie">
                </a>
              </div>
            </div>
        """.trimIndent()
        val list = parseKiryuuList(html)
        assertEquals(2, list.size)
        assertEquals("ky:solo-leveling", list[0].id)
        assertEquals("Solo Leveling", list[0].title)
        assertEquals("https://v7.kiryuu.to/wp-content/uploads/2021/06/sl.png", list[0].coverUrl)
        assertEquals("ky:solo-max-level-newbie", list[1].id)
        assertTrue(isKiryuuId(list[0].id))
        assertEquals(2, sourceRank(list[0].id))
    }

    @Test
    fun parseDetailAndChaptersAndPagesFiltersAds() {
        val detailHtml = """
            <html>
              <head><meta property="og:image" content="https://v7.kiryuu.to/cover.jpg"></head>
              <body>
                <h1>The Heavenly Demon</h1>
                <div class="entry-content">A martial arts story about rebirth.</div>
                <a href="https://v7.kiryuu.to/genre/action/">Action</a>
                <a href="https://v7.kiryuu.to/genre/fantasy/">Fantasy</a>
                <span>Status: Ongoing</span>
                <span>Type: Manhwa</span>
                <a href="https://v7.kiryuu.to/manga/the-heavenly-demon/chapter-0.100/">Chapter 0</a>
                <a href="https://v7.kiryuu.to/manga/the-heavenly-demon/chapter-1.101/">Chapter 1</a>
              </body>
            </html>
        """.trimIndent()
        val detail = parseKiryuuDetail(detailHtml, "the-heavenly-demon")
        assertEquals("ky:the-heavenly-demon", detail.id)
        assertEquals("The Heavenly Demon", detail.title)
        assertEquals(MangaStatus.ONGOING, detail.status)
        assertEquals("Manhwa", detail.type)
        assertTrue(detail.tags.containsAll(listOf("Action", "Fantasy")))

        val chapters = parseKiryuuChapters(detailHtml, "the-heavenly-demon")
        assertEquals(2, chapters.size)
        assertEquals("ky:the-heavenly-demon|chapter-0.100", chapters[0].id)
        assertEquals("0", chapters[0].number)
        assertEquals("1", chapters[1].number)

        val chapterHtml = """
            <section>
              <img src="https://v7.kiryuu.to/wp-content/uploads/2026/07/banner-iklan-koko88.gif">
              <img src="https://v7.kiryuu.to/wp-content/uploads/2026/11/promo.png">
              <img src="https://cdn.kiryuu.io/T/the-heavenly-demon/0/1.jpg">
              <img data-src="https://cdn.kiryuu.io/T/the-heavenly-demon/0/2.jpg">
            </section>
        """.trimIndent()
        val pages = parseKiryuuPages(chapterHtml)
        assertEquals(
            listOf(
                "https://cdn.kiryuu.io/T/the-heavenly-demon/0/1.jpg",
                "https://cdn.kiryuu.io/T/the-heavenly-demon/0/2.jpg",
            ),
            pages,
        )
        assertFalse(pages.any { it.endsWith(".gif") })
    }

    @Test
    fun mockServerSearchPostsToAdminAjax() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse().setBody(
                """<a href="https://v7.kiryuu.to/manga/magic-emperor/"><img src="https://v7.kiryuu.to/me.jpg" alt="Magic Emperor"></a>""",
            ),
        )
        server.start()
        try {
            val src = KiryuuSource(OkHttpClient(), base = server.url("").toString().trimEnd('/'))
            val hits = src.search("magic")
            assertEquals(1, hits.size)
            assertEquals("ky:magic-emperor", hits.first().id)
            val req = server.takeRequest()
            assertEquals("POST", req.method)
            assertTrue(req.path!!.contains("wp-admin/admin-ajax.php?action=advanced_search"))
        } finally {
            server.shutdown()
        }
    }
}
