package app.wikitoons.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wikitoons.core.model.Series
import app.wikitoons.core.reading.DailyReadingActivity
import app.wikitoons.data.ReadingStatsSnapshot
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun StatsScreen(
    stats: ReadingStatsSnapshot,
    onOpenTitle: (Series) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { ScreenHeader("Reading stats", onBack = onBack) }
        if (stats.summary.totalActiveMillis == 0L && stats.summary.totalUniquePages == 0) {
            item {
                EmptyState(
                    title = "Your reading data starts here",
                    subtitle = "Time, pages and completed chapters are recorded only while the reader is visible.",
                )
            }
            return@LazyColumn
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroStat(
                    value = formatReadingDuration(stats.summary.todayActiveMillis),
                    label = "Active today",
                    modifier = Modifier.weight(1f),
                )
                HeroStat(
                    value = "${stats.summary.currentStreak}",
                    label = if (stats.summary.currentStreak == 1) "Day streak" else "Day streak",
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SmallStat("Total time", formatReadingDuration(stats.summary.totalActiveMillis), Modifier.weight(1f))
                SmallStat("Unique pages", stats.summary.totalUniquePages.toString(), Modifier.weight(1f))
                SmallStat("Chapters", stats.chaptersRead.toString(), Modifier.weight(1f))
            }
        }
        item {
            SectionHeader(
                title = "Last 7 days",
                trailing = "${stats.summary.activeDays} active ${if (stats.summary.activeDays == 1) "day" else "days"}",
            )
        }
        item { ReadingWeek(stats.days) }
        if (stats.titles.isNotEmpty()) {
            item { SectionHeader("Titles", trailing = stats.titles.size.toString()) }
            items(stats.titles, key = { it.series.id }) { title ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    onClick = { onOpenTitle(title.series) },
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProviderCover(
                            title.series,
                            Modifier.width(58.dp).height(78.dp).clip(MaterialTheme.shapes.small),
                        )
                        Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                            Text(
                                title.series.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${formatReadingDuration(title.activeMillis)} · ${title.uniquePages} pages · ${title.chaptersRead} completed",
                                modifier = Modifier.padding(top = 5.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            title.lastChapter?.let {
                                Text(
                                    if (title.pageCount > 0) "$it · Page ${title.lastPage + 1}/${title.pageCount}" else it,
                                    modifier = Modifier.padding(top = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Text(
                "Active time uses reader visibility and short heartbeats. Background time, preloaded pages and repeated page views are not counted.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HeroStat(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) {
            Text(value, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(
                label,
                modifier = Modifier.padding(top = 5.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SmallStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, modifier = Modifier.padding(top = 5.dp), style = MaterialTheme.typography.titleMedium, maxLines = 1)
        }
    }
}

@Composable
private fun ReadingWeek(days: List<DailyReadingActivity>) {
    val today = LocalDate.now()
    val values = (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        date to (days.firstOrNull { it.date == date }?.activeReadingMillis ?: 0)
    }
    val maximum = values.maxOf { it.second }.coerceAtLeast(1L)
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            modifier = Modifier.fillMaxWidth().height(150.dp).padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            values.forEach { (date, value) ->
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (value == 0L) "–" else "${(value / 60_000.0).roundToInt()}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .fillMaxWidth()
                            .height(82.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .fillMaxHeight((value.toFloat() / maximum).coerceIn(0.04f, 1f))
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                    Text(
                        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        modifier = Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

internal fun formatReadingDuration(millis: Long): String {
    val minutes = millis.coerceAtLeast(0) / 60_000
    if (millis > 0 && minutes == 0L) return "<1m"
    val hours = minutes / 60
    val remaining = minutes % 60
    return when {
        hours > 0 && remaining > 0 -> "${hours}h ${remaining}m"
        hours > 0 -> "${hours}h"
        else -> "${remaining}m"
    }
}
