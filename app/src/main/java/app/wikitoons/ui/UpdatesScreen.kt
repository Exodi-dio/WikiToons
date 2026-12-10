package app.wikitoons.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.Chapter
import app.wikitoons.data.ChapterUpdate
import app.wikitoons.data.DownloadItem
import app.wikitoons.data.DownloadStatus
import app.wikitoons.data.ReadingHistoryEntry
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun UpdatesScreen(
    state: AppUiState,
    onOpen: (Series) -> Unit,
    onToggleRead: (ChapterUpdate) -> Unit,
    onRefresh: () -> Unit,
    onContinue: (ReadingHistoryEntry) -> Unit,
    onDeleteHistory: (Set<String>) -> Unit,
    downloadTasks: List<DownloadItem>,
    onOpenTitle: (Series) -> Unit,
    onPause: (String) -> Unit,
    onResume: (Series) -> Unit,
    onCancel: (String) -> Unit,
    onCancelChapter: (Series, Chapter) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(0) }
    var selectedHistory by rememberSaveable { mutableStateOf<Set<String>>(emptySet()) }
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 122.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader("Updates") {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                    IconButton(onClick = onRefresh, enabled = !state.updatesLoading) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh chapter updates")
                    }
                }
            }
        }
        state.updateDownloadProgress?.let { progress ->
            item { AppUpdateDownloadCard(state.availableUpdate?.version, progress) }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterPill("Recent", tab == 0) { tab = 0 } }
                item { FilterPill("History", tab == 1) { tab = 1 } }
                item { FilterPill("Downloads", tab == 2) { tab = 2 } }
            }
        }

        if (tab == 2) {
            val downloadedSeries = (downloadTasks.map { it.series } + state.library.filter { it.id in state.downloadedSeriesIds })
                .distinctBy { it.id }
            item { SectionHeader("Chapter downloads", icon = Icons.Rounded.Download) }
            if (downloadedSeries.isEmpty()) {
                item { EmptyState("No downloads", "Save a chapter from its title page to see it here.") }
            } else {
                items(downloadedSeries, key = { it.id }) { series ->
                    DownloadTitleCard(
                        series = series,
                        tasks = downloadTasks.filter { it.series.id == series.id },
                        onOpen = { onOpenTitle(series) },
                        onPause = { onPause(series.id) },
                        onResume = { onResume(series) },
                        onCancel = { onCancel(series.id) },
                        onCancelChapter = { chapter -> onCancelChapter(series, chapter) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        } else if (tab == 0) {
            item { SectionHeader("Most recent", icon = Icons.Rounded.History) }
            if (state.library.isEmpty()) {
                item { EmptyState("No saved titles", "Save a title to see its latest chapters here.") }
            } else if (state.updatesLoading && state.chapterUpdates.isEmpty()) {
                item { LoadingState("Checking your Library") }
            } else if (state.updatesError != null && state.chapterUpdates.isEmpty()) {
                item { ErrorCard(state.updatesError, onRefresh) }
            } else if (state.chapterUpdates.isEmpty()) {
                item { EmptyState("No recent chapters", "Pull in the latest uploads with Refresh.") }
            } else {
                items(state.chapterUpdates, key = { "${it.series.id}:${it.chapter.providerId}:${it.chapter.id}" }) { update ->
                    val read = update.chapter.readingKey in state.reading.readChapters[update.series.id].orEmpty()
                    UpdateCard(
                        update = update,
                        read = read,
                        onOpen = { onOpen(update.series) },
                        onToggleRead = { onToggleRead(update) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        } else {
            if (selectedHistory.isNotEmpty()) {
                item {
                    SectionHeader(
                        "${selectedHistory.size} selected",
                        trailing = "Delete",
                        onClick = {
                            onDeleteHistory(selectedHistory)
                            selectedHistory = emptySet()
                        },
                        icon = Icons.Rounded.Delete,
                    )
                }
            } else {
                item { SectionHeader("Reading history", icon = Icons.Rounded.History) }
            }
            if (state.reading.history.isEmpty()) {
                item { EmptyState("No reading history", "Open a chapter and it will appear here.") }
            } else {
                items(state.reading.history, key = { it.key }) { entry ->
                    val selected = entry.key in selectedHistory
                    HistoryCard(
                        entry = entry,
                        selected = selected,
                        selectionMode = selectedHistory.isNotEmpty(),
                        onClick = {
                            if (selectedHistory.isNotEmpty()) {
                                selectedHistory = if (selected) selectedHistory - entry.key else selectedHistory + entry.key
                            } else {
                                onContinue(entry)
                            }
                        },
                        onLongClick = {
                            selectedHistory = if (selected) selectedHistory - entry.key else selectedHistory + entry.key
                        },
                        onOpenTitle = { onOpenTitle(entry.series) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadTitleCard(
    series: Series,
    tasks: List<DownloadItem>,
    onOpen: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onCancelChapter: (Chapter) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val active = tasks.filter { it.status != DownloadStatus.COMPLETED }
    val progress = if (tasks.isEmpty()) 1f else tasks.map { it.progress }.average().toFloat()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProviderCover(
                    series,
                    Modifier.width(62.dp).height(84.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpen),
                )
                Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(series.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        when {
                            active.isNotEmpty() -> "${active.size} remaining · ${(progress * 100).roundToInt()}%"
                            tasks.isNotEmpty() -> "${tasks.size} downloaded"
                            else -> "Downloaded"
                        },
                        modifier = Modifier.padding(top = 5.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (active.isNotEmpty()) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Download actions")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Pause all") }, onClick = {
                            onPause()
                            menuExpanded = false
                        })
                        DropdownMenuItem(text = { Text("Resume all") }, onClick = {
                            onResume()
                            menuExpanded = false
                        })
                        DropdownMenuItem(text = { Text("Cancel all") }, onClick = {
                            onCancel()
                            menuExpanded = false
                        })
                    }
                }
            }
            active.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.chapter.displayLabel(), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            when (item.status) {
                                DownloadStatus.QUEUED -> "Queued"
                                DownloadStatus.DOWNLOADING -> "${(item.progress * 100).roundToInt()}%"
                                DownloadStatus.PAUSED -> "Paused"
                                DownloadStatus.FAILED -> item.error?.let { "Failed · $it" } ?: "Failed · Resume to retry"
                                DownloadStatus.COMPLETED -> "Downloaded"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (item.status == DownloadStatus.DOWNLOADING) {
                        CircularProgressIndicator(
                            progress = { item.progress },
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                    IconButton(onClick = { onCancelChapter(item.chapter) }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel ${item.chapter.displayLabel()}")
                    }
                }
            }
        }
    }
}

@Composable
private fun AppUpdateDownloadCard(version: String?, progress: Float) {
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Downloading ${version ?: "update"}", style = MaterialTheme.typography.titleMedium)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )
            Text(
                "${(progress * 100).roundToInt()}%",
                modifier = Modifier.padding(top = 5.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun UpdateCard(
    update: ChapterUpdate,
    read: Boolean,
    onOpen: () -> Unit,
    onToggleRead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth().alpha(if (read) 0.58f else 1f),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpen).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProviderCover(update.series, Modifier.width(70.dp).height(94.dp).clip(RoundedCornerShape(10.dp)))
            Column(modifier = Modifier.padding(start = 13.dp).weight(1f)) {
                Text(update.series.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    update.chapter.displayLabel(),
                    modifier = Modifier.padding(top = 5.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    update.chapter.publishedAt?.let { DATE_FORMAT.format(it.atZone(ZoneId.systemDefault())) } ?: "Date unknown",
                    modifier = Modifier.padding(top = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onToggleRead, modifier = Modifier.size(42.dp)) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = if (read) "Mark as unread" else "Mark as read",
                    tint = if (read) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryCard(
    entry: ReadingHistoryEntry,
    selected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenTitle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProviderCover(
                entry.series,
                Modifier.width(70.dp).height(94.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onOpenTitle),
            )
            Column(modifier = Modifier.padding(start = 13.dp).weight(1f)) {
                Text(entry.series.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    entry.chapter.displayLabel(),
                    modifier = Modifier.padding(top = 5.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    if (entry.pageCount > 0) "Page ${entry.page + 1} of ${entry.pageCount}" else "Continue reading",
                    modifier = Modifier.padding(top = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    DATE_FORMAT.format(entry.openedAt.atZone(ZoneId.systemDefault())),
                    modifier = Modifier.padding(top = 3.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                if (selectionMode) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                contentDescription = if (selected) "Selected" else "Continue reading",
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yy · HH:mm", Locale.ROOT)
