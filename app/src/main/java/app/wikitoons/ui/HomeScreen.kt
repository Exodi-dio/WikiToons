package app.wikitoons.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind

private data class HomeRail(val title: String, val items: List<Series>)

@Composable
internal fun HomeScreen(
    state: AppUiState,
    onOpen: (Series) -> Unit,
    onToggleSave: (Series) -> Unit,
    onToggleAdult: () -> Unit,
    onSearch: () -> Unit,
    onRetry: () -> Unit,
) {
    val feed = state.home
    val rails = remember(feed, state.library) { homeRails(feed, state.library) }
    val savedIds = remember(state.library) { state.library.mapTo(HashSet()) { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { BrandHeader(state.adultMode, onToggleAdult = onToggleAdult, onSearch = onSearch) }
        if (state.homeLoading && state.home.isNotEmpty()) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(CircleShape)) }
        }
        if (state.homeError != null && state.home.isEmpty()) {
            item { ErrorCard(state.homeError, onRetry) }
        }
        if (state.homeLoading && state.home.isEmpty()) {
            item { LoadingState("") }
        }
        if (feed.isNotEmpty()) {
            item { SectionHeader(if (state.adultMode) "Spotlight" else "Popular") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(feed.take(5), key = { "featured-${it.id}" }) { series ->
                        FeaturedCard(
                            series = series,
                            onOpen = { onOpen(series) },
                            modifier = Modifier.fillParentMaxWidth(0.90f).height(196.dp),
                        )
                    }
                }
            }
        }

        rails.forEach { rail ->
            item { SectionHeader(rail.title) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(rail.items, key = { "${rail.title}-${it.id}" }) { series ->
                        SeriesCard(
                            series = series,
                            saved = series.id in savedIds,
                            onOpen = { onOpen(series) },
                            onToggleSave = { onToggleSave(series) },
                            modifier = Modifier.width(126.dp),
                        )
                    }
                }
            }
        }

        if (feed.size > 5) {
            item { SectionHeader("Explore") }
            items(feed.drop(5).chunked(3), key = { row -> "explore-${row.first().id}" }) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    row.forEach { series ->
                        SeriesCard(
                            series = series,
                            saved = series.id in savedIds,
                            onOpen = { onOpen(series) },
                            onToggleSave = { onToggleSave(series) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(6.dp)) }
    }
}

private fun homeRails(feed: List<Series>, library: List<Series>): List<HomeRail> = buildList {
    val recent = feed.drop(40).take(12).ifEmpty { feed.drop(5).take(12) }
    if (recent.isNotEmpty()) add(HomeRail("New", recent))

    if (library.isNotEmpty()) {
        val recommended = recommendedForYou(feed, library).take(12)
        if (recommended.isNotEmpty()) add(HomeRail("For you", recommended))
    }

    listOf(
        SeriesKind.MANHWA to "Manhwa",
        SeriesKind.MANGA to "Manga",
        SeriesKind.MANHUA to "Manhua",
    ).forEach { (kind, title) ->
        val matches = feed.filter { it.kind == kind }.take(12)
        if (matches.size >= 3) add(HomeRail(title, matches))
    }

    val niche = feed.drop(24).filterNot { it in recent }.take(12)
    if (niche.size >= 4) add(HomeRail("Hidden gems", niche))

    feed.flatMap { it.genres }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .take(2)
        .forEach { (genre, _) ->
            val matches = feed.withGenre(genre).take(12)
            if (matches.size >= 3) add(HomeRail(genre, matches))
        }
}

@Composable
private fun FeaturedCard(
    series: Series,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onOpen),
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
        if (series.contentRating == ContentRating.ADULT) {
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.52f),
                contentColor = Color.White,
            ) {
                Text(
                    "18+",
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        Text(
            series.title,
            modifier = Modifier.align(Alignment.BottomStart).padding(17.dp),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
