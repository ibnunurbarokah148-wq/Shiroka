package com.fuwanime.ui.novel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.fuwanime.FuwaApp
import com.fuwanime.data.novel.NovelChapter
import com.fuwanime.data.novel.NovelChapterContent
import com.fuwanime.ui.theme.PlusJakarta
import kotlin.math.roundToInt

enum class NovelReaderTheme(
    val label: String,
    val bg: Color,
    val text: Color,
    val surface: Color,
    val accent: Color,
) {
    MIDNIGHT("Midnight", Color(0xFF0B1020), Color(0xFFF2F7FF), Color(0xFF151F35), Color(0xFF55C8FF)),
    OLED_BLACK("OLED Black", Color(0xFF000000), Color(0xFFE8EEF7), Color(0xFF111622), Color(0xFF55C8FF)),
    PAPER("Paper", Color(0xFFF5EFE6), Color(0xFF1E2430), Color(0xFFE8DEC9), Color(0xFF1C6E99)),
    CYAN_NIGHT("Cyan Night", Color(0xFF081624), Color(0xFFD9F2FF), Color(0xFF0F2438), Color(0xFF80E5FF)),
}

enum class NovelFontChoice(val label: String, val family: FontFamily) {
    SANS("Sans-serif", PlusJakarta),
    SERIF("Serif", FontFamily.Serif),
    SYSTEM("System", FontFamily.Default),
}

/**
 * Premium Light Novel reader (DESIGN.md Section 9):
 * 4 themes (Midnight, OLED Black, Paper, Cyan Night), 3 fonts, customizable font size,
 * line spacing, paragraph spacing, margins, alignment, inline illustrations, and ToC drawer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NovelReaderRoute(
    novelId: String,
    number: Int,
    chapterId: String = "",
    onNavigate: (number: Int, chapterId: String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val repo = (context.applicationContext as FuwaApp).container.novelRepository

    var chapters by remember { mutableStateOf<List<NovelChapter>>(emptyList()) }
    var activeChapter by remember { mutableStateOf<NovelChapter?>(null) }
    var content by remember { mutableStateOf<NovelChapterContent?>(null) }
    var novelTitle by remember { mutableStateOf("Bab $number") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }

    // Reader customization state
    var theme by rememberSaveable { mutableStateOf(NovelReaderTheme.MIDNIGHT) }
    var fontChoice by rememberSaveable { mutableStateOf(NovelFontChoice.SANS) }
    var fontSize by rememberSaveable { mutableFloatStateOf(17f) }
    var lineHeightMult by rememberSaveable { mutableFloatStateOf(1.6f) }
    var paragraphSpace by rememberSaveable { mutableFloatStateOf(14f) }
    var marginDp by rememberSaveable { mutableFloatStateOf(20f) }
    var justified by rememberSaveable { mutableStateOf(false) }

    var controlsVisible by remember { mutableStateOf(true) }
    var showSettings by remember { mutableStateOf(false) }
    var showToc by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()

    LaunchedEffect(novelId, number, chapterId) {
        loading = true
        error = null
        content = null
        runCatching {
            val novel = repo.detail(novelId)
            val list = repo.chapters(novelId).sortedBy { it.number }
            chapters = list
            val ch = list.firstOrNull { chapterId.isNotBlank() && it.id == chapterId }
                ?: list.firstOrNull { it.number == number }
                ?: NovelChapter(id = chapterId, number = number)
            activeChapter = ch
            novelTitle = novel.title
            val body = repo.chapterContent(novelId, ch)
            runCatching { repo.saveProgress(novel, ch) }
            body
        }.onSuccess {
            content = it
            scroll.scrollTo(0)
        }.onFailure {
            error = it.message ?: "Gagal memuat bab"
        }
        loading = false
    }

    val currentIndex = remember(chapters, activeChapter) {
        val ch = activeChapter ?: return@remember -1
        chapters.indexOfFirst { (ch.id.isNotBlank() && it.id == ch.id) || it.number == ch.number }
    }
    val prevChapter = chapters.getOrNull(currentIndex - 1)
    val nextChapter = if (currentIndex >= 0) chapters.getOrNull(currentIndex + 1) else null

    Box(
        Modifier
            .fillMaxSize()
            .background(theme.bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { controlsVisible = !controlsVisible },
    ) {
        when {
            loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = theme.accent)
            error != null -> Column(
                Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(error!!, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                OutlinedButton(onClick = onBack) { Text("Kembali", color = theme.text) }
            }
            content == null || (content!!.paragraphs.isEmpty() && content!!.images.isEmpty()) -> Text(
                "Bab kosong.",
                color = theme.text.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
            )
            else -> {
                val c = content!!
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(scroll)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(
                            start = marginDp.dp,
                            end = marginDp.dp,
                            top = 68.dp,
                            bottom = 72.dp,
                        ),
                ) {
                    Text(
                        c.title.ifBlank { "Bab $number" },
                        color = theme.text,
                        fontFamily = fontChoice.family,
                        fontSize = (fontSize + 4f).sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = ((fontSize + 4f) * 1.35f).sp,
                    )
                    Spacer(Modifier.height(18.dp))
                    if (c.images.isNotEmpty()) {
                        c.images.forEach { imgUrl ->
                            AsyncImage(
                                model = imgUrl,
                                contentDescription = null,
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        }
                    }
                    c.paragraphs.forEach { p ->
                        Text(
                            text = p,
                            color = theme.text,
                            fontFamily = fontChoice.family,
                            fontSize = fontSize.sp,
                            lineHeight = (fontSize * lineHeightMult).sp,
                            textAlign = if (justified) TextAlign.Justify else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth().padding(bottom = paragraphSpace.dp),
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { prevChapter?.let { onNavigate(it.number, it.id) } },
                            enabled = prevChapter != null,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("← Sebelumnya", color = if (prevChapter != null) theme.accent else theme.text.copy(alpha = 0.35f))
                        }
                        Button(
                            onClick = { nextChapter?.let { onNavigate(it.number, it.id) } },
                            enabled = nextChapter != null,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = Color(0xFF061523)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Selanjutnya →", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Top reader bar
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Surface(color = theme.surface.copy(alpha = 0.94f), shadowElevation = 4.dp) {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = theme.text)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(novelTitle, color = theme.text, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            activeChapter?.title?.ifBlank { "Bab $number" } ?: "Bab $number",
                            color = theme.text.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { showToc = true }) {
                        Icon(Icons.AutoMirrored.Rounded.List, "Daftar Isi", tint = theme.text)
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Rounded.Tune, "Pengaturan Baca", tint = theme.accent)
                    }
                }
            }
        }

        // Bottom quick chapter bar
        AnimatedVisibility(
            visible = controlsVisible && chapters.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Surface(color = theme.surface.copy(alpha = 0.94f), shadowElevation = 4.dp) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(
                        onClick = { prevChapter?.let { onNavigate(it.number, it.id) } },
                        enabled = prevChapter != null,
                    ) {
                        Text("← Prev", color = if (prevChapter != null) theme.accent else theme.text.copy(alpha = 0.35f))
                    }
                    Text(
                        "${(currentIndex + 1).coerceAtLeast(1)} / ${chapters.size}",
                        color = theme.text.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    TextButton(
                        onClick = { nextChapter?.let { onNavigate(it.number, it.id) } },
                        enabled = nextChapter != null,
                    ) {
                        Text("Next →", color = if (nextChapter != null) theme.accent else theme.text.copy(alpha = 0.35f))
                    }
                }
            }
        }
    }

    if (showSettings) {
        ModalBottomSheet(onDismissRequest = { showSettings = false }) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Pengaturan Pembaca Novel", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                Text("Tema", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NovelReaderTheme.entries.forEach { t ->
                        FilterChip(
                            selected = t == theme,
                            onClick = { theme = t },
                            label = { Text(t.label, maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Text("Font", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NovelFontChoice.entries.forEach { f ->
                        FilterChip(
                            selected = f == fontChoice,
                            onClick = { fontChoice = f },
                            label = { Text(f.label) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                SliderRow("Ukuran Huruf (${fontSize.roundToInt()}sp)", fontSize, 13f..28f) { fontSize = it }
                SliderRow("Spasi Baris (${"%.1f".format(lineHeightMult)}×)", lineHeightMult, 1.3f..2.0f) { lineHeightMult = it }
                SliderRow("Jarak Paragraf (${paragraphSpace.roundToInt()}dp)", paragraphSpace, 8f..24f) { paragraphSpace = it }
                SliderRow("Margin Tepi (${marginDp.roundToInt()}dp)", marginDp, 12f..36f) { marginDp = it }

                Row(
                    Modifier.fillMaxWidth().clickable { justified = !justified }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Rata Kiri-Kanan (Justify)", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = justified, onCheckedChange = { justified = it })
                }
            }
        }
    }

    if (showToc) {
        ModalBottomSheet(onDismissRequest = { showToc = false }) {
            Column(Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
                Text(
                    "Daftar Isi (${chapters.size} bab)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(chapters, key = { it.id.ifBlank { "toc-${it.number}" } }) { ch ->
                        val isCurrent = activeChapter?.let { it.id == ch.id || it.number == ch.number } == true
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showToc = false
                                    onNavigate(ch.number, ch.id)
                                }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                ch.title.ifBlank { "Bab ${ch.number}" },
                                modifier = Modifier.weight(1f),
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isCurrent) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}
