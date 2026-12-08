package app.wikitoons.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wikitoons.core.model.Series
import app.wikitoons.data.ChapterUpdate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun UpdatesScreen(
    state: AppUiState,
    onOpen: (Series) -> Unit,
    onToggleRead: (ChapterUpdate) -> Unit,
    onRefresh: () -> Unit,
) {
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
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onOpen)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProviderCover(
                update.series,
                Modifier.width(70.dp).height(94.dp).clip(RoundedCornerShape(13.dp)),
            )
            Column(modifier = Modifier.padding(start = 13.dp).weight(1f)) {
                Text(
                    update.series.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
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

private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yy · HH:mm", Locale.ROOT)
