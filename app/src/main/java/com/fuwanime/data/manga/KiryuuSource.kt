package com.fuwanime.data.manga

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

const val KY_PREFIX = "ky:"

fun isKiryuuId(id: String): Boolean = id.startsWith(KY_PREFIX)

private val KIRYUU_CARD_RE = Regex(
    """<a[^>]+href=["']https?://[^/]+/manga/([^/"']+)/?["'][^>]*>(.*?)</a>""",
    setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
)
private val KIRYUU_IMG_RE = Regex(
    """<img[^>]+(?:data-src|src)=["']([^"']+)["'][^>]*>""",
    RegexOption.IGNORE_CASE,
)
private val KIRYUU_ALT_RE = Regex("""alt=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
private val KIRYUU_TITLE_ATTR_RE = Regex("""title=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
private val KIRYUU_H1_RE = Regex("""<h1[^>]*>(.*?)</h1>""", RegexOption.DOT_MATCHES_ALL)
private val KIRYUU_OG_TITLE_RE = Regex("""<meta\s+property=["']og:title["']\s+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
private val KIRYUU_OG_IMAGE_RE = Regex("""<meta\s+property=["']og:image["']\s+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
private val KIRYUU_POST_IMAGE_RE = Regex("""<img[^>]+class=["'][^"']*wp-post-image[^"']*["'][^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
private val KIRYUU_DESC_RE = Regex(
    """(?:class=["'][^"']*(?:entry-content|synopsis|desc)[^"']*["'][^>]*>|itemprop=["']description["'][^>]*>)(.*?)</div>""",
    setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
)
private val KIRYUU_GENRE_RE = Regex("""<a[^>]+href=["'][^"']*/genre/[^"']+["'][^>]*>(.*?)</a>""", RegexOption.IGNORE_CASE)
private val KIRYUU_STATUS_ONGOING_LABEL_RE = Regex("""Status\s*:?\s*</[^>]+>\s*<[^>]+>\s*Ongoing""", RegexOption.IGNORE_CASE)
private val KIRYUU_ONGOING_WORD_RE = Regex("""\bOngoing\b""", RegexOption.IGNORE_CASE)
private val KIRYUU_COMPLETED_WORD_RE = Regex("""\b(Completed|End|Tamat)\b""", RegexOption.IGNORE_CASE)
private val KIRYUU_HIATUS_WORD_RE = Regex("""\bHiatus\b""", RegexOption.IGNORE_CASE)
private val KIRYUU_MANHWA_RE = Regex("""\bManhwa\b""", RegexOption.IGNORE_CASE)
private val KIRYUU_MANHUA_RE = Regex("""\bManhua\b""", RegexOption.IGNORE_CASE)
private val KIRYUU_MANGA_RE = Regex("""\bManga\b""", RegexOption.IGNORE_CASE)
private val KIRYUU_CH_LINK_RE = Regex(
    """<a[^>]+href=["']https?://[^/]+/manga/([^/"']+)/(chapter-[^/"']+)/?["'][^>]*>(.*?)</a>""",
    setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
)
private val KIRYUU_POST_ID_SUFFIX_RE = Regex("""\.\d{3,}$""")
private val KIRYUU_CHAPTER_NUM_RE = Regex("""(\d+(?:\.\d+)?)""")
private val KIRYUU_PAGE_IMG_RE = Regex(
    """<img[^>]+(?:data-src|src)=["'](https?://[^"']+)["']""",
    RegexOption.IGNORE_CASE,
)

/**
 * Parses Kiryuu advanced_search HTML fragments (`POST /wp-admin/admin-ajax.php?action=advanced_search`).
 * Each card carries `<a href=".../manga/<slug>/">` and `<img ... src="..." alt="<title>">`.
 */
fun parseKiryuuList(html: String): List<Manga> {
    val out = ArrayList<Manga>()
    val seen = HashSet<String>()
    for (m in KIRYUU_CARD_RE.findAll(html)) {
        val slug = m.groupValues[1].trim()
        if (slug.isBlank() || !seen.add(slug)) continue
        val inner = m.groupValues[2]
        val imgMatch = KIRYUU_IMG_RE.find(inner)
        val cover = imgMatch?.groupValues?.get(1)?.trim()
        val altTitle = imgMatch?.value?.let { KIRYUU_ALT_RE.find(it)?.groupValues?.get(1) }
        val rawTitle = altTitle
            ?: KIRYUU_TITLE_ATTR_RE.find(m.value)?.groupValues?.get(1)
            ?: htmlLine(inner)
        val title = htmlLine(rawTitle).ifBlank { slug.replace('-', ' ') }
        if (cover.isNullOrBlank() && title.isBlank()) continue
        out += Manga(
            id = KY_PREFIX + slug,
            title = title,
            coverUrl = cover,
            description = "",
            tags = emptyList(),
            status = MangaStatus.UNKNOWN,
            year = null,
            author = null,
            type = null,
        )
    }
    return out
}

fun parseKiryuuDetail(html: String, slug: String): Manga {
    val title = KIRYUU_H1_RE.find(html)?.groupValues?.get(1)?.let(::htmlLine)
        ?.ifBlank { null }
        ?: KIRYUU_OG_TITLE_RE.find(html)?.groupValues?.get(1)?.let(::htmlLine)
        ?: slug.replace('-', ' ')
    val cover = KIRYUU_OG_IMAGE_RE.find(html)?.groupValues?.get(1)?.trim()
        ?: KIRYUU_POST_IMAGE_RE.find(html)?.groupValues?.get(1)?.trim()
    val desc = KIRYUU_DESC_RE.find(html)?.groupValues?.get(1)?.let(::htmlText).orEmpty()
    val tags = dedupeGenreNames(
        KIRYUU_GENRE_RE.findAll(html).map { htmlLine(it.groupValues[1]) }.asIterable(),
    )
    val status = when {
        KIRYUU_STATUS_ONGOING_LABEL_RE.containsMatchIn(html) ||
            KIRYUU_ONGOING_WORD_RE.containsMatchIn(html) -> MangaStatus.ONGOING
        KIRYUU_COMPLETED_WORD_RE.containsMatchIn(html) -> MangaStatus.COMPLETED
        KIRYUU_HIATUS_WORD_RE.containsMatchIn(html) -> MangaStatus.HIATUS
        else -> MangaStatus.UNKNOWN
    }
    val type = when {
        KIRYUU_MANHWA_RE.containsMatchIn(html) -> "Manhwa"
        KIRYUU_MANHUA_RE.containsMatchIn(html) -> "Manhua"
        KIRYUU_MANGA_RE.containsMatchIn(html) -> "Manga"
        else -> null
    }
    return Manga(
        id = KY_PREFIX + slug,
        title = title,
        coverUrl = cover,
        description = desc,
        tags = tags,
        status = status,
        year = null,
        author = null,
        type = type,
    )
}

fun parseKiryuuChapters(html: String, slug: String): List<MangaChapter> {
    val out = ArrayList<MangaChapter>()
    val seen = HashSet<String>()
    for (m in KIRYUU_CH_LINK_RE.findAll(html)) {
        if (!m.groupValues[1].equals(slug, ignoreCase = true)) continue
        val chSlug = m.groupValues[2].trim()
        if (!seen.add(chSlug)) continue
        val label = htmlLine(m.groupValues[3])
        // Kiryuu URLs end with `.<postId>` (e.g. `chapter-0.846589`); extract number from label first, else strip postId suffix.
        val slugClean = chSlug.replace(KIRYUU_POST_ID_SUFFIX_RE, "")
        val numMatch = KIRYUU_CHAPTER_NUM_RE.find(label) ?: KIRYUU_CHAPTER_NUM_RE.find(slugClean)
        val num = numMatch?.groupValues?.get(1)?.let { n ->
            if ('.' in n) n else n.trimStart('0').ifEmpty { "0" }
        }
        out += MangaChapter(
            id = "$KY_PREFIX$slug|$chSlug",
            number = num,
            title = label.takeIf { it.isNotBlank() && !it.startsWith("Chapter", ignoreCase = true) },
            language = "id",
            group = "Kiryuu",
            pages = 1,
            externalUrl = null,
            publishAt = 0L,
        )
    }
    return out
}

fun parseKiryuuPages(html: String): List<String> {
    val candidates = KIRYUU_PAGE_IMG_RE.findAll(html)
        .map { it.groupValues[1].trim() }
        .filter { url ->
            val low = url.lowercase()
            !low.endsWith(".gif") &&
                !low.endsWith(".svg") &&
                "banner-iklan" !in low &&
                "logo" !in low &&
                "avatar" !in low &&
                "favicon" !in low &&
                "wp-content/themes" !in low
        }
        .distinct()
        .toList()
    // Prioritize cdn.kiryuu.io chapter images when present so promo PNGs on wp-content/uploads don't clutter pages.
    val cdn = candidates.filter { "cdn.kiryuu" in it.lowercase() }
    return cdn.ifEmpty { candidates }
}

/**
 * Indonesian manga/manhwa scraper for Kiryuu (`v7.kiryuu.to`).
 * Uses `admin-ajax.php?action=advanced_search` for both browse & search, and static HTML for detail/chapters/pages.
 */
class KiryuuSource(
    private val client: OkHttpClient,
    private val base: String = BASE,
) {
    private suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .header("Referer", "$base/")
            .build()
        client.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw IOException("Kiryuu HTTP ${r.code}")
            r.body?.string().orEmpty()
        }
    }

    private suspend fun postSearch(query: String, page: Int): String = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("query", query)
            .add("page", page.toString())
            .build()
        val req = Request.Builder()
            .url("$base/wp-admin/admin-ajax.php?action=advanced_search")
            .post(body)
            .header("User-Agent", UA)
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Referer", "$base/")
            .build()
        client.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw IOException("Kiryuu search HTTP ${r.code}")
            r.body?.string().orEmpty()
        }
    }

    suspend fun browse(page: Int = 1): MangaPage {
        val items = parseKiryuuList(postSearch("", page))
        val total = if (items.isEmpty()) 0 else Int.MAX_VALUE
        return MangaPage(items, total, (page - 1) * 20)
    }

    suspend fun search(query: String, page: Int = 1): List<Manga> {
        val q = query.trim()
        if (q.isBlank()) return emptyList()
        return parseKiryuuList(postSearch(q, page))
    }

    suspend fun detail(id: String): Manga {
        val slug = id.removePrefix(KY_PREFIX)
        return parseKiryuuDetail(get("$base/manga/$slug/"), slug)
    }

    suspend fun chapters(id: String): List<MangaChapter> {
        val slug = id.removePrefix(KY_PREFIX)
        return pickChapters(parseKiryuuChapters(get("$base/manga/$slug/"), slug), "id")
    }

    suspend fun pages(chapterId: String): List<String> {
        val body = chapterId.removePrefix(KY_PREFIX)
        val sep = body.indexOf('|')
        if (sep <= 0) return emptyList()
        val slug = body.substring(0, sep)
        val chSlug = body.substring(sep + 1)
        return parseKiryuuPages(get("$base/manga/$slug/$chSlug/"))
    }

    suspend fun find(names: List<String>): Manga? {
        for (name in names.filter { it.isNotBlank() }.distinct().take(3)) {
            val hit = runCatching { search(name) }.getOrNull()?.firstOrNull { sameTitle(name, it.title, emptyList()) }
            if (hit != null) return hit
        }
        return null
    }

    companion object {
        const val BASE = "https://v7.kiryuu.to"
        private const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Mobile Safari/537.36"
    }
}
