package app.wikitoons.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
    onColumnsChange: (Int) -> Unit,
    onExplore: () -> Unit,
) {
    var filterName by rememberSaveable { mutableStateOf(LibraryFilter.UNREAD.name) }
    var query by rememberSaveable { mutableStateOf("") }
    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    val filter = LibraryFilter.valueOf(filterName)
    val saved = state.library.filter(filter::matches).matchingLibraryQuery(query)
    val savedIds = state.library.mapTo(HashSet()) { it.id }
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
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        (2..5).forEach { columns ->
                            DropdownMenuItem(
                                text = { Text("$columns per row") },
                                leadingIcon = {
                                    if (state.libraryColumns == columns) {
                                        Icon(Icons.Rounded.Check, contentDescription = null)
                                    }
                                },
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
                            filterName = LibraryFilter.UNREAD.name
                        },
                    )
                }
            } else {
                items(saved.chunked(state.libraryColumns), key = { row -> row.first().id }) { row ->
                    TitleGridRow(
                        row = row,
                        columns = state.libraryColumns,
                        savedIds = savedIds,
                        onOpen = onOpen,
                        onToggleSave = onToggleSave,
                        showSave = true,
                    )
                }
            }
        }
    }
}
