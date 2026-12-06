package app.wikitoons.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.wikitoons.core.model.Series

private val searchCategories = listOf("Action", "Romance", "Fantasy", "Comedy", "Drama", "Thriller", "Sci-fi", "Slice of life")

@Composable
internal fun SearchScreen(
    state: AppUiState,
    onQueryChange: (String) -> Unit,
    onOpen: (Series) -> Unit,
    onToggleSave: (Series) -> Unit,
    onToggleAdult: () -> Unit,
    onRetryHome: () -> Unit,
) {
    var selectedGenre by rememberSaveable { mutableStateOf<String?>(null) }
    val query = state.query.trim()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { BrandHeader(state.adultMode, onToggleAdult = onToggleAdult) }
        item {
            SearchField(
                value = state.query,
                onValueChange = {
                    if (it.isNotBlank()) selectedGenre = null
                    onQueryChange(it)
                },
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
        } else if (selectedGenre != null) {
            val categoryResults = state.home.withGenre(selectedGenre)
            item {
                SectionHeader(
                    title = selectedGenre.orEmpty(),
                    trailing = "Clear",
                    onClick = { selectedGenre = null },
                )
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
                items(state.home.take(12).chunked(3), key = { row -> row.first().id }) { row ->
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
                item { SectionHeader("Genres") }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(searchCategories) { genre ->
                            FilterPill(genre, selected = false) { selectedGenre = genre }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(4.dp)) }
    }
}
