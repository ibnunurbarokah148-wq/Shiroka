package com.fuwanime.ui.explore

import com.fuwanime.ui.components.GenreSheet
import com.fuwanime.ui.components.GenreChip
import com.fuwanime.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fuwanime.data.Anime
import com.fuwanime.data.SortOrder
import com.fuwanime.data.MATURE_ANIME_GENRES
import com.fuwanime.data.novel.Novel
import com.fuwanime.ui.components.ErrorState
import com.fuwanime.ui.components.LocalNavBarPadding
import com.fuwanime.ui.components.MessageState
import com.fuwanime.ui.components.PosterCard
import com.fuwanime.ui.components.PosterSkeleton
import com.fuwanime.ui.components.TagChip
import com.fuwanime.data.manga.Manga
import com.fuwanime.ui.manga.mangaStatusLabel
import com.fuwanime.ui.manga.toPoster
import com.fuwanime.ui.motion.Motion
import com.fuwanime.ui.motion.OpenAnime
import com.fuwanime.ui.motion.rememberStaggerState
import com.fuwanime.ui.motion.staggerIn
import com.fuwanime.util.fuwaViewModel
import kotlin.math.roundToInt

private val GeneralAnimeGenres = listOf(
    "Action", "Adventure", "Comedy", "Drama", "Fantasy", "Isekai", "Romance", "School",
    "Slice of Life", "Supernatural", "Mystery", "Psychological", "Sci-Fi", "Mecha", "Sports",
    "Magic", "Super Power", "Martial Arts", "Historical", "Military", "Seinen", "Shounen",
    "Shoujo", "Harem", "Horror", "Thriller", "Game", "Parody", "Demons",
)

fun availableAnimeGenres(matureContent: Boolean): List<String> =
    if (matureContent) GeneralAnimeGenres + MATURE_ANIME_GENRES else GeneralAnimeGenres

@Composable
fun ExploreRoute(
    focusSearch: Boolean,
    onAnimeClick: OpenAnime,
    onMangaClick: (String) -> Unit,
    onNovelClick: () -> Unit,
    mangaMode: Boolean = false,
    initialKind: SearchKind? = null,
    onNovelDetail: (String) -> Unit = {},
) {
    val vm: ExploreViewModel = fuwaViewModel { c, h ->
        ExploreViewModel(c.animeRepository, c.libraryRepository, c.mangaRepository, c.settingsStore, h, c.novelRepository)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val recent by vm.recentSearches.collectAsStateWithLifecycle()
    val matureContent by vm.matureContent.collectAsStateWithLifecycle()
    LaunchedEffect(initialKind) {
        if (initialKind != null && state.filters.kind != initialKind) {
            vm.setType(TypeFilter.ALL)
            vm.setKind(initialKind)
        }
    }
    ExploreScreen(state, recent, matureContent, focusSearch, vm, onAnimeClick, onMangaClick, onNovelClick, onNovelDetail, mangaMode)
}

@Composable
private fun ExploreScreen(
    state: ExploreUiState,
    recent: List<String>,
    matureContent: Boolean,
    focusSearch: Boolean,
    vm: ExploreViewModel,
    onAnimeClick: OpenAnime,
    onMangaClick: (String) -> Unit,
    onNovelClick: () -> Unit,
    onNovelDetail: (String) -> Unit,
    mangaMode: Boolean,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var searchFocused by remember { mutableStateOf(false) }
    LaunchedEffect(focusSearch) { if (focusSearch) focusRequester.requestFocus() }

    val showRecent = searchFocused && state.filters.query.isBlank()
    // The header (title, search, filters) slides away with the grid and returns on the first scroll up, so at large
    // font sizes the grid isn't left with a thin strip.
    var headerPx by remember { mutableIntStateOf(0) }
    var headerOffset by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(state.filters, showRecent, searchFocused) { headerOffset = 0f }
    // Recent searches scroll below a header that must stay put: the search field is focused.
    val pinned by rememberUpdatedState(showRecent)
    val collapse = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!pinned) headerOffset = headerOffsetAfterScroll(headerOffset, consumed.y, headerPx.toFloat())
                return Offset.Zero
            }
        }
    }
    val headerDp = with(LocalDensity.current) { headerPx.toDp() }

    Box(Modifier.fillMaxSize().statusBarsPadding().clipToBounds().nestedScroll(collapse)) {
        if (showRecent) {
            RecentSearches(
                recent,
                selectedGenres = state.filters.genres,
                topPad = headerDp,
                onPickGenre = { genre ->
                    if (genre !in state.filters.genres) vm.toggleGenre(genre)
                    focusManager.clearFocus()
                },
                onPick = {
                    vm.submitSearch(it)
                    focusManager.clearFocus()
                },
                onRemove = { vm.removeRecent(it) },
                onClear = { vm.clearRecent() },
            )
        } else {
            ResultsGrid(state, vm, onAnimeClick, onMangaClick, topPad = headerDp, mangaMode = mangaMode, onNovelClick = onNovelClick, onNovelDetail = onNovelDetail)
        }
    Column(
        Modifier
            .offset { IntOffset(0, headerOffset.roundToInt()) }
            .background(MaterialTheme.colorScheme.background)
            .onSizeChanged { headerPx = it.height },
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 10.dp)) {
            Text(
                "EKSPLORASI MULTI-SUMBER",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.12.em,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color(0xFF55C8FF),
            )
            Text(
                stringResource(R.string.common_tab_explore),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        // Sleek Shiroka dark-cyan search bar.
        TextField(
            value = state.filters.query,
            onValueChange = vm::onQueryChange,
            placeholder = { Text(stringResource(if (mangaMode) R.string.browse_search_reading else if (state.filters.kind == SearchKind.MANGA) R.string.browse_search_manga else R.string.ux_search_all)) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = if (searchFocused) Color(0xFF55C8FF) else MaterialTheme.colorScheme.onSurfaceVariant) },
            trailingIcon = {
                if (state.filters.query.isNotEmpty()) {
                    IconButton(onClick = { vm.onQueryChange("") }) { Icon(Icons.Rounded.Close, stringResource(R.string.browse_clear)) }
                }
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge,
            shape = RoundedCornerShape(18.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF151F35),
                unfocusedContainerColor = Color(0xFF151F35),
                disabledContainerColor = Color(0xFF151F35),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = Color(0xFF55C8FF),
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                focusedLeadingIconColor = Color(0xFF55C8FF),
                unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                focusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                vm.submitSearch()
                focusManager.clearFocus()
            }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .border(
                    1.dp,
                    if (searchFocused) Color(0xFF55C8FF) else Color(0xFF24334F),
                    RoundedCornerShape(18.dp),
                )
                .focusRequester(focusRequester)
                .onFocusChanged { searchFocused = it.isFocused },
        )

        // Illuminated 4-segment media bar (Semua · Anime · Manga · Novel).
        Surface(
            color = Color(0xFF10182A),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFF22314C)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp),
        ) {
            Row(
                Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SearchKind.entries.forEach { kind ->
                    val selected = state.filters.kind == kind
                    val icon = when (kind) {
                        SearchKind.ALL -> Icons.Rounded.Explore
                        SearchKind.ANIME -> Icons.Rounded.PlayArrow
                        SearchKind.MANGA -> Icons.AutoMirrored.Rounded.MenuBook
                        SearchKind.NOVEL -> Icons.Rounded.AutoStories
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .then(
                                if (selected) {
                                    Modifier
                                        .background(Color(0xFF1B2942))
                                        .border(1.dp, Color(0xFF55C8FF).copy(alpha = 0.72f), RoundedCornerShape(12.dp))
                                } else {
                                    Modifier
                                },
                            )
                            .clickable(role = Role.Tab) { vm.setKind(kind) }
                            .semantics { this.selected = selected }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color(0xFF55C8FF) else Color(0xFF94A9C7),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = kind.displayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color(0xFFF2F7FF) else Color(0xFF94A9C7),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (!showRecent) {
            Spacer(Modifier.height(10.dp))
            FilterBar(state.filters, matureContent, vm, mangaMode)
            ResultsHeader(state.filters, vm, onRandom = state.results.takeIf { it.isNotEmpty() }?.let { r -> { pickRandom(r)?.let { onAnimeClick(it, "explore") } } })
        }
    }
    }
}

private val QuickExploreGenres = listOf(
    "Action", "Fantasy", "Romance", "Isekai",
    "Comedy", "Mystery", "Sci-Fi", "Slice of Life",
)

/** Quick Genre Bento & recent search chips shown when the search field is focused and blank. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentSearches(
    items: List<String>,
    selectedGenres: Set<String>,
    topPad: Dp,
    onPickGenre: (String) -> Unit,
    onPick: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(top = topPad + 12.dp, bottom = 16.dp + LocalNavBarPadding.current)) {
        item(key = "quick-genres-header") {
            Text(
                "Genre Populer",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF55C8FF),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
        item(key = "quick-genres-grid") {
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickExploreGenres.forEach { genre ->
                    TagChip(
                        label = genre,
                        selected = genre in selectedGenres,
                        onClick = { onPickGenre(genre) },
                    )
                }
            }
        }
        if (items.isNotEmpty()) {
            item(key = "recent-header") {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.browse_recent_searches), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = onClear) { Text(stringResource(R.string.browse_clear_all)) }
                }
            }
            item(key = "recent-chips") {
                FlowRow(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items.forEach { q ->
                        InputChip(
                            selected = false,
                            onClick = { onPick(q) },
                            label = { Text(q, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = { Icon(Icons.Rounded.History, null, Modifier.size(18.dp)) },
                            trailingIcon = {
                                IconButton(onClick = { onRemove(q) }, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Rounded.Close, stringResource(R.string.browse_clear), Modifier.size(16.dp))
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFF22314C)),
                            colors = InputChipDefaults.inputChipColors(
                                containerColor = Color(0xFF151F35),
                                labelColor = Color(0xFFF2F7FF),
                                leadingIconColor = Color(0xFF55C8FF),
                                trailingIconColor = Color(0xFF94A9C7),
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterBar(filters: ExploreFilters, matureContent: Boolean, vm: ExploreViewModel, mangaMode: Boolean) {
    // One row: the genre picker (a sheet), content types, then the age facet — instead of endless genre chips.
    var genresOpen by remember { mutableStateOf(false) }
    var maturityOpen by remember { mutableStateOf(false) }
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (filters.kind.includesAnime || mangaMode) item(key = "genre") { GenreChip(filters.genres.size) { genresOpen = true } }
        if (filters.kind.includesAnime || mangaMode) {
            val types = if (mangaMode) TypeFilter.readingEntries else TypeFilter.entries
            items(types, key = { it.name }) { t ->
                TagChip(stringResource(t.label), onClick = { vm.setType(t) }, selected = t == filters.type)
            }
        }
        item(key = "maturity") {
            Box {
                TagChip(
                    stringResource(filters.maturity.label),
                    onClick = { maturityOpen = true },
                    selected = filters.maturity != MaturityFilter.ALL,
                )
                DropdownMenu(
                    maturityOpen,
                    onDismissRequest = { maturityOpen = false },
                    shape = MaterialTheme.shapes.medium,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    MenuLabel(stringResource(R.string.browse_maturity_menu))
                    MaturityFilter.entries.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(stringResource(m.label)) },
                            onClick = { vm.setMaturity(m); maturityOpen = false },
                            trailingIcon = { if (m == filters.maturity) Icon(Icons.Rounded.Check, null) },
                            colors = MenuDefaults.itemColors(
                                textColor = MaterialTheme.colorScheme.onSurface,
                                trailingIconColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }
        }
    }
    if (genresOpen) {
        GenreSheet(
            genres = availableAnimeGenres(matureContent).map { it to it },
            selected = filters.genres,
            onToggle = vm::toggleGenre,
            onClear = { filters.genres.forEach(vm::toggleGenre) },
            onDismiss = { genresOpen = false },
        )
    }
}

/**
 * Title of what is shown, plus one menu for sort order and airing status.
 * [onRandom] is null while there is nothing to pick from.
 */
@Composable
private fun ResultsHeader(filters: ExploreFilters, vm: ExploreViewModel, onRandom: (() -> Unit)?) {
    var menuOpen by remember { mutableStateOf(false) }
    val randomCd = stringResource(R.string.browse_random_cd)
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            when {
                filters.query.trim().isNotEmpty() -> stringResource(R.string.browse_results_for, filters.query.trim())
                filters.kind == SearchKind.MANGA && filters.type == TypeFilter.LIGHT_NOVEL -> stringResource(R.string.browse_type_light_novel)
                filters.kind == SearchKind.MANGA -> stringResource(R.string.reading_library_title)
                filters.type == TypeFilter.DONGHUA -> stringResource(R.string.browse_type_donghua)
                filters.genres.isNotEmpty() -> filters.genres.joinToString(" + ")
                filters.type != TypeFilter.ALL -> stringResource(filters.type.label)
                else -> stringResource(R.string.browse_all_anime)
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        AssistChip(
            onClick = { onRandom?.invoke() },
            enabled = onRandom != null,
            label = { Text(stringResource(R.string.browse_random)) },
            leadingIcon = { Icon(Icons.Rounded.Casino, null, Modifier.size(18.dp)) },
            shape = RoundedCornerShape(50),
            colors = AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                leadingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
            modifier = Modifier.padding(end = 8.dp).semantics { contentDescription = randomCd },
        )
        Box {
            FilledTonalButton(
                onClick = { menuOpen = true },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(start = 16.dp, end = 12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                modifier = Modifier.heightIn(min = 40.dp),
            ) {
                Icon(Icons.Rounded.Sort, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (filters.status == StatusFilter.ALL) stringResource(filters.sort.label) else "${stringResource(filters.sort.label)} · ${stringResource(filters.status.label)}",
                    style = MaterialTheme.typography.labelLarge,
                )
                Icon(Icons.Rounded.ArrowDropDown, null)
            }
            DropdownMenu(
                menuOpen,
                onDismissRequest = { menuOpen = false },
                shape = MaterialTheme.shapes.medium,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                MenuLabel(stringResource(R.string.browse_sort_menu))
                SortOrder.entries.forEach { s ->
                    DropdownMenuItem(
                        text = { Text(stringResource(s.label)) },
                        onClick = { vm.setSort(s); menuOpen = false },
                        trailingIcon = { if (s == filters.sort) Icon(Icons.Rounded.Check, null) },
                        colors = MenuDefaults.itemColors(
                            textColor = MaterialTheme.colorScheme.onSurface,
                            trailingIconColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MenuLabel(stringResource(R.string.browse_status_menu))
                StatusFilter.entries.forEach { st ->
                    DropdownMenuItem(
                        text = { Text(stringResource(st.label)) },
                        onClick = { vm.setStatus(st); menuOpen = false },
                        trailingIcon = { if (st == filters.status) Icon(Icons.Rounded.Check, null) },
                        colors = MenuDefaults.itemColors(
                            textColor = MaterialTheme.colorScheme.onSurface,
                            trailingIconColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun ResultsGrid(
    state: ExploreUiState,
    vm: ExploreViewModel,
    onAnimeClick: OpenAnime,
    onMangaClick: (String) -> Unit,
    topPad: Dp,
    mangaMode: Boolean,
    onNovelClick: () -> Unit,
    onNovelDetail: (String) -> Unit,
) {
    val stagger = rememberStaggerState()
    val gridState = rememberLazyGridState()
    val nearEnd by remember {
        derivedStateOf {
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= gridState.layoutInfo.totalItemsCount - 9
        }
    }
    LaunchedEffect(nearEnd, state.results.size) {
        if (nearEnd && state.results.isNotEmpty() && !state.loading) vm.loadMore()
    }

    val showManga = state.filters.kind.includesManga
    val showNovel = state.filters.kind.includesNovel
    val mangaCaption = mangaStatusLabel()
    val mangaPosters = remember(state.mangaResults) { state.mangaResults.map { it to it.toPoster() } }
    val novelPosters = remember(state.novelResults) {
        state.novelResults.map { it to Anime(id = it.id, title = it.title, poster = it.cover, cover = it.cover, type = "LIGHT_NOVEL") }
    }
    val branch = when {
        (state.loading || (state.mangaLoading && !state.filters.kind.includesAnime) || (state.novelLoading && state.filters.kind == SearchKind.NOVEL)) &&
            state.results.isEmpty() && state.mangaResults.isEmpty() && state.novelResults.isEmpty() -> ResultsBranch.LOADING
        state.error != null && state.results.isEmpty() && state.mangaResults.isEmpty() && state.novelResults.isEmpty() -> ResultsBranch.ERROR
        state.results.isEmpty() && state.mangaResults.isEmpty() && state.novelResults.isEmpty() &&
            !state.loadingMore && !state.mangaLoading && !state.novelLoading && !state.kuramanimeLoading && !state.animekompiLoading && !state.donghuaLoading -> ResultsBranch.EMPTY
        else -> ResultsBranch.RESULTS
    }
    Crossfade(branch, animationSpec = tween(Motion.Medium), label = "exploreResults") { shown ->
    when (shown) {
        ResultsBranch.LOADING -> LazyVerticalGrid(
            columns = GridCells.Adaptive(108.dp),
            contentPadding = PaddingValues(start = 16.dp, top = topPad + 16.dp, end = 16.dp, bottom = 16.dp + LocalNavBarPadding.current),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = false,
        ) { items(12) { PosterSkeleton() } }

        ResultsBranch.ERROR -> Box(Modifier.padding(top = topPad)) { state.error?.let { ErrorState(it, vm::reload) } }

        ResultsBranch.EMPTY -> Box(Modifier.padding(top = topPad)) { MessageState(
            icon = Icons.Rounded.SearchOff,
            title = stringResource(R.string.browse_no_results),
            message = stringResource(R.string.browse_no_results_hint),
            actionLabel = if (state.filters.activeCount > 0) stringResource(R.string.browse_clear_filters) else null,
            onAction = if (state.filters.activeCount > 0) vm::clearFilters else null,
        ) }

        ResultsBranch.RESULTS -> LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(108.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = topPad + 12.dp, bottom = 16.dp + LocalNavBarPadding.current),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (mangaMode && state.filters.type == TypeFilter.LIGHT_NOVEL) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "novel-cta", contentType = "header") {
                    AssistChip(
                        onClick = onNovelClick,
                        label = { Text(stringResource(R.string.novel_entry)) },
                        leadingIcon = { Icon(Icons.Rounded.MenuBook, null) },
                    )
                }
            }
            if (showManga && mangaPosters.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "manga-header", contentType = "header") {
                    Text(
                        stringResource(R.string.manga_tab),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                    )
                }
                items(mangaPosters, key = { (manga, _) -> "manga-" + manga.id }, contentType = { "poster" }) { (manga, poster) ->
                    PosterCard(
                        poster,
                        onClick = { onMangaClick(manga.id) },
                        modifier = Modifier.animateItem(),
                        caption = mangaCaption(manga.status),
                    )
                }
            }
            if (showManga && mangaPosters.isNotEmpty() && state.results.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "anime-header", contentType = "header") {
                    Text(
                        stringResource(if (state.filters.type == TypeFilter.DONGHUA) R.string.browse_type_donghua else R.string.browse_all_anime),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                    )
                }
            }
            itemsIndexed(state.results, key = { _, a -> a.id }, contentType = { _, _ -> "poster" }) { index, anime ->
                PosterCard(
                    anime,
                    onClick = { onAnimeClick(anime, "explore") },
                    modifier = Modifier.animateItem().staggerIn(stagger, anime.id, index),
                    sharedOrigin = "explore",
                )
            }
            if (showNovel && novelPosters.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "novel-header", contentType = "header") {
                    Text(
                        "Light Novel",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                    )
                }
                items(novelPosters, key = { (novel, _) -> "novel-" + novel.id }, contentType = { "poster" }) { (novel, poster) ->
                    PosterCard(
                        poster,
                        onClick = { onNovelDetail(novel.id) },
                        modifier = Modifier.animateItem(),
                        caption = novel.sourceName.takeIf { it.isNotBlank() },
                    )
                }
            }
            if (state.mangaLoading || state.novelLoading || state.kuramanimeLoading || state.animekompiLoading || state.donghuaLoading) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                }
            }
            if (state.loadingMore || (!state.endReached && state.error == null)) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                    }
                }
            }
            if (state.error != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TextButton(onClick = vm::loadMore) { Text(stringResource(R.string.browse_load_failed_retry)) }
                    }
                }
            }
        }
    }
    }
}

private enum class ResultsBranch { LOADING, ERROR, EMPTY, RESULTS }
