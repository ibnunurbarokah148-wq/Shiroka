package com.fuwanime.data.novel

import com.fuwanime.data.manga.htmlLine
import com.fuwanime.data.manga.htmlText
import com.fuwanime.data.normalizeMediaTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

const val KT_PREFIX = "kt:"

fun isKaoriId(id: String): Boolean = id.startsWith(KT_PREFIX)

/**
 * Pure parser helpers for Kaori Translation (`https://kaoritranslation.blogspot.com`).
 * Uses Blogger JSON Feeds (`alt=json`) for catalog/labels/search and static HTML `post-body` for ToC & chapters.
 */
internal object KaoriParser {
    private val LINK_REGEX = Regex(
        """<a[^>]+href=["'](https?://[^"']+)["'][^>]*>(.*?)</a>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
    )
    private val IMG_REGEX = Regex(
        """<img[^>]+(?:data-src|src)=["'](https?://[^"']+)["']""",
        RegexOption.IGNORE_CASE,
    )
    private val SCRIPT_STYLE_REGEX = Regex("""<(?:script|style)[^>]*>.*?</(?:script|style)>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val NAV_LINK_TEXT = Regex("""^(?:prev|previous|next|sebelumnya|selanjutnya|toc|daftar\s*isi|home|beranda|back)$""", RegexOption.IGNORE_CASE)
    private val THUMB_PATH_REGEX = Regex("""/s\d+(?:-c)?/""")
    private val THUMB_SUFFIX_REGEX = Regex("""=s\d+(?:-c)?$""")
    private val POST_TITLE_REGEX = Regex(
        """<h3[^>]*class=["'][^"']*post-title[^"']*["'][^>]*>(.*?)</h3>""",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
    )
    private val NAV_ANCHOR_REGEX = Regex(
        """<a[^>]*>\s*(?:Prev|Previous|Next|Sebelumnya|Selanjutnya|ToC|Daftar Isi|Chapter\s*\d+|Bab\s*\d+)\s*</a>""",
        RegexOption.IGNORE_CASE,
    )
    private val BR_TAG_REGEX = Regex("""(?i)<br\s*/?>""")
    private val BLOCK_END_REGEX = Regex("""(?i)</(p|div|h[1-6]|li|blockquote)>""")
    private val PARA_SPLIT_REGEX = Regex("""\n{2,}""")

    data class FeedEntry(
        val title: String,
        val url: String,
        val thumbnail: String,
        val labels: List<String>,
        val published: String,
    )

    fun upgradeBloggerThumb(url: String): String =
        url.replace(THUMB_PATH_REGEX, "/s640/")
            .replace(THUMB_SUFFIX_REGEX, "=s640")

    fun parseFeedLabels(json: String): List<String> {
        val feed = runCatching { JSONObject(json).optJSONObject("feed") }.getOrNull() ?: return emptyList()
        val arr = feed.optJSONArray("category") ?: return emptyList()
        return (0 until arr.length())
            .mapNotNull { arr.optJSONObject(it)?.optString("term")?.trim()?.takeIf { s -> s.isNotBlank() } }
            .distinct()
    }

    fun parseFeedEntries(json: String): List<FeedEntry> {
        val feed = runCatching { JSONObject(json).optJSONObject("feed") }.getOrNull() ?: return emptyList()
        val arr: JSONArray = feed.optJSONArray("entry") ?: return emptyList()
        val out = ArrayList<FeedEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val e = arr.optJSONObject(i) ?: continue
            val title = e.optJSONObject("title")?.optString("\$t")?.trim().orEmpty()
            val links = e.optJSONArray("link")
            var altUrl = ""
            if (links != null) {
                for (j in 0 until links.length()) {
                    val l = links.optJSONObject(j) ?: continue
                    if (l.optString("rel") == "alternate") {
                        altUrl = l.optString("href").trim()
                        break
                    }
                }
            }
            val thumb = e.optJSONObject("media\$thumbnail")?.optString("url")?.trim().orEmpty()
                .let { if (it.isNotBlank()) upgradeBloggerThumb(it) else "" }
            val cats = e.optJSONArray("category")
            val labels = if (cats != null) {
                (0 until cats.length()).mapNotNull { cats.optJSONObject(it)?.optString("term")?.trim()?.takeIf { t -> t.isNotBlank() } }
            } else {
                emptyList()
            }
            val published = e.optJSONObject("published")?.optString("\$t")?.trim().orEmpty()
            if (altUrl.isNotBlank()) {
                out += FeedEntry(title = title, url = altUrl, thumbnail = thumb, labels = labels, published = published)
            }
        }
        return out
    }

    private val POST_BODY_START_MARKERS = arrayOf(
        "id=\"post-body-",
        "id='post-body-",
        "class=\"post-body",
        "class='post-body",
    )
    private val POST_BODY_END_MARKERS = arrayOf(
        "class=\"post-footer",
        "class='post-footer",
        "class=\"post-bottom",
        "class='post-bottom",
        "class=\"blog-pager",
        "class='blog-pager",
        "class=\"comments",
        "class='comments",
        "id=\"comments",
        "id='comments",
    )

    fun extractPostBody(html: String): String {
        var start = -1
        for (marker in POST_BODY_START_MARKERS) {
            val idx = html.indexOf(marker, ignoreCase = true)
            if (idx >= 0 && (start < 0 || idx < start)) start = idx
        }
        if (start < 0) start = html.indexOf("post-body", ignoreCase = true)
        if (start < 0) return ""
        val gt = html.indexOf('>', start)
        if (gt < 0) return ""
        val bodyStart = gt + 1
        var endIdx = html.length
        for (marker in POST_BODY_END_MARKERS) {
            val mIdx = html.indexOf(marker, bodyStart, ignoreCase = true)
            if (mIdx > bodyStart) {
                val tagStart = html.lastIndexOf('<', mIdx)
                val candidate = if (tagStart >= bodyStart && mIdx - tagStart < 200) tagStart else mIdx
                if (candidate < endIdx) endIdx = candidate
            }
        }
        if (endIdx == html.length) {
            val doubleClose = html.indexOf("</div></div>", bodyStart, ignoreCase = true)
                .takeIf { it > bodyStart }
                ?: html.indexOf("</div>\n</div>", bodyStart, ignoreCase = true).takeIf { it > bodyStart }
                ?: html.indexOf("</div>\r\n</div>", bodyStart, ignoreCase = true).takeIf { it > bodyStart }
            endIdx = doubleClose ?: minOf(html.length, bodyStart + 180_000)
        }
        return html.substring(bodyStart, endIdx).replace(SCRIPT_STYLE_REGEX, "")
    }

    fun parseTocChapters(html: String, novelId: String, sourceId: String): List<NovelChapter> {
        val body = extractPostBody(html)
        if (body.isBlank()) return emptyList()
        val out = ArrayList<NovelChapter>()
        val seenUrls = HashSet<String>()
        var idx = 1
        for (m in LINK_REGEX.findAll(body)) {
            val href = m.groupValues[1].trim()
            if (!href.contains("kaoritranslation.blogspot.com/20")) continue
            val text = htmlLine(m.groupValues[2])
            if (text.isBlank() || NAV_LINK_TEXT.matches(text)) continue
            if (!seenUrls.add(href)) continue
            out += NovelChapter(
                id = "$KT_PREFIX$href",
                number = idx++,
                title = text,
                url = href,
                sourceId = sourceId,
            )
        }
        return out
    }

    fun parseTocSynopsis(html: String): String {
        val body = extractPostBody(html)
        if (body.isBlank()) return ""
        val withoutLinks = body.replace(LINK_REGEX, " ")
        val text = htmlText(withoutLinks)
        return text.lines()
            .filter { it.length >= 40 && !it.startsWith("Daftar Isi", ignoreCase = true) }
            .take(4)
            .joinToString("\n\n")
            .take(700)
    }

    fun parseChapterContent(html: String, fallbackTitle: String): NovelChapterContent {
        val pageTitle = POST_TITLE_REGEX
            .find(html)?.groupValues?.get(1)?.let(::htmlLine)
            ?.ifBlank { null }
            ?: fallbackTitle
        val body = extractPostBody(html)
        val images = IMG_REGEX.findAll(body)
            .map { it.groupValues[1].trim() }
            .filter { url ->
                val low = url.lowercase()
                ("googleusercontent.com" in low || "bp.blogspot.com" in low || !low.endsWith(".svg")) &&
                    "icon" !in low && "favicon" !in low && "avatar" !in low
            }
            .distinct()
            .toList()
        // Strip navigation links like Prev / Next / ToC / Chapter N links at top/bottom.
        val cleanedHtml = body
            .replace(NAV_ANCHOR_REGEX, " ")
            .replace(BR_TAG_REGEX, "\n")
            .replace(BLOCK_END_REGEX, "\n\n")
        val prose = htmlText(cleanedHtml)
        val paragraphs = prose.split(PARA_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.isNotEmpty() && !NAV_LINK_TEXT.matches(it) }
        return NovelChapterContent(
            title = pageTitle,
            paragraphs = paragraphs,
            images = images,
        )
    }
}

/**
 * Multi-page light-novel scraper for `https://kaoritranslation.blogspot.com/`.
 * Uses Blogger's public JSON Feed (`alt=json`) for 340+ novel labels, search, and thumbnails,
 * and static HTML `post-body` parsing for ToC chapters, prose, and Light Novel illustrations.
 */
class KaoriTranslationSource(
    private val client: OkHttpClient,
    private val base: String = BASE,
) : NovelProvider {
    override val sourceId: String = "kt"
    override val sourceName: String = "Kaori TL"

    override fun handles(novelId: String): Boolean = isKaoriId(novelId)

    @Volatile
    private var cachedLabels: List<String> = emptyList()
    private val thumbByLabel = ConcurrentHashMap<String, String>()
    private val chaptersCache = ConcurrentHashMap<String, List<NovelChapter>>()

    private suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .header("Accept-Language", "id,en;q=0.8")
            .build()
        client.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw IOException("Kaori TL HTTP ${r.code}")
            r.body?.string().orEmpty()
        }
    }

    private suspend fun ensureIndex(): List<String> {
        if (cachedLabels.isNotEmpty()) return cachedLabels
        val json = get("$base/feeds/posts/summary?alt=json&max-results=150")
        val entries = KaoriParser.parseFeedEntries(json)
        for (e in entries) {
            if (e.thumbnail.isNotBlank()) {
                for (lbl in e.labels) thumbByLabel.putIfAbsent(lbl, e.thumbnail)
            }
        }
        val labels = KaoriParser.parseFeedLabels(json)
        if (labels.isNotEmpty()) cachedLabels = labels
        return cachedLabels
    }

    private fun toNovel(label: String, cover: String = "", synopsis: String = ""): Novel = Novel(
        id = KT_PREFIX + label,
        title = label,
        sourceId = sourceId,
        sourceName = sourceName,
        cover = cover.ifBlank { thumbByLabel[label].orEmpty() },
        synopsis = synopsis,
        genres = listOf("Light Novel"),
    )

    override suspend fun browse(page: Int): List<Novel> = withContext(Dispatchers.IO) {
        val labels = ensureIndex()
        // Put recently updated labels from latest feed entries first, then remaining catalog labels.
        val recentFirst = thumbByLabel.keys.toList() + labels.filter { !thumbByLabel.containsKey(it) }
        val pageSize = 20
        val from = ((page - 1).coerceAtLeast(0)) * pageSize
        if (from >= recentFirst.size) emptyList()
        else recentFirst.subList(from, minOf(recentFirst.size, from + pageSize))
            .map { lbl -> toNovel(lbl) }
    }

    override suspend fun search(query: String): List<Novel> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        val normQ = normalizeMediaTitle(q)
        val labels = runCatching { ensureIndex() }.getOrDefault(emptyList())
        val labelHits = labels.filter { lbl ->
            lbl.contains(q, ignoreCase = true) ||
                (normQ.isNotBlank() && normalizeMediaTitle(lbl).contains(normQ))
        }.map { toNovel(it) }

        val feedHits = runCatching {
            val enc = URLEncoder.encode(q, "UTF-8")
            val json = get("$base/feeds/posts/summary?alt=json&q=$enc&max-results=40")
            KaoriParser.parseFeedEntries(json).flatMap { entry ->
                if (entry.thumbnail.isNotBlank()) {
                    entry.labels.forEach { thumbByLabel.putIfAbsent(it, entry.thumbnail) }
                }
                entry.labels.map { lbl -> toNovel(lbl, entry.thumbnail) }
            }
        }.getOrDefault(emptyList())

        (labelHits + feedHits).distinctBy { it.id }
    }

    private suspend fun fetchLabelEntries(label: String): List<KaoriParser.FeedEntry> {
        val enc = URLEncoder.encode(label, "UTF-8").replace("+", "%20")
        val primary = runCatching { get("$base/feeds/posts/summary/-/$enc?alt=json&max-results=150") }.getOrNull()
        val parsed = primary?.let(KaoriParser::parseFeedEntries).orEmpty()
        if (parsed.isNotEmpty()) return parsed
        val fallbackJson = get("$base/feeds/posts/summary?alt=json&q=" + URLEncoder.encode(label, "UTF-8") + "&max-results=80")
        return KaoriParser.parseFeedEntries(fallbackJson)
            .filter { e -> e.labels.any { it.equals(label, ignoreCase = true) } }
    }

    override suspend fun detail(novelId: String): Novel = withContext(Dispatchers.IO) {
        val label = novelId.removePrefix(KT_PREFIX)
        val entries = fetchLabelEntries(label)
        val cover = entries.firstNotNullOfOrNull { it.thumbnail.takeIf(String::isNotBlank) }
            ?: thumbByLabel[label].orEmpty()
        if (cover.isNotBlank()) thumbByLabel[label] = cover
        val tocEntry = entries.firstOrNull { e ->
            val t = e.title.lowercase()
            "daftar isi" in t || "toc" in t || "bahasa" in t || "ln)" in t || "[ln]" in t
        }
        val synopsis = if (tocEntry != null) {
            runCatching { KaoriParser.parseTocSynopsis(get(tocEntry.url)) }.getOrDefault("")
        } else {
            ""
        }
        toNovel(label, cover = cover, synopsis = synopsis).copy(tocUrl = tocEntry?.url.orEmpty())
    }

    override suspend fun chapters(novelId: String): List<NovelChapter> = withContext(Dispatchers.IO) {
        chaptersCache[novelId]?.let { return@withContext it }
        val label = novelId.removePrefix(KT_PREFIX)
        val entries = fetchLabelEntries(label)
        val tocEntry = entries.firstOrNull { e ->
            val t = e.title.lowercase()
            "daftar isi" in t || "toc" in t || "bahasa" in t || "ln)" in t || "[ln]" in t
        }
        if (tocEntry != null) {
            val tocChapters = runCatching {
                KaoriParser.parseTocChapters(get(tocEntry.url), novelId, sourceId)
            }.getOrDefault(emptyList())
            if (tocChapters.isNotEmpty()) {
                return@withContext tocChapters.also { chaptersCache[novelId] = it }
            }
        }
        // Fallback: chronological posts under the novel's label (oldest = chapter 1).
        val ordered = entries
            .filterNot { it.url == tocEntry?.url }
            .sortedBy { it.published }
            .mapIndexed { idx, e ->
                NovelChapter(
                    id = KT_PREFIX + e.url,
                    number = idx + 1,
                    title = e.title.ifBlank { "Bab ${idx + 1}" },
                    url = e.url,
                    sourceId = sourceId,
                )
            }
        ordered.also { chaptersCache[novelId] = it }
    }

    override suspend fun chapterContent(novelId: String, chapter: NovelChapter): NovelChapterContent = withContext(Dispatchers.IO) {
        val url = chapter.url.ifBlank { chapter.id.removePrefix(KT_PREFIX) }
        if (!url.startsWith("http")) throw IOException("URL bab Kaori TL tidak valid")
        val html = get(url)
        KaoriParser.parseChapterContent(html, chapter.title.ifBlank { "Bab ${chapter.number}" })
    }

    companion object {
        const val BASE = "https://kaoritranslation.blogspot.com"
        private const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Mobile Safari/537.36"
    }
}
