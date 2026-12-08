package app.wikitoons.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wikitoons.R
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind

private val browseCategories = listOf(
    "Manga",
    "Action",
    "Romance",
    "Fantasy",
    "Comedy",
    "Drama",
    "Thriller",
    "Sci-fi",
    "Slice of life",
    WikiToonsViewModel.ADULT_CATEGORY,
)

@Composable
internal fun SearchScreen(
    state: AppUiState,
    onQueryChange: (String) -> Unit,
    onOpen: (Series) -> Unit,
    onToggleSave: (Series) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onSelectQuery: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onRetryHome: () -> Unit,
) {
    val query = state.query.trim()
    var searchActive by rememberSaveable { mutableStateOf(false) }
    val recommendations = remember(state.home) {
        state.home.sortedWith(
            compareByDescending<Series> { it.popularity ?: 0L }.thenByDescending { it.score?.tenPoint ?: 0f },
        ).distinctBy { it.title }.take(8)
    }
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val categories = if (state.showAdultCategory) browseCategories else browseCategories - WikiToonsViewModel.ADULT_CATEGORY
    LaunchedEffect(searchActive, query.isEmpty()) {
        if (searchActive && query.isEmpty()) listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 122.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { ScreenHeader("Search") }
        item {
            SearchField(
                value = state.query,
                onValueChange = {
                    searchActive = true
                    onQueryChange(it)
                },
                placeholder = "Search",
                loading = state.searchLoading,
                onFocusChanged = { searchActive = it },
                onSearch = onSubmitSearch,
            )
        }

        if (query.isNotEmpty()) {
            if (state.searchLoading && state.searchResults.isNotEmpty()) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(CircleShape)) }
            }
            if (query.length >= 2) {
                if (state.searchError != null) {
                    item { ErrorCard(state.searchError, onRetry = { onQueryChange(state.query) }) }
                }
                if (state.searchLoading && state.searchResults.isEmpty() && state.searchError == null) {
                    item { LoadingState("") }
                }
                items(state.searchResults, key = { it.id }) { series ->
                    SearchResultCard(
                        series = series,
                        saved = state.isSaved(series),
                        onOpen = { onOpen(series) },
                        onToggleSave = { onToggleSave(series) },
                    )
                }
                if (!state.searchLoading && state.searchResults.isEmpty() && state.searchError == null) {
                    item { EmptyState(title = "No results") }
                }
            }
        } else if (searchActive) {
            if (state.searchHistory.isNotEmpty()) {
                item { SectionHeader("Recent searches") }
                items(state.searchHistory, key = { "history-$it" }) { history ->
                    SearchSuggestionRow(
                        query = history,
                        icon = Icons.Rounded.History,
                        onClick = { onSelectQuery(history) },
                        trailing = {
                            IconButton(onClick = { onRemoveHistory(history) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove $history from history")
                            }
                        },
                    )
                }
            }
            if (recommendations.isNotEmpty()) {
                item { SectionHeader("Trending searches", icon = Icons.Rounded.LocalFireDepartment) }
                items(recommendations, key = { "recommended-${it.id}" }) { series ->
                    SearchSuggestionRow(
                        query = series.title,
                        icon = Icons.Rounded.LocalFireDepartment,
                        onClick = { onSelectQuery(series.title) },
                        trailing = {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                                IconButton(onClick = { onSelectQuery(series.title) }) {
                                    Icon(Icons.Rounded.NorthWest, contentDescription = "Search ${series.title}")
                                }
                            }
                        },
                    )
                }
            }
        } else {
            if (state.homeLoading && state.home.isEmpty()) {
                item { LoadingState("") }
            }
            if (state.homeError != null && state.home.isEmpty()) {
                item { ErrorCard(state.homeError, onRetryHome) }
            }
            if (state.home.isNotEmpty()) {
                item { SectionHeader("Discover") }
                items(
                    state.home.filterNot { it.kind == SeriesKind.MANGA }.take(12).chunked(3),
                    key = { row -> row.first().id },
                ) { row ->
                    TitleGridRow(
                        row = row,
                        columns = 3,
                        isSaved = state::isSaved,
                        onOpen = onOpen,
                        onToggleSave = onToggleSave,
                    )
                }
                item { SectionHeader("Browse") }
                items(categories.chunked(2), key = { row -> row.first() }) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { category ->
                            CategoryCard(
                                category = category,
                                sample = categorySample(state.home, state.adultCatalog, category),
                                onClick = { onSelectCategory(category) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSuggestionRow(
    query: String,
    icon: ImageVector,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(21.dp),
            )
            Text(
                query,
                modifier = Modifier.padding(start = 13.dp).weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            trailing()
        }
    }
}

private fun categorySample(home: List<Series>, adult: List<Series>, category: String): Series? = when (category) {
    "Manga" -> home.firstOrNull { it.kind == SeriesKind.MANGA }
    WikiToonsViewModel.ADULT_CATEGORY -> adult.firstOrNull()
    else -> home.withGenre(category).firstOrNull()
}

@Composable
private fun CategoryCard(
    category: String,
    sample: Series?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(148.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Text(
                category,
                modifier = Modifier.align(Alignment.TopStart).padding(14.dp),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 12.dp)
                    .size(92.dp),
            ) {
                Surface(
                    modifier = Modifier.align(Alignment.BottomStart).offset(x = 8.dp, y = (-6).dp).size(80.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.outline,
                ) {}
                Surface(
                    modifier = Modifier.align(Alignment.BottomStart).offset(x = 4.dp, y = (-3).dp).size(80.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                ) {}
                if (sample != null) {
                    ProviderCover(
                        sample,
                        Modifier.align(Alignment.BottomStart).size(80.dp).clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .size(80.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(
                                if (LocalAppDarkTheme.current) R.drawable.brand_glyph_white else R.drawable.brand_glyph_black,
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                            contentScale = ContentScale.Fit,
                            alpha = 0.24f,
                        )
                    }
                }
            }
        }
    }
}
