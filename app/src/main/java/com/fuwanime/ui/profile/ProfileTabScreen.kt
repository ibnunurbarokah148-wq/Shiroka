package com.fuwanime.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fuwanime.FuwaApp
import com.fuwanime.R
import com.fuwanime.data.local.AppSettings
import com.fuwanime.ui.components.LocalNavBarPadding
import kotlinx.coroutines.launch

private data class SourceDescriptor(
    val category: String,
    val name: String,
    val domain: String,
    val note: String,
)

private val SHIROKA_SOURCES = listOf(
    SourceDescriptor("Anime", "Server Utama", "OtakuDesu / Samehadaku API", "Katalog utama, jadwal & streaming"),
    SourceDescriptor("Anime", "Kuramanime", "v20.kuramanime.ing", "Scraper anime Indonesia cadangan"),
    SourceDescriptor("Anime", "Animekompi", "v11.animekompi.sbs", "API JSON & resolver video cepat"),
    SourceDescriptor("Anime", "Raja Donghua", "rajadonghua.com", "Donghua & animasi Tiongkok"),
    SourceDescriptor("Manga", "Shinigami", "api.shngm.io", "Manhwa & manga sub Indo"),
    SourceDescriptor("Manga", "Kiryuu", "v7.kiryuu.to", "Katalog manga/manhwa dari KonMik"),
    SourceDescriptor("Manga", "Komiku", "komiku.org", "Arsip manga klasik & populer ID"),
    SourceDescriptor("Manga", "LINE Webtoon", "webtoons.com", "Originals & Canvas Indonesia/EN"),
    SourceDescriptor("Manga", "MangaPark", "mangapark.net", "Sumber manga bahasa Inggris"),
    SourceDescriptor("Manga", "MangaKakalot", "kakamanga", "Sumber manga bahasa Inggris"),
    SourceDescriptor("Manga", "Rawkuma", "rawkuma.net", "Manga raw Jepang"),
    SourceDescriptor("Light Novel", "RanahNovel", "ranahnovel.com", "Light novel terjemahan Indonesia"),
    SourceDescriptor("Light Novel", "Kaori Translation", "kaoritranslation.blogspot.com", "340+ judul LN + ilustrasi"),
)

/**
 * Profile & Settings hub (DESIGN.md Section 12):
 * Features Shiroka mascot identity, stats & schedule shortcuts, source manager sheet,
 * and quick toggles + full settings link.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileTabRoute(
    onOpenProfileDetail: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenLegal: (String) -> Unit,
) {
    val context = LocalContext.current
    val container = (context.applicationContext as FuwaApp).container
    val scope = rememberCoroutineScope()

    val settings by container.settingsStore.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val profile by container.profileRepository.observe().collectAsStateWithLifecycle(initialValue = null)
    var showSourcesSheet by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp + LocalNavBarPadding.current),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Column {
                Text(
                    "KARTU ANGGOTA SCHALE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.12.em,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color(0xFF55C8FF),
                )
                Text("Profil & Pengaturan", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            }
        }

        item(key = "heroCard") {
            val xpProgress = profile?.let { p ->
                val next = p.nextLevelXp ?: return@let 1f
                val span = (next - p.levelStartXp).coerceAtLeast(1L)
                ((p.xp - p.levelStartXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
            } ?: 0f
            Surface(
                color = Color(0xFF151F35),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, Color(0xFF55C8FF).copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable(onClick = onOpenProfileDetail),
            ) {
                Row(
                    Modifier
                        .background(Brush.linearGradient(listOf(Color(0xFF10182A), Color(0xFF1B2942))))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(R.drawable.brand_mascot),
                        contentDescription = "Shiroka",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .border(2.dp, Color(0xFF55C8FF), CircleShape),
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(color = Color(0xFF55C8FF).copy(alpha = 0.18f), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    "SENSEI ID",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                                    color = Color(0xFF55C8FF),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            if (profile != null) {
                                Text(
                                    "LV. ${profile!!.level}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF63DDAA),
                                )
                            }
                        }
                        Text(
                            profile?.name?.ifBlank { "Sensei" } ?: "Sensei",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFF2F7FF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        LinearProgressIndicator(
                            progress = { xpProgress },
                            color = Color(0xFF55C8FF),
                            trackColor = Color(0xFF0B1020),
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                            drawStopIndicator = {},
                            gapSize = 0.dp,
                        )
                        Text(
                            profile?.let { p ->
                                if (p.nextLevelXp == null) "${p.xp} XP · MAX" else "${p.xp} / ${p.nextLevelXp} XP"
                            } ?: "Anime · Manga · Light Novel",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF94A9C7),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFF55C8FF))
                }
            }
        }

        item(key = "quickRow") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionCard(
                    icon = Icons.Rounded.Insights,
                    title = "Statistik",
                    subtitle = "Aktivitas",
                    onClick = onOpenStats,
                    modifier = Modifier.weight(1f),
                )
                QuickActionCard(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Jadwal",
                    subtitle = "Rilis anime",
                    onClick = onOpenSchedule,
                    modifier = Modifier.weight(1f),
                )
                QuickActionCard(
                    icon = Icons.Rounded.CloudQueue,
                    title = "${SHIROKA_SOURCES.size} Sumber",
                    subtitle = "Multi-scraper",
                    onClick = { showSourcesSheet = true },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item(key = "secQuick") {
            Text(
                "Pengaturan Cepat",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        item(key = "quickToggles") {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(18.dp)) {
                Column {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.PlayCircleOutline, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Putar Episode Berikutnya Otomatis", style = MaterialTheme.typography.bodyLarge)
                            Text("Lanjut ke episode selanjutnya saat selesai", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.autoPlayNext,
                            onCheckedChange = { scope.launch { container.settingsStore.setAutoPlayNext(it) } },
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Sembunyikan Konten 18+", style = MaterialTheme.typography.bodyLarge)
                            Text("Filter judul dewasa dari katalog utama", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.hideMature,
                            onCheckedChange = { scope.launch { container.settingsStore.setHideMature(it) } },
                        )
                    }
                }
            }
        }

        item(key = "secMenu") {
            Text(
                "Lainnya",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        item(key = "menuCard") {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(18.dp)) {
                Column {
                    SettingsRow(
                        icon = Icons.Rounded.CloudQueue,
                        title = "Sumber Konten & Scraper",
                        subtitle = "${SHIROKA_SOURCES.size} penyedia aktif (Anime, Manga, Novel)",
                        onClick = { showSourcesSheet = true },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    SettingsRow(
                        icon = Icons.Rounded.Palette,
                        title = "Tampilan, Pemutar, Pembaca & Backup",
                        subtitle = "Buka semua pengaturan lengkap Shiroka",
                        onClick = onOpenSettings,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    SettingsRow(
                        icon = Icons.Rounded.Settings,
                        title = "Kebijakan Privasi & Lisensi",
                        subtitle = "Shiroka v1.0.0 · Dark Cyan Shiroko Edition",
                        onClick = { onOpenLegal("privacy") },
                    )
                }
            }
        }
    }

    if (showSourcesSheet) {
        ModalBottomSheet(onDismissRequest = { showSourcesSheet = false }) {
            Column(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                Text(
                    "Sumber Multi-Scraper Shiroka",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
                Text(
                    "Judul yang sama otomatis digabung agar tidak duplikat. Kamu tetap bisa memilih sumber spesifik di halaman detail.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp),
                )
                LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SHIROKA_SOURCES) { src ->
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(14.dp)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        src.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(src.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${src.domain} · ${src.note}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
