package app.wikitoons.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import app.wikitoons.core.model.Series

private enum class LibraryFilter(val label: String, val emptyLabel: String) {
    DOWNLOADED("Downloaded", "No downloads"),
    READ_COMPLETED("Read / completed", "No completed titles"),
    UNREAD("Unread", "No unread titles");

    fun matches(series: Series): Boolean = when (this) {
        DOWNLOADED -> false
        READ_COMPLETED -> series.isCompleted
        UNREAD -> !series.isCompleted
    }
}

private val Series.isCompleted: Boolean
    get() = status?.contains("complete", ignoreCase = true) == true

@Composable
internal fun LibraryScreen(
    state: AppUiState,
    onOpen: (Series) -> Unit,
    onToggleSave: (Series) -> Unit,
    onExplore: () -> Unit,
) {
    var filterName by rememberSaveable { mutableStateOf(LibraryFilter.UNREAD.name) }
    var query by rememberSaveable { mutableStateOf("") }
    val filter = LibraryFilter.valueOf(filterName)
    val saved = state.library
        .filter(filter::matches)
        .matchingLibraryQuery(query)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 122.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { BrandHeader() }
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
                        title = if (query.isBlank()) filter.emptyLabel else "No matches",
                        actionLabel = "Clear",
                        onAction = {
                            query = ""
                            filterName = LibraryFilter.UNREAD.name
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
    }
}
