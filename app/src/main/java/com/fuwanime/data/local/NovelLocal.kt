package com.fuwanime.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Last-read chapter of one light novel, so "Lanjut baca" can jump straight back in. */
@Entity(tableName = "novel_progress")
data class NovelProgressEntity(
    @PrimaryKey val slug: String,
    val title: String,
    val cover: String = "",
    val chapterNumber: Int,
    val chapterTitle: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "''") val chapterId: String = "",
)

/** Bookmarked light novel for the unified Library screen. */
@Entity(tableName = "novel_favorites")
data class NovelFavoriteEntity(
    @PrimaryKey val novelId: String,
    val title: String,
    val cover: String = "",
    val sourceName: String = "",
    val addedAt: Long = System.currentTimeMillis(),
    val collectionStatus: String = CollectionStatus.PLANNED.name,
)

@Dao
interface NovelProgressDao {
    @Query("SELECT * FROM novel_progress ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<NovelProgressEntity>>

    @Query("SELECT * FROM novel_progress WHERE slug = :slug")
    fun observe(slug: String): Flow<NovelProgressEntity?>

    @Upsert
    suspend fun upsert(entity: NovelProgressEntity)

    @Query("DELETE FROM novel_progress WHERE slug = :slug")
    suspend fun delete(slug: String)

    @Query("SELECT * FROM novel_progress")
    suspend fun all(): List<NovelProgressEntity>
}

@Dao
interface NovelFavoriteDao {
    @Query("SELECT * FROM novel_favorites ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<NovelFavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM novel_favorites WHERE novelId = :novelId)")
    fun observeIsFavorite(novelId: String): Flow<Boolean>

    @Query("SELECT collectionStatus FROM novel_favorites WHERE novelId = :novelId")
    fun observeStatus(novelId: String): Flow<String?>

    @Upsert
    suspend fun upsert(entity: NovelFavoriteEntity)

    @Query("DELETE FROM novel_favorites WHERE novelId = :novelId")
    suspend fun delete(novelId: String)

    @Query("SELECT * FROM novel_favorites")
    suspend fun all(): List<NovelFavoriteEntity>

    @Query("DELETE FROM novel_favorites")
    suspend fun clear()
}
