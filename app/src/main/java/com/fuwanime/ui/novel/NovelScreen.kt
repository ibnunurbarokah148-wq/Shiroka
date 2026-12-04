package com.fuwanime.ui.novel

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.fuwanime.FuwaApp
import com.fuwanime.data.novel.Novel
import kotlinx.coroutines.launch

/** Multi-source Light Novel catalog & search (RanahNovel + Kaori Translation, deduplicated). */
@Composable
fun NovelRoute(onNovel: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = (context.applicationContext as FuwaApp).container.novelRepository
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    val novels = remember { mutableStateListOf<Novel>() }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        runCatching { repo.browseAll() }
            .onSuccess { novels.apply { clear(); addAll(it) }; error = null }
            .onFailure { error = it.message ?: "Gagal memuat" }
        loading = false
    }

    fun runSearch(q: String) {
        loading = true
        scope.launch {
            runCatching { if (q.isBlank()) repo.browseAll() else repo.searchAll(q) }
                .onSuccess { novels.apply { clear(); addAll(it) }; error = null }
                .onFailure { error = it.message ?: "Gagal memuat" }
            loading = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali") }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari light novel...") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    modifier = Modifier.weight(1f),
                    keyboardActions = KeyboardActions(onSearch = { runSearch(query) }),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                )
            }
        },
    ) { pad ->
        when {
            loading -> Box(Modifier.fillMaxSize().padding(pad), Alignment.Center) { CircularProgressIndicator() }
            novels.isEmpty() -> Box(Modifier.fillMaxSize().padding(pad).padding(24.dp), Alignment.Center) {
                Text(error ?: "Tidak ada light novel.", style = MaterialTheme.typography.bodyLarge)
            }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(pad),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(novels, key = { it.id }) { novel ->
                    NovelListCard(novel) { onNovel(novel.id) }
                }
            }
        }
    }
}

@Composable
fun NovelListCard(novel: Novel, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = novel.cover.ifBlank { null },
                contentDescription = novel.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(64.dp, 90.dp).clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (novel.sourceName.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            novel.sourceName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    novel.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (novel.genres.isNotEmpty()) {
                    Text(
                        novel.genres.take(3).joinToString(" • "),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (novel.synopsis.isNotBlank()) {
                    Text(
                        novel.synopsis,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
