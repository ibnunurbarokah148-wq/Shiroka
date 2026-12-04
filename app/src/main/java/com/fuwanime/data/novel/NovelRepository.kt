package com.fuwanime.data.novel

import com.fuwanime.data.dedupeByMediaTitle
import com.fuwanime.data.local.CollectionStatus
import com.fuwanime.data.local.NovelFavoriteDao
import com.fuwanime.data.local.NovelFavoriteEntity
import com.fuwanime.data.local.NovelProgressDao
import com.fuwanime.data.local.NovelProgressEntity
import com.fuwanime.data.sameMediaTitle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Multi-source Light Novel repository (RanahNovel + Kaori Translation) with cross-source
 * deduplication, in-detail source switching, reading progress, and bookmarks.
 */
class NovelRepository(
    client: OkHttpClient,
    private val progressDao: NovelProgressDao,
    private val favoriteDao: NovelFavoriteDao? = null,
    val providers: List<NovelProvider> = listOf(
        RanahNovelSource(client),
        KaoriTranslationSource(client),
    ),
) {
    private val novelCache = ConcurrentHashMap<String, Novel>()
    private val chaptersCache = ConcurrentHashMap<String, List<NovelChapter>>()
    private val sourcesCache = ConcurrentHashMap<String, List<NovelSourceVariant>>()
    private val browseCache = ConcurrentHashMap<Int, Pair<Long, List<Novel>>>()

    private fun providerFor(novelId: String): NovelProvider =
        providers.firstOrNull { it.handles(novelId) } ?: providers.first()

    /** Single-provider browse compatibility helper. */
    suspend fun browse(page: Int = 1): List<Novel> = browseAll(page)

    /** Single-provider search compatibility helper. */
    suspend fun search(query: String): List<Novel> = searchAll(query)

    /** Concurrently browses all novel providers and collapses duplicate titles (5-min cache). */
    suspend fun browseAll(page: Int = 1): List<Novel> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        browseCache[page]?.takeIf { now - it.first < BROWSE_TTL_MS }?.let { return@withContext it.second }
        coroutineScope {
            val lists = providers.map { p ->
                async {
                    try {
                        withTimeoutOrNull(PROVIDER_TIMEOUT_MS) { p.browse(page) }.orEmpty()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            }.awaitAll().flatten()
            lists.forEach { novelCache[it.id] = it }
            val result = dedupeByMediaTitle(lists.distinctBy { it.id }, { it.title }, { it.altTitles })
            if (result.isNotEmpty()) browseCache[page] = System.currentTimeMillis() to result
            result
        }
    }

    /** Concurrently searches all novel providers and collapses duplicate titles. */
    suspend fun searchAll(query: String): List<Novel> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        coroutineScope {
            val lists = providers.map { p ->
                async {
                    try {
                        withTimeoutOrNull(PROVIDER_TIMEOUT_MS) { p.search(q) }.orEmpty()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            }.awaitAll().flatten()
            lists.forEach { novelCache[it.id] = it }
            dedupeByMediaTitle(lists.distinctBy { it.id }, { it.title }, { it.altTitles })
        }
    }

    suspend fun detail(novelId: String): Novel = withContext(Dispatchers.IO) {
        providerFor(novelId).detail(novelId).also { novelCache[it.id] = it }
    }

    suspend fun chapters(novelId: String): List<NovelChapter> = withContext(Dispatchers.IO) {
        chaptersCache[novelId] ?: providerFor(novelId).chapters(novelId).also {
            if (it.isNotEmpty()) chaptersCache[novelId] = it
        }
    }

    suspend fun chapterContent(novelId: String, chapter: NovelChapter): NovelChapterContent = withContext(Dispatchers.IO) {
        providerFor(novelId).chapterContent(novelId, chapter)
    }

    /** Legacy plain-text helper for callers expecting String. */
    suspend fun chapterText(novelId: String, number: Int): String {
        val list = chapters(novelId)
        val target = list.firstOrNull { it.number == number } ?: NovelChapter(id = "", number = number)
        return chapterContent(novelId, target).paragraphs.joinToString("\n\n")
    }

    /** Finds alternate light-novel providers hosting the same title. */
    suspend fun findSources(novel: Novel): List<NovelSourceVariant> {
        sourcesCache[novel.id]?.let { return it }
        val current = NovelSourceVariant(
            novelId = novel.id,
            sourceId = novel.sourceId.ifBlank { providerFor(novel.id).sourceId },
            sourceName = novel.sourceName.ifBlank { providerFor(novel.id).sourceName },
            title = novel.title,
        )
        val q = novel.title.trim()
        if (q.length < 2) return listOf(current)
        return withContext(Dispatchers.IO) {
            coroutineScope {
                val alts = providers.filter { !it.handles(novel.id) }.map { p ->
                    async {
                        val hits = runCatching { withTimeoutOrNull(PROVIDER_TIMEOUT_MS) { p.search(q) } }
                            .getOrNull().orEmpty()
                        hits.firstOrNull { sameMediaTitle(novel.title, it.title, it.altTitles + novel.altTitles) }
                            ?.let { match ->
                                novelCache[match.id] = match
                                NovelSourceVariant(match.id, p.sourceId, p.sourceName, match.title)
                            }
                    }
                }.awaitAll().filterNotNull()
                (listOf(current) + alts).distinctBy { it.sourceId }.also {
                    sourcesCache[novel.id] = it
                }
            }
        }
    }

    val progress: Flow<List<NovelProgressEntity>> = progressDao.observeAll()
    fun progressFor(novelId: String): Flow<NovelProgressEntity?> = progressDao.observe(novelId)

    suspend fun saveProgress(novel: Novel, chapter: NovelChapter) = progressDao.upsert(
        NovelProgressEntity(
            slug = novel.id,
            title = novel.title,
            cover = novel.cover,
            chapterNumber = chapter.number,
            chapterTitle = chapter.title,
            chapterId = chapter.id,
        ),
    )

    suspend fun removeProgress(novelId: String) = progressDao.delete(novelId)

    val favorites: Flow<List<NovelFavoriteEntity>>? get() = favoriteDao?.observeAll()
    fun isFavorite(novelId: String): Flow<Boolean>? = favoriteDao?.observeIsFavorite(novelId)

    suspend fun toggleFavorite(novel: Novel, favorite: Boolean) {
        val dao = favoriteDao ?: return
        if (favorite) {
            dao.upsert(
                NovelFavoriteEntity(
                    novelId = novel.id,
                    title = novel.title,
                    cover = novel.cover,
                    sourceName = novel.sourceName,
                    collectionStatus = CollectionStatus.IN_PROGRESS.name,
                ),
            )
        } else {
            dao.delete(novel.id)
        }
    }

    suspend fun setCollectionStatus(novel: Novel, status: CollectionStatus?) {
        val dao = favoriteDao ?: return
        if (status == null) {
            dao.delete(novel.id)
        } else {
            dao.upsert(
                NovelFavoriteEntity(
                    novelId = novel.id,
                    title = novel.title,
                    cover = novel.cover,
                    sourceName = novel.sourceName,
                    collectionStatus = status.name,
                ),
            )
        }
    }

    private companion object {
        const val PROVIDER_TIMEOUT_MS = 10_000L
        const val BROWSE_TTL_MS = 5 * 60_000L
    }
}
