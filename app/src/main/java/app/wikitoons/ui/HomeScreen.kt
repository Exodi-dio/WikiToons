package app.wikitoons.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind
import app.wikitoons.data.ReadingHistoryEntry

@Composable
internal fun HomeScreen(
    state: AppUiState,
    onOpen: (Series) -> Unit,
    onToggleSave: (Series) -> Unit,
    onContinue: (ReadingHistoryEntry) -> Unit,
    onSearch: () -> Unit,
    onCategory: (String) -> Unit,
    onRetry: () -> Unit,
) {
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val content = remember(state.home, state.library, state.reading.history) { homeContent(state) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { BrandHeader(onSearch = onSearch) }
        item {
            Column(modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)) {
                Text("Stories that pull you in", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Fresh webtoon, manhwa and manhua picks shaped around your reading.",
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (state.homeLoading && state.home.isNotEmpty()) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(2.dp))) }
        }
        if (state.homeError != null && state.home.isEmpty()) {
            item { ErrorCard(state.homeError, onRetry) }
        }
        if (state.homeLoading && state.home.isEmpty()) {
            item { LoadingState("") }
        }

        val recent = state.reading.history.take(3)
        if (recent.isNotEmpty()) {
            item { SectionHeader("Continue reading", trailing = recent.size.toString()) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recent, key = { it.key }) { entry ->
                        ContinueReadingCard(entry = entry, onClick = { onContinue(entry) })
                    }
                }
            }
        }

        if (content.featured.isNotEmpty()) {
            item { SectionHeader("Featured today") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(content.featured.size, key = { "featured-${content.featured[it].id}" }) { index ->
                        val series = content.featured[index]
                        FeaturedCard(
                            series = series,
                            rank = index + 1,
                            saved = state.isSaved(series),
                            onToggleSave = { onToggleSave(series) },
                            onOpen = { onOpen(series) },
                            modifier = Modifier.fillParentMaxWidth(0.90f).height(204.dp),
                        )
                    }
                }
            }
        }

        if (content.spotlight.isNotEmpty()) {
            item { SectionHeader("Webtoon spotlight", trailing = "Curated") }
            item { HomeSeriesRail(content.spotlight, state, onOpen, onToggleSave, "spotlight") }
        }

        item { SectionHeader("Find your mood") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Action", "Romance", "Fantasy", "Drama", "Comedy", "Thriller")) { mood ->
                    FilterPill(mood, selected = false, onClick = { onCategory(mood) })
                }
            }
        }

        if (content.personalTitle != null && content.personal.isNotEmpty()) {
            item {
                SectionHeader(
                    title = content.personalTitle.orEmpty(),
                    trailing = "For you",
                )
            }
            item { HomeSeriesRail(content.personal, state, onOpen, onToggleSave, "personal") }
        }

        if (content.trending.isNotEmpty()) {
            item { SectionHeader("Trending now", icon = Icons.Rounded.LocalFireDepartment) }
            item { HomeSeriesRail(content.trending, state, onOpen, onToggleSave, "trending", ranked = true) }
        }

        if (content.fresh.isNotEmpty()) {
            item { SectionHeader("New & noteworthy") }
            item { HomeSeriesRail(content.fresh, state, onOpen, onToggleSave, "fresh") }
        }

        if (content.manhua.isNotEmpty()) {
            item { SectionHeader("Manhua discoveries") }
            item { HomeSeriesRail(content.manhua, state, onOpen, onToggleSave, "manhua") }
        }

        if (content.explore.isNotEmpty()) {
            item { SectionHeader("More to explore", trailing = content.explore.size.toString()) }
            items(content.explore.chunked(3), key = { row -> "explore-${row.first().id}" }) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    row.forEach { series ->
                        SeriesCard(
                            series = series,
                            saved = state.isSaved(series),
                            onOpen = { onOpen(series) },
                            onToggleSave = { onToggleSave(series) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun HomeSeriesRail(
    items: List<Series>,
    state: AppUiState,
    onOpen: (Series) -> Unit,
    onToggleSave: (Series) -> Unit,
    key: String,
    ranked: Boolean = false,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(items.size, key = { "$key-${items[it].id}" }) { index ->
            val series = items[index]
            SeriesCard(
                series = series,
                saved = state.isSaved(series),
                rank = if (ranked) index + 1 else null,
                onOpen = { onOpen(series) },
                onToggleSave = { onToggleSave(series) },
                modifier = Modifier.width(132.dp),
            )
        }
    }
}

private data class HomeContent(
    val featured: List<Series>,
    val spotlight: List<Series>,
    val personalTitle: String?,
    val personal: List<Series>,
    val trending: List<Series>,
    val fresh: List<Series>,
    val manhua: List<Series>,
    val explore: List<Series>,
)

private fun homeContent(state: AppUiState): HomeContent {
    val general = state.home.filterNot { it.kind == SeriesKind.MANGA }.distinctBy { it.id }
    val byPopularity = general.sortedWith(
        compareByDescending<Series> { it.popularity ?: 0L }.thenByDescending { it.score?.tenPoint ?: 0f },
    )
    val featured = byPopularity.take(5)
    val spotlight = (
        general.filter { it.externalId("provider") == "WEBTOONS_EN" } +
            general.filter { it.kind == SeriesKind.MANHWA }.sortedByDescending { it.score?.tenPoint ?: 0f }
        ).distinctBy { it.id }.take(12)
    val seed = state.reading.history.firstOrNull()?.series ?: state.library.firstOrNull()
    val personal = if (seed != null) {
        recommendationsAbout(general, seed, state.library).take(12)
    } else {
        recommendedForYou(general, state.library).take(12)
    }
    val personalTitle = seed?.let { "Because you read ${it.title}" } ?: "Recommended for you"
    val trending = byPopularity.take(12)
    val fresh = general.drop(40).take(12).ifEmpty { general.drop(12).take(12) }
    val manhua = general.filter { it.kind == SeriesKind.MANHUA }
        .sortedByDescending { it.score?.tenPoint ?: 0f }
        .take(12)
    val shown = buildSet {
        addAll(featured.map { it.id })
        addAll(spotlight.map { it.id })
        addAll(personal.map { it.id })
        addAll(trending.map { it.id })
        addAll(fresh.map { it.id })
    }
    val explore = general.filterNot { it.id in shown }.take(18)
    return HomeContent(featured, spotlight, personalTitle, personal, trending, fresh, manhua, explore)
}

@Composable
private fun ContinueReadingCard(entry: ReadingHistoryEntry, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.width(296.dp).height(136.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        onClick = onClick,
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            ProviderCover(entry.series, Modifier.width(78.dp).height(116.dp).clip(MaterialTheme.shapes.small))
            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                Text(entry.series.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    entry.chapter.displayLabel(),
                    modifier = Modifier.padding(top = 5.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entry.pageCount > 0) {
                    LinearProgressIndicator(
                        progress = { ((entry.page + 1).toFloat() / entry.pageCount).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(3.dp),
                    )
                    Text(
                        "Page ${entry.page + 1} of ${entry.pageCount}",
                        modifier = Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        "Resume",
                        modifier = Modifier.padding(top = 12.dp),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedCard(
    series: Series,
    rank: Int?,
    saved: Boolean,
    onToggleSave: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.shadow(3.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpen),
    ) {
        ProviderCover(series, Modifier.fillMaxSize())
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.02f),
                    0.42f to Color.Black.copy(alpha = 0.08f),
                    1f to Color.Black.copy(alpha = 0.88f),
                ),
            ),
        )
        if (rank != null) RankBadge(rank, Modifier.align(Alignment.TopStart).padding(12.dp), onCover = true)
        if (saved) {
            SaveIconButton(
                saved = true,
                onClick = onToggleSave,
                onCover = true,
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            )
        }
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(series.title, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            series.score?.let { score ->
                RatingRow(score = score, modifier = Modifier.padding(top = 5.dp), color = Color.White)
            }
        }
    }
}
