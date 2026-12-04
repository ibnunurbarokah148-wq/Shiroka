package com.fuwanime

import com.fuwanime.data.local.NovelProgressDao
import com.fuwanime.data.local.NovelProgressEntity
import com.fuwanime.data.novel.Novel
import com.fuwanime.data.novel.NovelChapter
import com.fuwanime.data.novel.NovelChapterContent
import com.fuwanime.data.novel.NovelProvider
import com.fuwanime.data.novel.NovelRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test

private class FakeNovelProgressDao : NovelProgressDao {
    private val rows = MutableStateFlow<List<NovelProgressEntity>>(emptyList())
    override fun observeAll(): Flow<List<NovelProgressEntity>> = rows
    override fun observe(slug: String): Flow<NovelProgressEntity?> = rows.map { list -> list.firstOrNull { it.slug == slug } }
    override suspend fun upsert(entity: NovelProgressEntity) {
        rows.value = rows.value.filterNot { it.slug == entity.slug } + entity
    }
    override suspend fun delete(slug: String) {
        rows.value = rows.value.filterNot { it.slug == slug }
    }
    override suspend fun all(): List<NovelProgressEntity> = rows.value
}

private class StubNovelProvider(
    override val sourceId: String,
    override val sourceName: String,
    private val prefix: String,
    private val items: List<Novel>,
) : NovelProvider {
    override fun handles(novelId: String): Boolean = novelId.startsWith(prefix)
    override suspend fun browse(page: Int): List<Novel> = items
    override suspend fun search(query: String): List<Novel> = items.filter { it.title.contains(query, ignoreCase = true) }
    override suspend fun detail(novelId: String): Novel = items.first { it.id == novelId }
    override suspend fun chapters(novelId: String): List<NovelChapter> =
        listOf(NovelChapter("$prefix|1", 1, "Bab 1 ($sourceName)", sourceId = sourceId))
    override suspend fun chapterContent(novelId: String, chapter: NovelChapter): NovelChapterContent =
        NovelChapterContent(chapter.title, listOf("Konten dari $sourceName"))
}

class NovelRepositoryTest {
    private val rn = StubNovelProvider(
        "rn", "RanahNovel", "rn:",
        listOf(
            Novel("rn:slime", "Tensei Shitara Slime Datta Ken", "rn", "RanahNovel"),
            Novel("rn:overlord", "Overlord", "rn", "RanahNovel"),
        ),
    )
    private val kt = StubNovelProvider(
        "kt", "Kaori TL", "kt:",
        listOf(
            Novel("kt:Tensei Shitara Slime Datta Ken [LN]", "Tensei Shitara Slime Datta Ken [LN]", "kt", "Kaori TL"),
            Novel("kt:Magical Explorer", "Magical Explorer", "kt", "Kaori TL"),
        ),
    )

    @Test
    fun browseDeduplicatesAcrossProvidersAndFindSourcesReturnsBoth() = runBlocking {
        val repo = NovelRepository(OkHttpClient(), FakeNovelProgressDao(), providers = listOf(rn, kt))
        val merged = repo.browseAll(1)
        assertEquals(listOf("rn:slime", "rn:overlord", "kt:Magical Explorer"), merged.map { it.id })

        val variants = repo.findSources(merged.first())
        assertEquals(listOf("rn", "kt"), variants.map { it.sourceId })

        val rnContent = repo.chapterContent("rn:slime", repo.chapters("rn:slime").first())
        val ktContent = repo.chapterContent("kt:Tensei Shitara Slime Datta Ken [LN]", repo.chapters("kt:Tensei Shitara Slime Datta Ken [LN]").first())
        assertEquals("Konten dari RanahNovel", rnContent.paragraphs.first())
        assertEquals("Konten dari Kaori TL", ktContent.paragraphs.first())
    }
}
