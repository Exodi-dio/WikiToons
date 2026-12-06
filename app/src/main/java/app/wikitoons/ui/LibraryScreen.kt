package app.wikitoons.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind

private enum class LibraryFilter(val label: String) {
    ALL("All"),
    MANHWA("Manhwa"),
    MANHUA("Manhua"),
    MANGA("Manga"),
    ADULT("18+");

    fun matches(series: Series): Boolean = when (this) {
        ALL -> true
        MANHWA -> series.kind == SeriesKind.MANHWA
        MANHUA -> series.kind == SeriesKind.MANHUA
        MANGA -> series.kind == SeriesKind.MANGA
        ADULT -> series.contentRating == ContentRating.ADULT
    }
}

@Composable
internal fun LibraryScreen(
    state: AppUiState,
    onOpen: (Series) -> Unit,
    onToggleSave: (Series) -> Unit,
    onToggleAdult: () -> Unit,
    onExplore: () -> Unit,
) {
    var filterName by rememberSaveable { mutableStateOf(LibraryFilter.ALL.name) }
    var query by rememberSaveable { mutableStateOf("") }
    val filter = LibraryFilter.valueOf(filterName)
    val saved = state.library
        .filter(filter::matches)
        .matchingLibraryQuery(query)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { BrandHeader(state.adultMode, onToggleAdult = onToggleAdult) }
        if (state.library.isEmpty()) {
            item {
                EmptyState(
                    title = "No saved titles",
                    actionLabel = "Explore",
                    onAction = onExplore,
                )
            }
        } else {
            item {
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search saved titles",
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LibraryFilter.entries) { option ->
                        FilterPill(option.label, filter == option) { filterName = option.name }
                    }
                }
            }
            if (saved.isEmpty()) {
                item {
                    EmptyState(
                        title = "No matches",
                        actionLabel = "Clear",
                        onAction = {
                            query = ""
                            filterName = LibraryFilter.ALL.name
                        },
                    )
                }
            } else {
                items(saved.chunked(2), key = { row -> row.first().id }) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                        row.forEach { series ->
                            SeriesCard(
                                series = series,
                                saved = true,
                                onOpen = { onOpen(series) },
                                onToggleSave = { onToggleSave(series) },
                                modifier = Modifier.weight(1f),
                                showSave = true,
                            )
                        }
                        if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(4.dp)) }
    }
}
