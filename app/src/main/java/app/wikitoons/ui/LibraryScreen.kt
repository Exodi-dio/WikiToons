package app.wikitoons.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import app.wikitoons.core.model.Series
import app.wikitoons.data.LibrarySort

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
    onOpenStats: () -> Unit,
    onSort: (LibrarySort) -> Unit,
    onCreateCollection: (String) -> Unit,
    onAssignCollection: (String, String?) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onExplore: () -> Unit,
) {
    var filterName by rememberSaveable { mutableStateOf(LibraryFilter.ALL.name) }
    var selectedCollection by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    var showCollections by rememberSaveable { mutableStateOf(false) }
    val filter = LibraryFilter.entries.firstOrNull { it.name == filterName } ?: LibraryFilter.ALL
    val collectionTitles = state.library.filter {
        selectedCollection == null || state.libraryOrganization.assignments[it.id] == selectedCollection
    }
    val filtered = collectionTitles.filter { series ->
        filter.matches(
            started = state.reading.startedAt.containsKey(series.id),
            downloaded = series.id in state.downloadedSeriesIds,
        )
    }
    val saved = filtered.matchingLibraryQuery(query).sortedForLibrary(state)
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ScreenHeader("Library") {
                IconButton(onClick = onOpenStats, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Outlined.BarChart, contentDescription = "Reading stats")
                }
                IconButton(onClick = { showCollections = true }, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Outlined.CreateNewFolder, contentDescription = "Manage collections")
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(42.dp)) {
                        Icon(Icons.Outlined.Menu, contentDescription = "Library sorting and layout")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.width(236.dp),
                        offset = DpOffset(0.dp, 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 6.dp,
                    ) {
                            Text(
                                "Sort by",
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            LibrarySort.entries.forEach { sort ->
                                DropdownMenuItem(
                                    text = { Text(sort.label) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = if (state.libraryOrganization.sort == sort) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.Transparent
                                            },
                                        )
                                    },
                                    onClick = {
                                        onSort(sort)
                                        menuExpanded = false
                                    },
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            Text(
                                "Titles per row",
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            (2..5).forEach { columns ->
                                DropdownMenuItem(
                                    text = { Text("$columns per row") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = if (state.libraryColumns == columns) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.Transparent
                                            },
                                        )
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
            item { EmptyState(title = "No saved titles", actionLabel = "Explore", onAction = onExplore) }
        } else {
            item {
                SearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search saved titles",
                )
            }
            if (state.libraryOrganization.collections.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterPill("All collections", selectedCollection == null) { selectedCollection = null }
                        }
                        items(state.libraryOrganization.collections.toList()) { collection ->
                            FilterPill(collection, selectedCollection == collection) { selectedCollection = collection }
                        }
                    }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LibraryFilter.entries) { option ->
                        val count = collectionTitles.count { series ->
                            option.matches(
                                started = state.reading.startedAt.containsKey(series.id),
                                downloaded = series.id in state.downloadedSeriesIds,
                            )
                        }
                        FilterPill(option.label, filter == option, count) { filterName = option.name }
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
                            selectedCollection = null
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

    if (showCollections) {
        CollectionManagerDialog(
            state = state,
            onCreate = onCreateCollection,
            onAssign = onAssignCollection,
            onDelete = onDeleteCollection,
            onDismiss = { showCollections = false },
        )
    }
}

@Composable
private fun CollectionManagerDialog(
    state: AppUiState,
    onCreate: (String) -> Unit,
    onAssign: (String, String?) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    AppFloatingDialog(onDismiss = onDismiss) {
        Text("Collections", style = MaterialTheme.typography.titleLarge)
        Row(modifier = Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(32) },
                modifier = Modifier.weight(1f),
                placeholder = { Text("New collection") },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
            )
            IconButton(
                onClick = {
                    if (name.isNotBlank()) {
                        onCreate(name)
                        name = ""
                    }
                },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Create collection")
            }
        }
        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).padding(top = 8.dp)) {
            if (state.libraryOrganization.collections.isNotEmpty()) {
                item {
                    Text(
                        "Your collections",
                        modifier = Modifier.padding(vertical = 8.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(state.libraryOrganization.collections.toList()) { collection ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            collection,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        val count = state.libraryOrganization.assignments.values.count { it == collection }
                        Text(count.toString(), style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { onDelete(collection) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete $collection")
                        }
                    }
                }
                item { HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp)) }
            }
            item {
                Text(
                    "Tap a title to change its collection",
                    modifier = Modifier.padding(vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(state.library, key = { it.id }) { series ->
                val choices = listOf<String?>(null) + state.libraryOrganization.collections.toList()
                val current = state.libraryOrganization.assignments[series.id]
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        val next = (choices.indexOfFirst { it == current } + 1).mod(choices.size)
                        onAssign(series.id, choices[next])
                    }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(series.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        current ?: "None",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        DialogActionButton(title = "Done", emphasized = true, onClick = onDismiss, modifier = Modifier.padding(top = 12.dp))
    }
}

private fun List<Series>.sortedForLibrary(state: AppUiState): List<Series> = when (state.libraryOrganization.sort) {
    LibrarySort.RECENTLY_ADDED -> sortedByDescending { state.libraryAddedAt[it.id] ?: 0L }
    LibrarySort.TITLE -> sortedBy { it.title.lowercase() }
    LibrarySort.LAST_READ -> sortedByDescending { series ->
        state.reading.history.firstOrNull { it.series.id == series.id }?.openedAt?.toEpochMilli() ?: 0L
    }
    LibrarySort.PROGRESS -> sortedWith(
        compareByDescending<Series> { state.reading.startedAt.containsKey(it.id) }
            .thenByDescending { series ->
                val position = state.reading.positions[series.id]
                if (position != null && position.pageCount > 0) position.page.toFloat() / position.pageCount else 0f
            },
    )
}
