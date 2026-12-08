package app.wikitoons.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.wikitoons.core.model.Series

private enum class LibraryFilter(val label: String, val emptyLabel: String) {
    ALL("All", "No saved titles"),
    READ("Read", "No started titles"),
    UNREAD("Unread", "No unread titles"),
    DOWNLOADED("Downloaded", "No downloaded titles");

    fun matches(started: Boolean, downloaded: Boolean): Boolean = when (this) {
        ALL -> true
        READ -> started
        UNREAD -> !started
        DOWNLOADED -> downloaded
    }
}

@Composable
internal fun LibraryScreen(
    state: AppUiState,
    onOpen: (Series) -> Unit,
    onToggleSave: (Series) -> Unit,
    onColumnsChange: (Int) -> Unit,
    onExplore: () -> Unit,
) {
    var filterName by rememberSaveable { mutableStateOf(LibraryFilter.ALL.name) }
    var query by rememberSaveable { mutableStateOf("") }
    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    val filter = LibraryFilter.entries.firstOrNull { it.name == filterName } ?: LibraryFilter.ALL
    val saved = state.library.filter { series ->
        filter.matches(
            started = state.reading.startedAt.containsKey(series.id),
            downloaded = series.id in state.downloadedSeriesIds,
        )
    }.matchingLibraryQuery(query)
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 122.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            ScreenHeader("Library") {
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(42.dp)) {
                        Icon(Icons.Rounded.Menu, contentDescription = "Library layout")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.width(216.dp),
                        offset = DpOffset(0.dp, 8.dp),
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 14.dp,
                    ) {
                        (2..5).forEach { columns ->
                            val selected = state.libraryColumns == columns
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "$columns per row",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                onClick = {
                                    onColumnsChange(columns)
                                    menuExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        }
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
                            filterName = LibraryFilter.ALL.name
                        },
                    )
                }
            } else {
                items(saved.chunked(state.libraryColumns), key = { row -> row.first().id }) { row ->
                    TitleGridRow(
                        row = row,
                        columns = state.libraryColumns,
                        isSaved = state::isSaved,
                        onOpen = onOpen,
                        onToggleSave = onToggleSave,
                        showSave = true,
                    )
                }
            }
        }
    }
}
