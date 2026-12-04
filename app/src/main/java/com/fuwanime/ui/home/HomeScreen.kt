package com.fuwanime.ui.home

import com.fuwanime.R
import com.fuwanime.util.typeLabel
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.res.painterResource
import com.fuwanime.data.local.NovelProgressEntity
import com.fuwanime.data.novel.Novel
import com.fuwanime.ui.manga.toPoster
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.ui.res.stringResource
import com.fuwanime.ui.settings.rememberRestoreFlow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material.icons.rounded.Restore
import com.fuwanime.ui.components.FuwaSnackbarHost
import com.fuwanime.ui.components.IconWithTooltip
import androidx.compose.foundation.layout.heightIn
import com.fuwanime.ui.components.LocalNavBarPadding
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.fuwanime.ui.theme.PlusJakarta
import com.fuwanime.ui.components.ImageScrim
import com.fuwanime.ui.components.Pill
import com.fuwanime.ui.components.TagChip
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import com.fuwanime.ui.motion.Motion
import com.fuwanime.ui.motion.sharedPosterKey
import com.fuwanime.ui.motion.sharedKey
import com.fuwanime.ui.motion.pressScale
import com.fuwanime.ui.motion.OpenAnime
import com.fuwanime.data.Anime
import com.fuwanime.data.UpdateRepository
import com.fuwanime.data.local.MangaHistoryEntity
import com.fuwanime.data.local.WatchHistoryEntity
import com.fuwanime.ui.components.ContinueWatchingCard
import com.fuwanime.ui.components.ErrorState
import com.fuwanime.ui.components.NetImage
import com.fuwanime.ui.components.RefreshHairline
import com.fuwanime.ui.components.PosterRow
import com.fuwanime.ui.components.SectionHeader
import com.fuwanime.ui.components.SkeletonBox
import com.fuwanime.util.airTime
import com.fuwanime.util.compactNumber
import com.fuwanime.util.relativeTime
import com.fuwanime.util.fuwaViewModel
import kotlinx.coroutines.delay

val QuickGenres = listOf(
    "Action", "Fantasy", "Romance", "Comedy", "Isekai", "Slice of Life",
    "School", "Drama", "Supernatural", "Sci-Fi", "Mystery", "Sports",
)

@Composable
fun HomeRoute(
    onAnimeClick: OpenAnime,
    onContinue: (WatchHistoryEntity) -> Unit,
    onMangaContinue: (MangaHistoryEntity) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onSchedule: () -> Unit,
    onExplore: (genre: String?) -> Unit,
    onMangaClick: (String) -> Unit = {},
    onNovelClick: (String) -> Unit = {},
    onNovelContinue: (NovelProgressEntity) -> Unit = {},
    onExploreManga: () -> Unit = {},
    onExploreNovel: () -> Unit = {},
) {
    val vm: HomeViewModel = fuwaViewModel { c, _ ->
        HomeViewModel(
            c.animeRepository, c.libraryRepository, c.updateRepository, c.settingsStore,
            c.networkStatus, c.backupRepository, c.mangaLibrary, c.mangaRepository, c.appInstaller, c.novelRepository,
        )
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val update by vm.update.collectAsStateWithLifecycle()
    val install by vm.install.collectAsStateWithLifecycle()
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.onPermissionResult() }
    LaunchedEffect(install) {
        if (install is HomeViewModel.Install.NeedsPermission) vm.permissionIntent()?.let { permissionLauncher.launch(it) }
    }
    val favoriteIds by vm.favoriteIds.collectAsStateWithLifecycle()
    val showRestore by vm.showRestorePrompt.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.onOpened() }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val restore = rememberRestoreFlow(
        vm.backup,
        onRestored = { vm.dismissRestorePrompt() },
        onMessage = { message -> scope.launch { snackbar.showSnackbar(message) } },
    )
    Box(Modifier.fillMaxSize()) {
        HomeScreen(
            state = state,
            favoriteIds = favoriteIds,
            onToggleFavorite = vm::toggleFavorite,
            todayLabel = stringResource(vm.today.full),
            onRefresh = vm::refresh,
            update = update,
            install = install,
            onInstallUpdate = vm::installUpdate,
            onDismissUpdate = vm::dismissUpdate,
            showRestore = showRestore,
            onRestore = restore,
            onDismissRestore = { vm.dismissRestorePrompt() },
            onAnimeClick = onAnimeClick,
            onContinue = onContinue,
            onMangaContinue = onMangaContinue,
            onHideContinue = vm::hideFromContinue,
            onSearch = onSearch,
            onSettings = onSettings,
            onSchedule = onSchedule,
            onExplore = onExplore,
            onMangaClick = onMangaClick,
            onNovelClick = onNovelClick,
            onNovelContinue = onNovelContinue,
            onExploreManga = onExploreManga,
            onExploreNovel = onExploreNovel,
        )
        FuwaSnackbarHost(
            snackbar,
            Modifier.align(Alignment.BottomCenter).padding(bottom = LocalNavBarPadding.current),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun HomeScreen(
    state: HomeUiState,
    favoriteIds: Set<String>,
    onToggleFavorite: (Anime) -> Unit,
    todayLabel: String,
    onRefresh: () -> Unit,
    update: UpdateRepository.UpdateInfo?,
    install: HomeViewModel.Install,
    onInstallUpdate: () -> Unit,
    onDismissUpdate: () -> Unit,
    showRestore: Boolean,
    onRestore: () -> Unit,
    onDismissRestore: () -> Unit,
    onAnimeClick: OpenAnime,
    onContinue: (WatchHistoryEntity) -> Unit,
    onMangaContinue: (MangaHistoryEntity) -> Unit,
    onHideContinue: (HomeContinue) -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onSchedule: () -> Unit,
    onExplore: (String?) -> Unit,
    onMangaClick: (String) -> Unit,
    onNovelClick: (String) -> Unit,
    onNovelContinue: (NovelProgressEntity) -> Unit,
    onExploreManga: () -> Unit,
    onExploreNovel: () -> Unit,
) {
    val listState = rememberLazyListState()
    val feed = state.feed
    var showUpdateSheet by remember { mutableStateOf(false) }

    // The bar turns tonal once the hero card has mostly slid underneath it.
    val density = LocalDensity.current
    val solidThresholdPx = with(density) { (heroCardHeightDp(density.fontScale) * 0.6f).dp.toPx() }
    val solid by remember(solidThresholdPx) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > solidThresholdPx }
    }

    PullToRefreshBox(isRefreshing = feed.refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 24.dp + LocalNavBarPadding.current), modifier = Modifier.fillMaxSize()) {
            item(key = "hero") {
                val heroLoading = feed.loading && state.hero.isEmpty()
                Crossfade(heroLoading, animationSpec = tween(Motion.Medium), label = "hero") { loading ->
                    if (loading) {
                        SkeletonBox(
                            Modifier.padding(top = heroClearance()).padding(horizontal = 20.dp)
                                .fillMaxWidth().height(heroCardHeightDp(LocalDensity.current.fontScale).dp),
                            shape = RoundedCornerShape(22.dp),
                        )
                    } else if (state.hero.isNotEmpty()) {
                        HeroPager(state.hero, favoriteIds, onToggleFavorite) { onAnimeClick(it, "home-hero") }
                    } else {
                        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars).height(72.dp))
                    }
                }
            }

            item(key = "bentoHub") {
                BentoMediaHub(
                    onAnime = { onExplore(null) },
                    onManga = onExploreManga,
                    onNovel = onExploreNovel,
                )
            }

            // Below the hero, not under the status bar where the edge-to-edge hero starts.
            if (update != null) {
                item(key = "updateBanner") {
                    UpdateBanner(update, onClick = { showUpdateSheet = true }, onDismiss = onDismissUpdate)
                }
            }

            if (showRestore) {
                item(key = "restoreBanner") { RestoreBanner(onRestore, onDismissRestore) }
            }

            if (state.updates.total > 0) {
                item(key = "updatesSummary") { UpdatesSummary(state.updates) }
            }

            if (feed.error != null && feed.popular.isEmpty()) {
                item { ErrorState(feed.error, onRefresh) }
            }

            if (state.continueItems.isNotEmpty()) {
                item(key = "cw") {
                    Section(stringResource(R.string.browse_home_continue)) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                state.continueItems,
                                key = {
                                    when (it) {
                                        is HomeContinue.Anime -> "a-" + it.entry.episodeId
                                        is HomeContinue.Manga -> "m-" + it.entry.chapterId
                                        is HomeContinue.Novel -> "n-" + it.entry.slug
                                    }
                                },
                            ) { item ->
                                when (item) {
                                    is HomeContinue.Anime -> ContinueWatchingCard(
                                        item.entry,
                                        onClick = { onContinue(item.entry) },
                                        sharedOrigin = "home-cw",
                                        onHide = { onHideContinue(item) },
                                    )
                                    is HomeContinue.Manga -> MangaContinueCard(
                                        item.entry,
                                        onClick = { onMangaContinue(item.entry) },
                                        onHide = { onHideContinue(item) },
                                    )
                                    is HomeContinue.Novel -> NovelContinueCard(
                                        item.entry,
                                        onClick = { onNovelContinue(item.entry) },
                                        onHide = { onHideContinue(item) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.collectionLatest.isNotEmpty()) {
                item(key = "collectionLatest") {
                    Section(stringResource(R.string.ux_collection_updates)) {
                        PosterRow(
                            state.collectionLatest.map { it.anime },
                            loading = false,
                            onClick = { onAnimeClick(it, "home-collection") },
                            origin = "home-collection",
                            caption = { a -> state.collectionLatest.firstOrNull { it.anime.id == a.id }?.episodeLabel },
                        )
                    }
                }
            }

            if (feed.loading || feed.latest.isNotEmpty()) {
                item(key = "latest") {
                    Section(stringResource(R.string.browse_home_latest)) {
                        val releases = remember(feed.latest) { feed.latest.associateBy { it.anime.id } }
                        val res = LocalContext.current.resources
                        PosterRow(feed.latest.map { it.anime }, feed.loading, { onAnimeClick(it, "home-latest") }, origin = "home-latest", isNew = { true }, caption = { a ->
                            releases[a.id]?.let { r ->
                                listOf(r.episodeLabel.trim(), relativeTime(res, r.updatedAt))
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ")
                                    .ifBlank { null }
                            }
                        })
                    }
                }
            }

            if (feed.loading || feed.today.isNotEmpty()) {
                item(key = "today") {
                    Section(stringResource(R.string.browse_home_today), subtitle = todayLabel, onSeeAll = onSchedule) {
                        val releaseFmt = stringResource(R.string.browse_release_at, "%1\$s")
                        PosterRow(feed.today, feed.loading, { onAnimeClick(it, "home-today") }, origin = "home-today", caption = { a ->
                            a.nextAirTime.takeIf { it.isNotBlank() }?.let { releaseFmt.format(airTime(it)) }
                        })
                    }
                }
            }

            if (feed.loading || feed.thisSeason.isNotEmpty()) {
                item(key = "season") {
                    Section(stringResource(R.string.browse_home_airing), subtitle = stringResource(R.string.browse_home_airing_subtitle)) {
                        val seasonRes = LocalContext.current.resources
                        val viewsFmt = stringResource(R.string.browse_views, "%1\$s")
                        PosterRow(
                            feed.thisSeason, feed.loading, { onAnimeClick(it, "home-season") },
                            origin = "home-season", caption = { viewsFmt.format(compactNumber(seasonRes, it.views)) },
                        )
                    }
                }
            }

            item(key = "popular") {
                Section(stringResource(R.string.common_sort_popular), subtitle = stringResource(R.string.browse_home_popular_subtitle), onSeeAll = { onExplore(null) }) {
                    val top = feed.popular.take(10)
                    if (top.isEmpty()) {
                        PosterRow(top, feed.loading, { onAnimeClick(it, "home-popular") })
                    } else {
                        RankedRow(top, { onAnimeClick(it, "home-popular") }, origin = "home-popular")
                    }
                }
            }

            if (state.mangaLoading || state.popularManga.isNotEmpty()) {
                item(key = "popularManga") {
                    val mangaPosters = remember(state.popularManga) { state.popularManga.map { it.toPoster() } }
                    Section("Manga Populer", subtitle = "Shinigami · Kiryuu · Komiku", onSeeAll = onExploreManga) {
                        PosterRow(
                            mangaPosters,
                            loading = state.mangaLoading && mangaPosters.isEmpty(),
                            onClick = { onMangaClick(it.id) },
                            origin = "home-manga",
                        )
                    }
                }
            }

            if (state.novelLoading || state.latestNovels.isNotEmpty()) {
                item(key = "latestNovels") {
                    Section("Light Novel Terbaru", subtitle = "RanahNovel · Kaori Translation", onSeeAll = onExploreNovel) {
                        if (state.novelLoading && state.latestNovels.isEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                userScrollEnabled = false,
                            ) {
                                items(4) { SkeletonBox(Modifier.size(268.dp, 122.dp), RoundedCornerShape(18.dp)) }
                            }
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(state.latestNovels, key = { it.id }) { novel ->
                                    NovelBookCard(novel = novel, onClick = { onNovelClick(novel.id) })
                                }
                            }
                        }
                    }
                }
            }

            item(key = "genres") {
                Section(stringResource(R.string.browse_home_genres)) {
                    FlowRow(
                        Modifier.padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickGenres.forEach { g -> TagChip(g, onClick = { onExplore(g) }) }
                    }
                }
            }
        }

        HomeTopBar(
            solid = solid,
            syncing = feed.syncing,
            onSearch = onSearch,
            onSchedule = onSchedule,
            onSettings = onSettings,
        )
    }

    if (showUpdateSheet && update != null) {
        UpdateSheet(update, install, onInstall = onInstallUpdate, onDismiss = { showUpdateSheet = false })
    }
}

/** Status bar + the floating top bar (56dp) + 8dp of breathing room above the hero card. */
@Composable
private fun heroClearance(): Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp

/** Tonal update banner: a primaryContainer card, whole card taps through to the release notes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpdateBanner(info: UpdateRepository.UpdateInfo, onClick: () -> Unit, onDismiss: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.padding(horizontal = 20.dp).padding(top = 12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.SystemUpdateAlt, null, modifier = Modifier.size(24.dp))
            Text(
                stringResource(R.string.browse_update_banner, info.tag.removePrefix("v")),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, stringResource(R.string.browse_update_dismiss_cd), modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Tonal "since last visit" summary card in the secondary container role. */
@Composable
private fun UpdatesSummary(updates: HomeUpdates) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.padding(horizontal = 20.dp).padding(top = 12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Notifications, null, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(stringResource(R.string.ux_since_last), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.ux_updates_summary, updates.total), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Manga half of the Lanjutkan shelf: a tonal surfaceContainer card mirroring ContinueWatchingCard. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MangaContinueCard(entry: MangaHistoryEntity, onClick: () -> Unit, onHide: () -> Unit) {
    val progress = if (entry.pageCount > 0) ((entry.page + 1f) / entry.pageCount).coerceIn(0f, 1f) else 0f
    val press = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        modifier = Modifier.width(240.dp).pressScale(press),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        interactionSource = press,
    ) {
        Column(Modifier.padding(8.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(MaterialTheme.shapes.small)) {
                NetImage(
                    entry.coverUrl.orEmpty(),
                    Modifier.fillMaxSize(),
                    "${entry.mangaTitle} — ${entry.chapterLabel}",
                    contentScale = ContentScale.Crop,
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to ImageScrim.copy(alpha = 0.75f))))
                Text(
                    entry.chapterLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 10.dp),
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                )
                IconButton(
                    onClick = onHide,
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
                        .background(ImageScrim.copy(alpha = 0.55f), CircleShape)
                        .size(28.dp),
                ) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.ux_hide_continue), tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                entry.mangaTitle,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp),
            )
            Text(
                stringResource(R.string.manga_library_progress, entry.chapterLabel, entry.page + 1, entry.pageCount),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 4.dp),
            )
        }
    }
}

private fun Novel.toNovelPoster() = Anime(
    id = id,
    title = title,
    poster = cover,
    cover = cover,
    type = "LIGHT_NOVEL",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NovelContinueCard(entry: NovelProgressEntity, onClick: () -> Unit, onHide: () -> Unit) {
    val press = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        modifier = Modifier.width(240.dp).pressScale(press),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        interactionSource = press,
    ) {
        Column(Modifier.padding(8.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(MaterialTheme.shapes.small)) {
                NetImage(
                    entry.cover,
                    Modifier.fillMaxSize(),
                    entry.title,
                    contentScale = ContentScale.Crop,
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to ImageScrim.copy(alpha = 0.75f))))
                Text(
                    "Bab ${entry.chapterNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 10.dp),
                )
                IconButton(
                    onClick = onHide,
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
                        .background(ImageScrim.copy(alpha = 0.55f), CircleShape)
                        .size(28.dp),
                ) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.ux_hide_continue), tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                entry.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp, end = 4.dp),
            )
            Text(
                entry.chapterTitle.ifBlank { "Light Novel · Bab ${entry.chapterNumber}" },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 4.dp),
            )
        }
    }
}

/** Tonal restore banner: tertiaryContainer card with a fully rounded filled-tonal action. */
@Composable
private fun RestoreBanner(onRestore: () -> Unit, onDismiss: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.padding(horizontal = 20.dp).padding(top = 12.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(24.dp))
                Text(
                    stringResource(R.string.browse_restore_prompt),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.browse_restore_dismiss_cd), modifier = Modifier.size(18.dp))
                }
                FilledTonalButton(onClick = onRestore, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(stringResource(R.string.browse_restore), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UpdateSheet(info: UpdateRepository.UpdateInfo, install: HomeViewModel.Install, onInstall: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SystemUpdateAlt, null, tint = MaterialTheme.colorScheme.primary)
                Text(info.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 10.dp))
            }
            Text(info.tag.removePrefix("v"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(
                if (info.notes.isBlank()) AnnotatedString(stringResource(R.string.browse_update_no_notes)) else releaseNotesText(info.notes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
            )
            when (install) {
                is HomeViewModel.Install.Downloading -> {
                    Text(stringResource(R.string.browse_update_downloading), style = MaterialTheme.typography.labelLarge)
                    if (install.progress >= 0f) LinearProgressIndicator(progress = { install.progress }, modifier = Modifier.fillMaxWidth())
                    else LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                else -> {
                    if (install == HomeViewModel.Install.Failed) {
                        Text(stringResource(R.string.browse_update_failed), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Button(
                        onClick = onInstall,
                        enabled = info.apkUrl != null,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 12.dp),
                    ) {
                        Icon(Icons.Rounded.SystemUpdateAlt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.browse_update_install))
                    }
                    Text(
                        stringResource(R.string.browse_update_install_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** One feed section: emphasized shared header, 24dp rhythm between sections, 12dp down to the row. */
@Composable
private fun Section(
    title: String,
    subtitle: String? = null,
    onSeeAll: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(Modifier.padding(top = 24.dp)) {
        SectionHeader(title, subtitle = subtitle, onSeeAll = onSeeAll)
        Spacer(Modifier.height(12.dp))
        content()
    }
}

/** Personalized Schale top bar: translucent at rest, deep navy surface when scrolled. */
@Composable
private fun HomeTopBar(solid: Boolean, syncing: Boolean, onSearch: () -> Unit, onSchedule: () -> Unit, onSettings: () -> Unit) {
    val bg by animateColorAsState(
        if (solid) Color(0xEB10182A) else Color(0x660B1020),
        tween(Motion.Medium, easing = Motion.Emphasized),
        label = "topbarBg",
    )
    Column(Modifier.background(bg)) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.brand_mascot),
                contentDescription = "Shiroka",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, Color(0xFF55C8FF), CircleShape)
                    .clickable(onClick = onSettings),
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "SHIROKA MEDIA HUB",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        letterSpacing = 0.12.em,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color(0xFF55C8FF),
                )
                Wordmark()
            }
            Surface(
                onClick = onSearch,
                color = Color(0xFF151F35),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color(0xFF24334F)),
                modifier = Modifier.heightIn(min = 42.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.Search, null, tint = Color(0xFF55C8FF), modifier = Modifier.size(18.dp))
                    Text("Cari...", style = MaterialTheme.typography.labelMedium, color = Color(0xFF94A9C7))
                }
            }
            Spacer(Modifier.width(6.dp))
            IconWithTooltip("Jadwal", Icons.Rounded.CalendarMonth, onSchedule, tint = MaterialTheme.colorScheme.onSurface)
            IconWithTooltip(stringResource(R.string.browse_settings), Icons.Rounded.Settings, onSettings, tint = MaterialTheme.colorScheme.onSurface)
        }
        RefreshHairline(syncing)
    }
}

@Composable
private fun BentoMediaHub(
    onAnime: () -> Unit,
    onManga: () -> Unit,
    onNovel: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BentoHubTile(
            title = "Anime",
            subtitle = "Streaming HD",
            icon = Icons.Rounded.PlayArrow,
            accent = Color(0xFF55C8FF),
            onClick = onAnime,
            modifier = Modifier.weight(1f),
        )
        BentoHubTile(
            title = "Manga",
            subtitle = "Komik ID/EN",
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            accent = Color(0xFF80E5FF),
            onClick = onManga,
            modifier = Modifier.weight(1f),
        )
        BentoHubTile(
            title = "Novel",
            subtitle = "Light Novel",
            icon = Icons.Rounded.AutoStories,
            accent = Color(0xFF63DDAA),
            onClick = onNovel,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BentoHubTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val press = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = press,
        color = Color(0xFF151F35),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier.pressScale(press),
    ) {
        Column(
            Modifier
                .background(Brush.verticalGradient(listOf(Color(0xFF151F35), Color(0xFF1B2942))))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFFF2F7FF), maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A9C7), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun NovelBookCard(novel: Novel, onClick: () -> Unit) {
    val press = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = press,
        color = Color(0xFF151F35),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color(0xFF24334F)),
        modifier = Modifier.size(width = 272.dp, height = 124.dp).pressScale(press),
    ) {
        Row(
            Modifier.fillMaxSize().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NetImage(
                url = novel.cover,
                contentDescription = novel.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(72.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(
                Modifier.weight(1f).fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (novel.sourceName.isNotBlank()) {
                        Text(
                            novel.sourceName.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = Color(0xFF63DDAA),
                            maxLines = 1,
                        )
                    }
                    Text(
                        novel.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF2F7FF),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    "Baca Light Novel ›",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF55C8FF),
                )
            }
        }
    }
}

@Composable
fun Wordmark(onDark: Boolean = false) {
    val style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, letterSpacing = (-0.03).em)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("shiro", style = style, color = MaterialTheme.colorScheme.primary)
        Text("ka", style = style, color = if (onDark) Color.White else MaterialTheme.colorScheme.onSurface)
    }
}


/** The API's images are small: decode one tiny and blur it, so the stretched backdrop never shows its pixels. */
@Composable
private fun AmbientBackdrop(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    AsyncImage(
        // Own cache key, so this tiny bitmap never stands in for the sharp poster. Below Android 12 blur is a no-op; the upscale still softens it.
        model = remember(url) { ImageRequest.Builder(context).data(url).size(64).memoryCacheKey("$url#ambient").crossfade(250).build() },
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh).blur(36.dp, BlurredEdgeTreatment.Rectangle),
    )
}

/** Featured carousel: large rounded tonal cards that peek past the edges, auto-advancing every 6s. */
@Composable
private fun HeroPager(items: List<Anime>, favoriteIds: Set<String>, onToggleFavorite: (Anime) -> Unit, onOpen: (Anime) -> Unit) {
    val pager = rememberPagerState { items.size }
    LaunchedEffect(pager, items.size) {
        while (items.size > 1) {
            delay(6_000)
            if (!pager.isScrollInProgress) pager.animateScrollToPage((pager.currentPage + 1) % items.size)
        }
    }
    Column(Modifier.padding(top = heroClearance())) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth().height(heroCardHeightDp(LocalDensity.current.fontScale).dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
            pageSpacing = 12.dp,
            beyondViewportPageCount = 1,
        ) { page ->
            HeroCard(items[page], page, favoriteIds, onToggleFavorite, onOpen)
        }
        Row(
            Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(items.size) { i ->
                val selected = pager.currentPage == i
                val w by animateDpAsState(
                    if (selected) 20.dp else 6.dp,
                    spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
                    label = "dot",
                )
                Box(
                    Modifier
                        .height(6.dp)
                        .width(w)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                        ),
                )
            }
        }
    }
}

/** Cinematic widescreen showcase hero card with full-bleed cover, synopsis preview, and glowing CTA. */
@Composable
private fun HeroCard(
    anime: Anime,
    page: Int,
    favoriteIds: Set<String>,
    onToggleFavorite: (Anime) -> Unit,
    onOpen: (Anime) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    val favorite = anime.id in favoriteIds
    Surface(
        color = Color(0xFF10182A),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color(0xFF55C8FF).copy(alpha = 0.24f)),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(Modifier.fillMaxSize()) {
            NetImage(
                url = anime.cover.ifBlank { anime.poster },
                modifier = Modifier.fillMaxSize(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color(0x4D0B1020),
                        0.45f to Color(0xB80B1020),
                        0.78f to Color(0xEB0B1020),
                        1f to Color(0xFA0B1020),
                    ),
                ),
            )
            Row(
                Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Pill(
                        "FEATURED #${page + 1}",
                        container = Color(0xFF55C8FF),
                        content = Color(0xFF062033),
                    )
                    val kind = listOf(
                        anime.type.takeIf { it.isNotBlank() }?.let { typeLabel(LocalContext.current.resources, it) }.orEmpty(),
                        anime.displayYear,
                    ).filter { it.isNotBlank() }.joinToString(" · ")
                    if (kind.isNotBlank()) {
                        Pill(
                            kind,
                            container = Color(0xCC10182A),
                            content = Color(0xFFF2F7FF),
                        )
                    }
                }
                IconButton(
                    onClick = { onToggleFavorite(anime) },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (favorite) Color(0xFF55C8FF).copy(alpha = 0.24f) else Color(0xB310182A))
                        .border(
                            1.dp,
                            if (favorite) Color(0xFF55C8FF) else Color.White.copy(alpha = 0.16f),
                            CircleShape,
                        ),
                ) {
                    Icon(
                        if (favorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        if (favorite) stringResource(R.string.browse_remove_from_library) else stringResource(R.string.browse_add_to_library),
                        tint = if (favorite) Color(0xFF55C8FF) else Color(0xFFF2F7FF),
                    )
                }
            }

            Row(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                NetImage(
                    anime.poster,
                    Modifier
                        .width(86.dp)
                        .aspectRatio(2f / 3f)
                        .pressScale(press)
                        .sharedKey(sharedPosterKey(anime.id, "home-hero"))
                        .shadow(14.dp, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                        .clickable(interactionSource = press, indication = null) { onOpen(anime) },
                    anime.title,
                )
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(
                        anime.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFF2F7FF),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        listOf(stringResource(R.string.browse_views, compactNumber(LocalContext.current.resources, anime.views)))
                            .plus(anime.genres.take(3))
                            .joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF80E5FF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (anime.synopsis.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            anime.synopsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A9C7),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onOpen(anime) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF55C8FF),
                            contentColor = Color(0xFF062033),
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.browse_watch), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

/** Top-10 row: frameless portrait posters with glowing corner rank badges. */
@Composable
private fun RankedRow(items: List<Anime>, onClick: (Anime) -> Unit, origin: String) {
    val res = LocalContext.current.resources
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(items, key = { _, a -> a.id }) { index, anime ->
            val press = remember { MutableInteractionSource() }
            val topThree = index < 3
            Column(
                Modifier
                    .width(132.dp)
                    .pressScale(press)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(interactionSource = press, indication = LocalIndication.current) { onClick(anime) },
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            1.dp,
                            if (topThree) Color(0xFF55C8FF).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
                            RoundedCornerShape(16.dp),
                        ),
                ) {
                    NetImage(
                        anime.poster,
                        Modifier
                            .fillMaxSize()
                            .sharedKey(sharedPosterKey(anime.id, origin))
                            .clip(RoundedCornerShape(16.dp)),
                        anime.title,
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color(0xCC080D1A))),
                    )
                    Box(
                        Modifier
                            .align(Alignment.TopStart)
                            .clip(RoundedCornerShape(topStart = 16.dp, bottomEnd = 14.dp))
                            .background(if (topThree) Color(0xFF55C8FF) else Color(0xE61B2942))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            "#${(index + 1).toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (topThree) Color(0xFF062033) else Color(0xFFF2F7FF),
                        )
                    }
                    if (anime.views > 0) {
                        Text(
                            stringResource(R.string.browse_views, compactNumber(res, anime.views)),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFF2F7FF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                        )
                    }
                }
                Text(
                    anime.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 7.dp, start = 2.dp, end = 2.dp),
                )
            }
        }
    }
}
