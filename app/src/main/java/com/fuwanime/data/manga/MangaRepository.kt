package com.fuwanime.data.manga

import com.fuwanime.R
import com.fuwanime.data.isMatureAnimeGenre
import com.fuwanime.util.UiText
import com.fuwanime.util.UiTextException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** RELEVANCE only makes sense together with a title query. */
enum class MangaOrder { POPULAR, LATEST, RELEVANCE }

data class MangaPage(val items: List<Manga>, val total: Int, val offset: Int)

/** Rawkuma is searched by title, or browsed only under the explicit Manga chip. */
internal fun shouldUseRawkuma(query: String, type: MangaType?, hasGenreFilter: Boolean): Boolean =
    type != MangaType.MANHWA && type != MangaType.MANHUA &&
        (query.isNotBlank() || (type == MangaType.MANGA && !hasGenreFilter))

class MangaRepository(
    private val appLanguage: () -> String,
    private val now: () -> Long = System::currentTimeMillis,
    /** Indonesian source; ids starting with "sh:" are routed there. */
    private val shinigami: ShinigamiSource? = null,
    /** Indonesian source (large archive of older titles); ids starting with "km:". */
    private val komiku: KomikuSource? = null,
    /** Indonesian source (Kiryuu); ids starting with "ky:". */
    private val kiryuu: KiryuuSource? = null,
    /** Official source (originals + canvas in id/en); ids starting with "wt:". */
    private val webtoon: WebtoonSource? = null,
    /** English source (MangaKakalot/KakaManga network); ids start with "kk:". */
    private val kakaManga: KakaMangaSource? = null,
    /** English source (MangaPark); ids start with "mp:". */
    private val mangaPark: MangaParkSource? = null,
    /** Raw Japanese manga source; ids start with "rk:". */
    private val rawkuma: RawkumaSource? = null,
    /** "Konten dewasa" setting: explicit genres stay out of the genre sheet while it is off. */
    private val mature: suspend () -> Boolean = { false },
) {
    private val sourceCache = ConcurrentHashMap<String, List<Manga>>()
    private val mergedCache = ConcurrentHashMap<String, List<MangaChapter>>()
    private val popularIdCache = ConcurrentHashMap<String, Pair<Long, Pair<List<Manga>, Int>>>()
    private val englishBrowseCache = ConcurrentHashMap<Int, Pair<Long, List<Manga>>>()
    @Volatile private var releaseCache: Pair<Long, List<MangaRelease>>? = null

    /** Hide explicit titles while the 18+ switch is on. */
    private suspend fun visible(list: List<Manga>): List<Manga> =
        if (mature()) list else list.filterNot { m -> m.tags.any(::isMatureAnimeGenre) }

    /** English browse/search backed by MangaPark and MangaKakalot (no Comix). */
    suspend fun browse(
        order: MangaOrder,
        query: String = "",
        tagIds: List<String> = emptyList(),
        status: MangaStatus? = null,
        offset: Int = 0,
        type: MangaType? = null,
    ): MangaPage = withContext(Dispatchers.IO) {
        val q = query.trim()
        // Rawkuma is raw Japanese manga: never let it fill Manhwa/Manhua results.
        val useRawkuma = shouldUseRawkuma(q, type, tagIds.isNotEmpty())
        if (q.isNotBlank()) {
            val items = coroutineScope {
                val english = async { searchEnglish(q) }
                val raw = async { if (useRawkuma) searchRawkuma(q) else emptyList() }
                // English stays first: when both sources have a title, keep its translated entry in the grid.
                dedupeByTitle(english.await() + raw.await())
            }
            return@withContext MangaPage(visible(items), items.size, 0)
        }
        // No native tag/status filter on MP/KK; return general listings and let UI degrade gracefully.
        val pageNum = (offset / PAGE_SIZE).coerceAtLeast(0) + 1
        // Rawkuma joins only the explicit Manga chip; its listing carries no genres to filter by.
        val items = coroutineScope {
            val english = async { browseEnglish(pageNum) }
            val raw = async { if (useRawkuma) browseRawkuma(pageNum) else emptyList() }
            dedupeByTitle(english.await() + raw.await())
        }
        val total = if (items.size >= PAGE_SIZE / 2) offset + items.size + PAGE_SIZE else offset + items.size
        MangaPage(visible(items), total, offset)
    }

    private suspend fun searchRawkuma(query: String): List<Manga> = try {
        withTimeoutOrNull(RAWKUMA_TIMEOUT_MS) { rawkuma?.search(query).orEmpty() }.orEmpty()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        emptyList()
    }

    private suspend fun browseRawkuma(page: Int): List<Manga> = try {
        withTimeoutOrNull(RAWKUMA_TIMEOUT_MS) { rawkuma?.browse(page)?.items.orEmpty() }.orEmpty()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        emptyList()
    }

    private suspend fun searchEnglish(query: String): List<Manga> = coroutineScope {
        val mp = async { runCatching { withTimeoutOrNull(EN_TIMEOUT_MS) { mangaPark?.search(query).orEmpty() } }.getOrNull().orEmpty() }
        val kk = async { runCatching { withTimeoutOrNull(EN_TIMEOUT_MS) { kakaManga?.search(query).orEmpty() } }.getOrNull().orEmpty() }
        dedupeByTitle(mp.await() + kk.await())
    }

    private suspend fun browseEnglish(page: Int): List<Manga> {
        englishBrowseCache[page]?.takeIf { now() - it.first < BROWSE_TTL_MS }?.let { return it.second }
        return coroutineScope {
            val mp = async { runCatching { withTimeoutOrNull(EN_TIMEOUT_MS) { mangaPark?.browse(page)?.items.orEmpty() } }.getOrNull().orEmpty() }
            val kk = async { runCatching { withTimeoutOrNull(EN_TIMEOUT_MS) { kakaManga?.browse(page)?.items.orEmpty() } }.getOrNull().orEmpty() }
            dedupeByTitle(mp.await() + kk.await()).also {
                if (it.isNotEmpty()) englishBrowseCache[page] = now() to it
            }
        }
    }

    /** Popular Indonesian titles (Shinigami + Kiryuu in parallel, falling back to Komiku when Shinigami is 502/unavailable; 5-min cache). */
    suspend fun popularIndonesia(page: Int = 1, type: MangaType? = null): MangaPage = withContext(Dispatchers.IO) {
        val cacheKey = "$page|${type?.slug.orEmpty()}"
        popularIdCache[cacheKey]?.takeIf { now() - it.first < BROWSE_TTL_MS }?.let { entry ->
            val (cachedItems, cachedTotal) = entry.second
            return@withContext MangaPage(visible(cachedItems), cachedTotal, (page - 1) * PAGE_SIZE)
        }
        coroutineScope {
            val shDeferred = async {
                runCatching {
                    withTimeoutOrNull(ID_TIMEOUT_MS) { shinigami?.browse("popularity", null, page, type?.slug) }
                }.getOrNull()
            }
            val kyDeferred = async {
                runCatching {
                    withTimeoutOrNull(ID_TIMEOUT_MS) { if (page <= 2) kiryuu?.browse(page)?.items.orEmpty() else emptyList() }
                }.getOrNull().orEmpty()
            }
            val shPage = shDeferred.await()
            val kyItems = kyDeferred.await()
            val kmItems = if (shPage == null || shPage.items.isEmpty()) {
                runCatching {
                    withTimeoutOrNull(ID_TIMEOUT_MS) { komiku?.browse("meta_value_num", page, type?.slug)?.items.orEmpty() }
                }.getOrNull().orEmpty()
            } else {
                emptyList()
            }
            val combined = dedupeByTitle((shPage?.items.orEmpty() + kyItems + kmItems).distinctBy { it.id })
            val total = shPage?.total?.takeIf { it > 0 } ?: if (combined.isEmpty()) 0 else Int.MAX_VALUE
            if (combined.isNotEmpty()) popularIdCache[cacheKey] = now() to (combined to total)
            MangaPage(visible(combined), total, (page - 1) * PAGE_SIZE)
        }
    }

    /** Shinigami, Komiku, Kiryuu and Webtoon search results for [query]; empty when a source is off or fails. */
    suspend fun searchIndonesia(query: String): List<Manga> = withContext(Dispatchers.IO) {
        coroutineScope {
            suspend fun <T> quiet(block: suspend () -> List<T>): List<T> =
                runCatching { withTimeoutOrNull(ID_TIMEOUT_MS) { block() } }.getOrNull().orEmpty()
            val shinigamiHits = async { quiet { shinigami?.browse(null, query)?.items.orEmpty() } }
            val komikuHits = async { quiet { komiku?.search(query).orEmpty() } }
            val kiryuuHits = async { quiet { kiryuu?.search(query).orEmpty() } }
            val webtoonHits = async { quiet { webtoon?.search(query).orEmpty() } }
            visible(dedupeByTitle((shinigamiHits.await() + kiryuuHits.await() + komikuHits.await() + webtoonHits.await()).distinctBy { it.id }))
        }
    }

    /** Paged Indonesian search (Shinigami supports pages); Komiku/Kiryuu/Webtoon included on page 1. */
    suspend fun searchIndonesiaPaged(query: String, page: Int = 1): MangaPage = withContext(Dispatchers.IO) {
        coroutineScope {
            suspend fun <T> quiet(block: suspend () -> List<T>): List<T> =
                runCatching { withTimeoutOrNull(ID_TIMEOUT_MS) { block() } }.getOrNull().orEmpty()
            val shinigamiPage = async {
                runCatching { withTimeoutOrNull(ID_TIMEOUT_MS) { shinigami?.browse(null, query, page) } }.getOrNull()
            }
            val kiryuuHits = async { if (page == 1) quiet { kiryuu?.search(query).orEmpty() } else emptyList() }
            val komikuHits = async { if (page == 1) quiet { komiku?.search(query).orEmpty() } else emptyList() }
            val webtoonHits = async { if (page == 1) quiet { webtoon?.search(query).orEmpty() } else emptyList() }
            val sh = shinigamiPage.await()
            val items = dedupeByTitle((sh?.items.orEmpty() + kiryuuHits.await() + komikuHits.await() + webtoonHits.await()).distinctBy { it.id })
            val shTotal = sh?.total ?: 0
            val shHasMore = sh != null && sh.items.isNotEmpty() && page * PAGE_SIZE < shTotal
            val total = when {
                shHasMore -> (page * PAGE_SIZE) + 1
                page == 1 -> items.size
                else -> (page - 1) * PAGE_SIZE + (sh?.items?.size ?: 0)
            }
            MangaPage(visible(items), total, (page - 1) * PAGE_SIZE)
        }
    }

    /** English results from MangaPark & MangaKakalot (compat name kept for callers). */
    suspend fun searchComix(query: String): List<Manga> = try {
        withTimeoutOrNull(EN_TIMEOUT_MS) { searchEnglish(query) }.orEmpty()
    } catch (_: CancellationException) {
        throw CancellationException()
    } catch (_: Exception) {
        emptyList()
    }

    /** Popular English titles from MangaPark & MangaKakalot (compat name kept for callers). */
    suspend fun popularComix(page: Int = 1, type: MangaType? = null): MangaPage {
        val items = runCatching { withTimeoutOrNull(EN_TIMEOUT_MS) { browseEnglish(page) } }.getOrNull().orEmpty()
        val total = if (items.size >= PAGE_SIZE / 2) Int.MAX_VALUE else items.size
        return MangaPage(visible(items), total, (page - 1) * PAGE_SIZE)
    }

    /** Popular Komiku titles; [page] is 1-based, 10 per page. */
    suspend fun popularKomiku(page: Int = 1, type: MangaType? = null, genre: String? = null): MangaPage = withContext(Dispatchers.IO) {
        komiku?.browse("meta_value_num", page, type?.slug, genre)?.let { it.copy(items = visible(it.items)) }
            ?: MangaPage(emptyList(), 0, 0)
    }

    fun language(): String = appLanguage()

    /** A MangaPark/MangaKakalot entry for a title (tries each name), or null. */
    suspend fun findOnComix(names: List<String>): Manga? = findEnglish(names)

    private suspend fun findEnglish(names: List<String>): Manga? {
        for (name in names.filter { it.isNotBlank() }.distinct().take(3)) {
            val hits = runCatching { searchEnglish(name) }.getOrNull().orEmpty()
            val hit = hits.firstOrNull { sameTitle(name, it.title, it.altTitles) } ?: hits.firstOrNull()
            if (hit != null && names.any { sameTitle(it, hit.title, hit.altTitles) }) return hit
        }
        return runCatching { mangaPark?.find(names) }.getOrNull() ?: runCatching { kakaManga?.find(names) }.getOrNull()
    }

    /** The first source that has a title by one of [names]. Never throws. */
    suspend fun findAnywhere(names: List<String>): Manga? {
        suspend fun look(block: suspend () -> Manga?) = runCatching { withTimeoutOrNull(LOOKUP_TIMEOUT_MS) { block() } }.getOrNull()
        return look { findEnglish(names) }
            ?: look { shinigami?.find(names) }
            ?: look { kiryuu?.find(names) }
            ?: look { komiku?.find(names) }
            ?: look { webtoon?.find(names) }
            ?: look { rawkuma?.find(names) }
    }

    /** [manga] plus the same title on the other sources; a lookup that fails or takes over timeout is left out. */
    suspend fun sources(manga: Manga): List<Manga> = withContext(Dispatchers.IO) {
        sourceCache[manga.id]?.let { return@withContext it }
        coroutineScope {
            val names = listOf(manga.title) + manga.altTitles.filter { n -> n.count(Char::isLetterOrDigit) >= 5 }
            suspend fun look(block: suspend () -> Manga?) = runCatching { withTimeoutOrNull(LOOKUP_TIMEOUT_MS) { block() } }.getOrNull()
            val others = listOfNotNull(
                if (isShinigamiId(manga.id)) null else async { look { shinigami?.find(names) } },
                if (isKomikuId(manga.id)) null else async { look { komiku?.find(names) } },
                if (isKiryuuId(manga.id)) null else async { look { kiryuu?.find(names) } },
                if (isWebtoonId(manga.id)) null else async { look { webtoon?.find(names) } },
                if (isKakaMangaId(manga.id)) null else async { look { kakaManga?.find(names) } },
                if (isMangaParkId(manga.id)) null else async { look { mangaPark?.find(names) } },
                rawkuma?.takeIf { !isRawkumaId(manga.id) && manga.allowsRawkuma() }
                    ?.let { source -> async { look { source.find(names) } } },
            ).awaitAll().filterNotNull()
            (listOf(manga) + others).distinctBy { it.id }.also { sourceCache[manga.id] = it }
        }
    }

    /** Every chapter of [manga] on every source, all languages. Fails only if every source fails. */
    suspend fun mergedChapters(manga: Manga): List<MangaChapter> = withContext(Dispatchers.IO) {
        mergedCache[manga.id]?.let { return@withContext it }
        coroutineScope {
            val found = sources(manga)
            val results = found.mapIndexed { i, m ->
                async {
                    runCatching {
                        if (i == 0) withTimeoutOrNull(PRIMARY_CHAPTERS_TIMEOUT_MS) { chapters(m.id) }
                            ?: throw java.io.IOException("Chapters unavailable")
                        else withTimeoutOrNull(OTHER_CHAPTERS_TIMEOUT_MS) { chapters(m.id) }.orEmpty()
                    }
                }
            }.awaitAll()
            val merged = results.flatMap { it.getOrDefault(emptyList()) }
            if (merged.isNotEmpty()) return@coroutineScope merged.also { mergedCache[manga.id] = it }
            // Primary yielded nothing: actively discover alternatives by title.
            if (results.firstOrNull()?.isFailure == true || merged.isEmpty()) {
                val names = (listOf(manga.title) + manga.altTitles).filter { it.isNotBlank() }.distinct()
                val knownIds = found.mapTo(HashSet()) { it.id }
                val alts = findAlternatives(names, includeRaw = manga.allowsRawkuma()).filter { it.id !in knownIds }
                if (alts.isNotEmpty()) {
                    val extra = alts.map { m ->
                        async { runCatching { withTimeoutOrNull(OTHER_CHAPTERS_TIMEOUT_MS) { chapters(m.id) }.orEmpty() } }
                    }.awaitAll().flatMap { it.getOrDefault(emptyList()) }
                    if (extra.isNotEmpty()) return@coroutineScope extra.also { mergedCache[manga.id] = it }
                }
            }
            if (results.all { it.isFailure }) throw (results.first().exceptionOrNull() ?: notFound())
            merged.also { mergedCache[manga.id] = it }
        }
    }

    fun clearMerged(mangaId: String) {
        sourceCache.remove(mangaId)
        mergedCache.remove(mangaId)
    }

    private suspend fun findAlternatives(names: List<String>, includeRaw: Boolean = true): List<Manga> = coroutineScope {
        val lookups = buildList<suspend () -> Manga?> {
            if (mangaPark != null) add { mangaPark.find(names) }
            if (kakaManga != null) add { kakaManga.find(names) }
            if (webtoon != null) add { webtoon.find(names) }
            if (shinigami != null) add { shinigami.find(names) }
            if (kiryuu != null) add { kiryuu.find(names) }
            if (komiku != null) add { komiku.find(names) }
            if (includeRaw && rawkuma != null) add { rawkuma.find(names) }
        }
        if (lookups.isEmpty()) return@coroutineScope emptyList()
        lookups.map { fn -> async { runCatching { withTimeoutOrNull(LOOKUP_TIMEOUT_MS) { fn() } }.getOrNull() } }
            .awaitAll().filterNotNull().distinctBy { it.id }
    }

    suspend fun detail(id: String): Manga = withContext(Dispatchers.IO) {
        when {
            isShinigamiId(id) -> shinigami?.detail(id)
            isKomikuId(id) -> komiku?.detail(id)
            isKiryuuId(id) -> kiryuu?.detail(id)
            isWebtoonId(id) -> webtoon?.detail(id)
            isKakaMangaId(id) -> kakaManga?.detail(id)
            isMangaParkId(id) -> mangaPark?.detail(id)
            isRawkumaId(id) -> rawkuma?.detail(id)
            else -> null
        } ?: throw notFound()
    }

    suspend fun chapters(id: String): List<MangaChapter> = withContext(Dispatchers.IO) {
        when {
            isShinigamiId(id) -> shinigami?.chapters(id).orEmpty()
            isKomikuId(id) -> komiku?.chapters(id).orEmpty()
            isKiryuuId(id) -> kiryuu?.chapters(id).orEmpty()
            isWebtoonId(id) -> webtoon?.chapters(id).orEmpty()
            isKakaMangaId(id) -> kakaManga?.chapters(id).orEmpty()
            isMangaParkId(id) -> mangaPark?.chapters(id).orEmpty()
            isRawkumaId(id) -> rawkuma?.chapters(id).orEmpty()
            else -> emptyList()
        }
    }

    /** Release feed (best-effort). Comix removed; returns cached/empty if unavailable. */
    suspend fun latestOngoingChapters(limit: Int = 100): List<MangaRelease> {
        val cached = releaseCache?.takeIf { now() - it.first < RELEASES_TTL_MS }
        if (cached != null) return cached.second
        // No Comix feed; keep notifications non-fatal.
        val releases = emptyList<MangaRelease>()
        releaseCache = now() to releases
        return releases
    }

    suspend fun pages(chapterId: String, dataSaver: Boolean = false, forceRefresh: Boolean = false): List<String> = withContext(Dispatchers.IO) {
        when {
            isShinigamiId(chapterId) -> shinigami?.pages(chapterId).orEmpty()
            isKomikuId(chapterId) -> komiku?.pages(chapterId).orEmpty()
            isKiryuuId(chapterId) -> kiryuu?.pages(chapterId).orEmpty()
            isWebtoonId(chapterId) -> webtoon?.pages(chapterId).orEmpty()
            isKakaMangaId(chapterId) -> kakaManga?.pages(chapterId).orEmpty()
            isMangaParkId(chapterId) -> mangaPark?.pages(chapterId).orEmpty()
            isRawkumaId(chapterId) -> rawkuma?.pages(chapterId).orEmpty()
            else -> emptyList()
        }
    }

    /** Aggregated genre list from all anime/manga sources used by FuwaStream (deduped, cleaned). */
    suspend fun tags(): List<MangaTag> = mangaGenresFromAllSources()
        .filter { mature() || !isMatureAnimeGenre(it) }
        .map { name -> MangaTag(id = name, name = name, group = "genre") }

    /** Rawkuma has Japanese originals; it is only relevant to Manga entries (unknown type still passes). */
    private fun Manga.allowsRawkuma(): Boolean =
        type == null || (!type.equals("Manhwa", ignoreCase = true) && !type.equals("Manhua", ignoreCase = true))

    private fun notFound() = UiTextException(UiText(R.string.manga_error_not_found))

    private companion object {
        const val PAGE_SIZE = 30
        const val LOOKUP_TIMEOUT_MS = 8_000L
        /** Indonesian sources answer fast or not at all; don't let one hold the others' results back. */
        const val ID_TIMEOUT_MS = 8_000L
        const val OTHER_CHAPTERS_TIMEOUT_MS = 15_000L
        const val PRIMARY_CHAPTERS_TIMEOUT_MS = 20_000L
        const val EN_TIMEOUT_MS = 20_000L
        /** Cloudflare sometimes stalls Rawkuma; never hold the other sources' results for it. */
        const val RAWKUMA_TIMEOUT_MS = 12_000L
        const val RELEASES_TTL_MS = 30 * 60_000L
        const val BROWSE_TTL_MS = 5 * 60_000L
    }
}
