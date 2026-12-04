package com.fuwanime.ui.novel

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.fuwanime.FuwaApp
import com.fuwanime.data.novel.Novel
import com.fuwanime.data.novel.NovelChapter
import com.fuwanime.data.novel.NovelSourceVariant
import kotlinx.coroutines.launch

/**
 * Light Novel detail screen (DESIGN.md Section 6): dark cyan gradient header,
 * bookmark toggle, expandable synopsis, cross-source selector ("Pilih Sumber"),
 * chapter sort, and direct resume.
 */
@Composable
fun NovelDetailRoute(
    novelId: String,
    onRead: (novelId: String, number: Int, chapterId: String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val repo = (context.applicationContext as FuwaApp).container.novelRepository
    val scope = rememberCoroutineScope()

    var activeId by rememberSaveable(novelId) { mutableStateOf(novelId) }
    var novel by remember { mutableStateOf<Novel?>(null) }
    var chapters by remember { mutableStateOf<List<NovelChapter>>(emptyList()) }
    var sources by remember { mutableStateOf<List<NovelSourceVariant>>(emptyList()) }
    var loadingSources by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var newestFirst by rememberSaveable { mutableStateOf(false) }
    var synopsisExpanded by rememberSaveable { mutableStateOf(false) }

    val progress by repo.progressFor(activeId).collectAsStateWithLifecycle(initialValue = null)
    val isFavorite by (repo.isFavorite(novelId)?.collectAsStateWithLifecycle(initialValue = false)
        ?: remember { mutableStateOf(false) })

    LaunchedEffect(activeId) {
        loading = true
        error = null
        runCatching {
            val det = repo.detail(activeId)
            val chs = repo.chapters(activeId)
            det to chs
        }.onSuccess { (det, chs) ->
            novel = det
            chapters = chs
            loading = false
            if (sources.isEmpty()) {
                loadingSources = true
                sources = runCatching { repo.findSources(det) }
                    .getOrElse { listOf(NovelSourceVariant(det.id, det.sourceId, det.sourceName, det.title)) }
                loadingSources = false
            }
        }.onFailure {
            error = it.message ?: "Gagal memuat detail novel"
            loading = false
        }
    }

    val displayedChapters = remember(chapters, newestFirst) {
        if (newestFirst) chapters.sortedByDescending { it.number } else chapters.sortedBy { it.number }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val n = novel
        if (loading && n == null) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        } else if (n == null) {
            Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(error ?: "Novel tidak ditemukan", color = MaterialTheme.colorScheme.error)
                    Button(onClick = onBack) { Text("Kembali") }
                }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp),
            ) {
                item(key = "header") {
                    Box(Modifier.fillMaxWidth()) {
                        if (n.cover.isNotBlank()) {
                            AsyncImage(
                                model = n.cover,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(230.dp),
                            )
                        } else {
                            Box(Modifier.fillMaxWidth().height(160.dp).background(MaterialTheme.colorScheme.surfaceContainerLow))
                        }
                        Box(
                            Modifier.matchParentSize().background(
                                Brush.verticalGradient(
                                    0f to MaterialTheme.colorScheme.background.copy(alpha = 0.35f),
                                    0.55f to MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                                    1f to MaterialTheme.colorScheme.background,
                                ),
                            ),
                        )
                        Row(
                            Modifier.padding(top = 88.dp, start = 20.dp, end = 20.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            AsyncImage(
                                model = n.cover.ifBlank { null },
                                contentDescription = n.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(114.dp)
                                    .aspectRatio(0.7f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                            )
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (n.sourceName.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text(
                                            n.sourceName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                Text(
                                    n.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (n.author.isNotBlank()) {
                                    Text(n.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (n.status.isNotBlank()) {
                                    Text(n.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }

                item(key = "actions") {
                    val resumeChapter = progress?.let { p ->
                        chapters.firstOrNull { it.id == p.chapterId } ?: chapters.firstOrNull { it.number == p.chapterNumber }
                    }
                    val firstChapter = chapters.minByOrNull { it.number }
                    val target = resumeChapter ?: firstChapter
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { target?.let { onRead(activeId, it.number, it.id) } },
                            enabled = target != null,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                when {
                                    resumeChapter != null -> "Lanjut Bab ${resumeChapter.number}"
                                    target != null -> "Mulai Baca"
                                    else -> "Belum Ada Bab"
                                },
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        FilledTonalIconButton(
                            onClick = { scope.launch { repo.toggleFavorite(n, !isFavorite) } },
                            modifier = Modifier
                                .size(50.dp)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                "Bookmark",
                                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (n.genres.isNotEmpty()) {
                    item(key = "genres") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(n.genres) { g ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(
                                        g,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (n.synopsis.isNotBlank()) {
                    item(key = "synopsis") {
                        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp).animateContentSize()) {
                            Text(
                                n.synopsis,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (synopsisExpanded) Int.MAX_VALUE else 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                            TextButton(
                                onClick = { synopsisExpanded = !synopsisExpanded },
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                Text(if (synopsisExpanded) "Lebih sedikit" else "Baca selengkapnya")
                            }
                        }
                    }
                }

                if (sources.isNotEmpty() || loadingSources) {
                    item(key = "sources") {
                        Column(Modifier.padding(top = 6.dp, bottom = 6.dp)) {
                            Row(
                                Modifier.padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Pilih Sumber", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (loadingSources) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(sources, key = { it.novelId }) { variant ->
                                    val selected = variant.novelId == activeId
                                    FilterChip(
                                        selected = selected,
                                        onClick = { if (!selected) activeId = variant.novelId },
                                        label = { Text(variant.sourceName, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "chaptersHeader") {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Daftar Bab (${displayedChapters.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { newestFirst = !newestFirst }) {
                            Icon(Icons.Rounded.SwapVert, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (newestFirst) "Terbaru" else "Terlama")
                        }
                    }
                }

                if (loading) {
                    item(key = "chLoading") {
                        Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(28.dp))
                        }
                    }
                } else if (displayedChapters.isEmpty()) {
                    item(key = "chEmpty") {
                        Text(
                            error ?: "Belum ada bab tersedia.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        )
                    }
                } else {
                    items(displayedChapters, key = { it.id.ifBlank { "n-${it.number}" } }) { ch ->
                        val isCurrent = progress?.let { it.chapterId == ch.id || it.chapterNumber == ch.number } == true
                        Surface(
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onRead(activeId, ch.number, ch.id) },
                        ) {
                            Row(
                                Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        ch.title.ifBlank { "Bab ${ch.number}" },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (ch.title.isNotBlank()) {
                                        Text(
                                            "Bab ${ch.number}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        IconButton(
            onClick = onBack,
            modifier = Modifier
                .statusBarsPadding()
                .padding(8.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f)),
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = MaterialTheme.colorScheme.onSurface)
        }
    }
}
