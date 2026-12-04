package com.fuwanime.data.novel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

const val RN_PREFIX = "rn:"

fun isRanahNovelId(id: String): Boolean = id.startsWith(RN_PREFIX)

/**
 * Scraper for ranahnovel.com (Indonesian light novels, text chapters).
 * Preserves compatibility with unprefixed legacy slugs by accepting both `rn:<slug>` and raw `<slug>`.
 */
class RanahNovelSource(
    private val client: OkHttpClient,
    private val base: String = BASE,
) : NovelProvider {
    override val sourceId: String = "rn"
    override val sourceName: String = "RanahNovel"

    override fun handles(novelId: String): Boolean = isRanahNovelId(novelId) || !novelId.contains(':')

    private fun rawSlug(novelId: String): String = novelId.removePrefix(RN_PREFIX)

    private suspend fun get(path: String): String = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(base + path).header("User-Agent", UA)
            .header("Accept-Language", "id,en;q=0.8").build()
        client.newCall(req).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IOException("HTTP ${res.code} untuk $path")
            body
        }
    }

    override suspend fun browse(page: Int): List<Novel> = withContext(Dispatchers.IO) {
        parseCards(get(if (page <= 1) "/novels?sort=new" else "/novels?sort=new&page=$page"))
    }

    override suspend fun search(query: String): List<Novel> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) emptyList() else parseCards(get("/search?q=" + enc(q)))
    }

    override suspend fun detail(novelId: String): Novel = withContext(Dispatchers.IO) {
        val slug = rawSlug(novelId)
        val html = get("/novel/$slug")
        val title = firstTagText(html, "h1").ifBlank { slug.replace('-', ' ') }
        Novel(
            id = RN_PREFIX + slug,
            title = title,
            sourceId = sourceId,
            sourceName = sourceName,
            cover = abs(firstMatch(html, COVER_RE)),
            synopsis = strip(firstMatch(html, SUMMARY_RE)),
            genres = (firstMatch(html, GENRE_TAGS_RE) ?: "")
                .split(',', '|')
                .map { strip(it).trim() }
                .filter { it.isNotEmpty() },
            status = strip(firstMatch(html, STATUS_RE)),
        )
    }

    override suspend fun chapters(novelId: String): List<NovelChapter> = withContext(Dispatchers.IO) {
        val slug = rawSlug(novelId)
        val html = get("/novel/$slug")
        val maxTo = DATA_TO_RE.findAll(html)
            .mapNotNull { it.groupValues[1].toIntOrNull() }.maxOrNull() ?: 1
        val out = LinkedHashMap<Int, String>()
        var from = 1
        while (from <= maxTo) {
            val to = from + 24
            val json = runCatching { get("/novel/$slug/chapters?from=$from&to=$to") }.getOrNull() ?: break
            runCatching {
                val arr = org.json.JSONObject(json).optJSONArray("chapters") ?: return@runCatching
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val num = o.optInt("num", 0)
                    if (num > 0) out[num] = o.optString("title", "")
                }
            }
            from = to + 1
        }
        out.map { (n, t) ->
            NovelChapter(
                id = "${RN_PREFIX}$slug|ch-$n",
                number = n,
                title = t,
                url = "$base/novel/$slug/chapter-$n",
                sourceId = sourceId,
            )
        }.sortedByDescending { it.number }
    }

    override suspend fun chapterContent(novelId: String, chapter: NovelChapter): NovelChapterContent = withContext(Dispatchers.IO) {
        val slug = rawSlug(novelId)
        val html = get("/novel/$slug/chapter-${chapter.number}")
        val inner = firstMatch(html, CHAPTER_CONTENT_RE)
            ?: firstMatch(html, CHAPTER_SOURCE_RE)
            ?: ""
        val images = IMG_RE
            .findAll(inner)
            .map { abs(it.groupValues[1].trim()) }
            .filter { it.isNotBlank() }
            .distinct()
            .toList()
        val prose = toText(inner)
        val paragraphs = prose.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }
        NovelChapterContent(
            title = chapter.title.ifBlank { "Bab ${chapter.number}" },
            paragraphs = paragraphs,
            images = images,
        )
    }

    private fun parseCards(html: String): List<Novel> {
        val seen = LinkedHashSet<String>()
        val out = ArrayList<Novel>()
        for (m in SLUG.findAll(html)) {
            val slug = m.groupValues[1]
            if (!seen.add(slug)) continue
            val window = html.substring(m.range.first, minOf(html.length, m.range.first + 900))
            out += Novel(
                id = RN_PREFIX + slug,
                title = strip(firstMatch(window, CARD_TITLE_RE))
                    .ifBlank { slug.replace('-', ' ') },
                sourceId = sourceId,
                sourceName = sourceName,
                cover = abs(firstMatch(window, COVER_RE)),
                synopsis = strip(firstMatch(window, CARD_SYNOPSIS_RE)),
                genres = strip(firstMatch(window, CARD_GENRES_RE))
                    .split(',').map { it.trim() }.filter { it.isNotEmpty() },
            )
        }
        return out
    }

    private fun abs(path: String?): String =
        if (path.isNullOrBlank()) "" else if (path.startsWith("http")) path else base + path

    private fun firstMatch(html: String, regex: Regex): String? =
        regex.find(html)?.groupValues?.getOrNull(1)

    private fun firstTagText(html: String, tag: String): String =
        strip(if (tag == "h1") firstMatch(html, H1_RE) else "" )

    private fun strip(html: String?): String =
        (html ?: "").replace(TAG_RE, " ")
            .replace(WS_RE, " ").trim().let(::decode)

    private fun toText(html: String): String {
        val withBreaks = html
            .replace(BR_RE, "\n")
            .replace(BLOCK_CLOSE_RE, "\n\n")
        return decode(withBreaks.replace(TAG_RE, ""))
            .replace("\r", "")
            .lines().joinToString("\n") { it.trim() }
            .replace(MULTI_NL_RE, "\n\n")
            .trim()
    }

    private fun decode(s: String): String = s
        .replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&#39;", "'").replace("&#x27;", "'").replace("&hellip;", "…")

    private fun enc(s: String): String = java.net.URLEncoder.encode(s, "UTF-8")

    companion object {
        const val BASE = "https://ranahnovel.com"
        private const val UA = "Mozilla/5.0 (Linux; Android 10)"
        private val SLUG = Regex("""href="/novel/([^/"?]+)"""")
        private val COVER_RE = Regex("""src="(/static/covers/[^"]+)"""", RegexOption.DOT_MATCHES_ALL)
        private val SUMMARY_RE = Regex("""class="summary-text"[^>]*>(.*?)</""", RegexOption.DOT_MATCHES_ALL)
        private val GENRE_TAGS_RE = Regex("""class="novel-genre-tags"[^>]*>(.*?)</""", RegexOption.DOT_MATCHES_ALL)
        private val STATUS_RE = Regex("""class="[^"]*status[^"]*"[^>]*>(.*?)</""", RegexOption.DOT_MATCHES_ALL)
        private val H1_RE = Regex("""<h1[^>]*>(.*?)</h1>""", RegexOption.DOT_MATCHES_ALL)
        private val DATA_TO_RE = Regex("""data-to="(\d+)"""")
        private val CHAPTER_CONTENT_RE = Regex("""class="chapter-content"[^>]*>(.*?)</div>""", RegexOption.DOT_MATCHES_ALL)
        private val CHAPTER_SOURCE_RE = Regex("""class="chapter-content chapter-source"[^>]*>(.*?)</div>""", RegexOption.DOT_MATCHES_ALL)
        private val IMG_RE = Regex("""<img[^>]+(?:data-src|src)=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        private val CARD_TITLE_RE = Regex("""class="(?:new-title|card-heading)[^"]*"[^>]*>(.*?)</""", RegexOption.DOT_MATCHES_ALL)
        private val CARD_SYNOPSIS_RE = Regex("""class="[^"]*card-synopsis[^"]*"[^>]*>(.*?)</""", RegexOption.DOT_MATCHES_ALL)
        private val CARD_GENRES_RE = Regex("""class="[^"]*card-genres[^"]*"[^>]*>(.*?)</""", RegexOption.DOT_MATCHES_ALL)
        private val TAG_RE = Regex("<[^>]+>")
        private val WS_RE = Regex("\\s+")
        private val BR_RE = Regex("(?i)<br\\s*/?>")
        private val BLOCK_CLOSE_RE = Regex("(?i)</(p|div|h[1-6]|li)>")
        private val MULTI_NL_RE = Regex("\n{3,}")
    }
}
