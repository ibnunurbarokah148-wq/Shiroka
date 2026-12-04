package com.fuwanime.data.novel

/** Unified light-novel entry across multiple scrapers. [id] is prefixed (`rn:` or `kt:`). */
data class Novel(
    val id: String,
    val title: String,
    val sourceId: String = "",
    val sourceName: String = "",
    val cover: String = "",
    val synopsis: String = "",
    val author: String = "",
    val genres: List<String> = emptyList(),
    val status: String = "",
    val rating: String = "",
    val altTitles: List<String> = emptyList(),
    val tocUrl: String = "",
)

/** One light-novel chapter; [id] uniquely identifies it across providers and URL-backed chapters. */
data class NovelChapter(
    val id: String,
    val number: Int,
    val title: String = "",
    val url: String = "",
    val volume: String = "",
    val sourceId: String = "",
)

/** Parsed chapter prose and optional inline Light Novel illustrations. */
data class NovelChapterContent(
    val title: String,
    val paragraphs: List<String>,
    val images: List<String> = emptyList(),
)

/** Alternate provider hosting the same novel title. */
data class NovelSourceVariant(
    val novelId: String,
    val sourceId: String,
    val sourceName: String,
    val title: String,
)

/** Common contract for light-novel scrapers (RanahNovel, Kaori Translation, ...). */
interface NovelProvider {
    val sourceId: String
    val sourceName: String
    fun handles(novelId: String): Boolean
    suspend fun browse(page: Int = 1): List<Novel>
    suspend fun search(query: String): List<Novel>
    suspend fun detail(novelId: String): Novel
    suspend fun chapters(novelId: String): List<NovelChapter>
    suspend fun chapterContent(novelId: String, chapter: NovelChapter): NovelChapterContent
}
