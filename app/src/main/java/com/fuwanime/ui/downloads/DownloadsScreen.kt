package com.fuwanime.ui.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.fuwanime.FuwaApp
import com.fuwanime.data.DownloadItem
import com.fuwanime.data.DownloadState
import com.fuwanime.data.local.DownloadEntity
import com.fuwanime.data.local.MangaDownloadEntity
import com.fuwanime.data.local.MangaDownloadState
import com.fuwanime.data.manga.Manga
import com.fuwanime.data.manga.MangaChapter
import com.fuwanime.data.manga.MangaStatus
import com.fuwanime.ui.components.LocalNavBarPadding
import com.fuwanime.util.formatBytes
import kotlinx.coroutines.launch

private enum class DownloadFilter(val label: String) {
    ALL("Semua"),
    ACTIVE("Mengunduh & Antrean"),
    DONE("Selesai"),
    FAILED("Gagal"),
}

/**
 * Unified Downloads screen (DESIGN.md Section 11):
 * Shows Anime & Manga offline downloads grouped by status with storage summary,
 * retry/delete actions, and direct tap-to-play / tap-to-read.
 */
@Composable
fun DownloadsRoute(
    onPlayEpisode: (DownloadEntity) -> Unit,
    onReadChapter: (mangaId: String, chapterId: String) -> Unit,
) {
    val context = LocalContext.current
    val res = context.resources
    val container = (context.applicationContext as FuwaApp).container
    val scope = rememberCoroutineScope()

    val animeDownloads by container.downloadRepository.downloads.collectAsStateWithLifecycle(initialValue = emptyList())
    val mangaDownloads by container.mangaDownloadDao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    var filter by rememberSaveable { mutableStateOf(DownloadFilter.ALL) }

    val filteredAnime = remember(animeDownloads, filter) {
        when (filter) {
            DownloadFilter.ALL -> animeDownloads
            DownloadFilter.ACTIVE -> animeDownloads.filter { it.inProgress }
            DownloadFilter.DONE -> animeDownloads.filter { it.state == DownloadState.DONE }
            DownloadFilter.FAILED -> animeDownloads.filter { it.state == DownloadState.FAILED }
        }
    }
    val filteredManga = remember(mangaDownloads, filter) {
        when (filter) {
            DownloadFilter.ALL -> mangaDownloads
            DownloadFilter.ACTIVE -> mangaDownloads.filter {
                it.state == MangaDownloadState.QUEUED.name || it.state == MangaDownloadState.RUNNING.name
            }
            DownloadFilter.DONE -> mangaDownloads.filter { it.state == MangaDownloadState.DONE.name }
            DownloadFilter.FAILED -> mangaDownloads.filter { it.state == MangaDownloadState.FAILED.name }
        }
    }

    val totalBytes = remember(animeDownloads, mangaDownloads) {
        animeDownloads.filter { it.state == DownloadState.DONE }.sumOf { it.totalBytes.coerceAtLeast(it.downloadedBytes) } +
            mangaDownloads.filter { it.state == MangaDownloadState.DONE.name }.sumOf { it.bytes }
    }
    val activeCount = animeDownloads.count { it.inProgress } +
        mangaDownloads.count { it.state == MangaDownloadState.QUEUED.name || it.state == MangaDownloadState.RUNNING.name }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Text(
            "Unduhan",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
        )

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        ) {
            Row(
                Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.DownloadForOffline, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text("Penyimpanan Offline", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${formatBytes(res, totalBytes)} terpakai · $activeCount dalam antrean",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(DownloadFilter.entries) { item ->
                FilterChip(
                    selected = filter == item,
                    onClick = { filter = item },
                    label = { Text(item.label) },
                    shape = RoundedCornerShape(14.dp),
                )
            }
        }

        if (filteredAnime.isEmpty() && filteredManga.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(bottom = LocalNavBarPadding.current), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Rounded.DownloadForOffline,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(48.dp),
                    )
                    Text("Belum ada unduhan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Episode anime dan chapter manga yang diunduh akan muncul di sini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp + LocalNavBarPadding.current),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (filteredAnime.isNotEmpty()) {
                    item(key = "anime-sec") {
                        Text(
                            "Anime (${filteredAnime.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    items(filteredAnime, key = { "a-${it.entity.episodeId}" }) { item ->
                        AnimeDownloadRow(
                            item = item,
                            onOpen = { if (item.state == DownloadState.DONE) onPlayEpisode(item.entity) },
                            onDelete = { scope.launch { container.downloadRepository.delete(item.entity.episodeId) } },
                        )
                    }
                }
                if (filteredManga.isNotEmpty()) {
                    item(key = "manga-sec") {
                        Text(
                            "Manga (${filteredManga.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    items(filteredManga, key = { "m-${it.chapterId}" }) { row ->
                        MangaDownloadRow(
                            row = row,
                            onOpen = {
                                if (row.state == MangaDownloadState.DONE.name) {
                                    onReadChapter(row.mangaId, row.chapterId)
                                }
                            },
                            onRetry = {
                                scope.launch {
                                    container.mangaDownloads.enqueue(
                                        Manga(row.mangaId, row.mangaTitle, row.coverUrl, "", emptyList(), MangaStatus.UNKNOWN, null, null),
                                        listOf(MangaChapter(row.chapterId, row.chapterNumber, row.chapterLabel, row.language, null, 1, null, row.createdAt)),
                                    ) { row.chapterLabel }
                                }
                            },
                            onDelete = { scope.launch { container.mangaDownloads.delete(row.chapterId) } },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimeDownloadRow(
    item: DownloadItem,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val res = LocalContext.current.resources
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onOpen),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = item.entity.animePoster.ifBlank { null },
                contentDescription = item.entity.animeTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(54.dp, 74.dp).clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.entity.animeTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "Ep ${item.entity.episodeNumber} · ${item.entity.quality}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (item.inProgress) {
                    LinearProgressIndicator(progress = { item.progress }, modifier = Modifier.fillMaxWidth().height(4.dp))
                } else {
                    val statusText = when (item.state) {
                        DownloadState.DONE -> "Selesai · ${formatBytes(res, item.totalBytes.coerceAtLeast(item.downloadedBytes))}"
                        DownloadState.FAILED -> "Gagal mengunduh"
                        else -> item.state.name
                    }
                    Text(
                        statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.state == DownloadState.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            if (item.state == DownloadState.DONE) {
                IconButton(onClick = onOpen) { Icon(Icons.Rounded.PlayArrow, "Putar", tint = MaterialTheme.colorScheme.primary) }
            }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
private fun MangaDownloadRow(
    row: MangaDownloadEntity,
    onOpen: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
) {
    val res = LocalContext.current.resources
    val isDone = row.state == MangaDownloadState.DONE.name
    val isFailed = row.state == MangaDownloadState.FAILED.name
    val isRunning = row.state == MangaDownloadState.RUNNING.name || row.state == MangaDownloadState.QUEUED.name
    val progress = if (row.pageCount > 0) (row.pagesDone.toFloat() / row.pageCount).coerceIn(0f, 1f) else 0f
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onOpen),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = row.coverUrl,
                contentDescription = row.mangaTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(54.dp, 74.dp).clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(row.mangaTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(row.chapterLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                when {
                    isRunning -> LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(4.dp))
                    isDone -> Text(
                        "Selesai · ${row.pageCount} hal · ${formatBytes(res, row.bytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    isFailed -> Text("Gagal mengunduh", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
            when {
                isDone -> IconButton(onClick = onOpen) { Icon(Icons.Rounded.MenuBook, "Baca", tint = MaterialTheme.colorScheme.primary) }
                isFailed -> IconButton(onClick = onRetry) { Icon(Icons.Rounded.Refresh, "Coba lagi", tint = MaterialTheme.colorScheme.primary) }
                else -> Icon(Icons.Rounded.DownloadDone, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp))
            }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, "Hapus", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}
