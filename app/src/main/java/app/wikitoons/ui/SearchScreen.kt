package app.wikitoons.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    "18+",
)

@Composable
internal fun SearchScreen(
    state: AppUiState,
    onQueryChange: (String) -> Unit,
    onOpen: (Series) -> Unit,
    onToggleSave: (Series) -> Unit,
    onSelectCategory: (String) -> Unit,
    onRetryHome: () -> Unit,
) {
    val query = state.query.trim()
    val selectedCategory = state.selectedCategory

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 122.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { BrandHeader() }
        item {
            SearchField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = "Search",
                loading = state.searchLoading,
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
                        saved = state.isSaved(series.id),
                        onOpen = { onOpen(series) },
                        onToggleSave = { onToggleSave(series) },
                    )
                }
                if (!state.searchLoading && state.searchResults.isEmpty() && state.searchError == null) {
                    item { EmptyState(title = "No results") }
                }
            }
        } else if (selectedCategory != null) {
            val categoryResults = when (selectedCategory) {
                "18+" -> state.home
                "Manga" -> state.home.filter { it.kind == SeriesKind.MANGA }
                "Manhwa" -> state.home.filter { it.kind == SeriesKind.MANHWA }
                "Manhua" -> state.home.filter { it.kind == SeriesKind.MANHUA }
                else -> state.home.withGenre(selectedCategory)
            }
            item {
                SectionHeader(
                    title = selectedCategory,
                    trailing = "Clear",
                    onClick = { onSelectCategory("") },
                )
            }
            if (state.homeLoading && categoryResults.isEmpty()) {
                item { LoadingState("") }
            }
            if (categoryResults.isEmpty() && !state.homeLoading) {
                item { EmptyState(title = "No titles") }
            }
            items(categoryResults, key = { it.id }) { series ->
                SearchResultCard(
                    series = series,
                    saved = state.isSaved(series.id),
                    onOpen = { onOpen(series) },
                    onToggleSave = { onToggleSave(series) },
                )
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
                    Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        row.forEach { series ->
                            SeriesCard(
                                series = series,
                                saved = state.isSaved(series.id),
                                onOpen = { onOpen(series) },
                                onToggleSave = { onToggleSave(series) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
                item { SectionHeader("Browse") }
                items(browseCategories.chunked(2), key = { row -> row.first() }) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { category ->
                            CategoryCard(
                                category = category,
                                sample = categorySample(state.home, category, state.adultMode),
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

private fun categorySample(feed: List<Series>, category: String, adultMode: Boolean): Series? = when (category) {
    "Manga" -> feed.firstOrNull { it.kind == SeriesKind.MANGA }
    "18+" -> feed.firstOrNull().takeIf { adultMode }
    else -> feed.withGenre(category).firstOrNull()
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
                                if (isSystemInDarkTheme()) R.drawable.brand_glyph_white else R.drawable.brand_glyph_black,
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
