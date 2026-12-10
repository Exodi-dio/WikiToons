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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind

private data class HomeRail(
    val title: String,
    val items: List<Series>,
    val ranked: Boolean = false,
)

@Composable
internal fun HomeScreen(
    state: AppUiState,
    onOpen: (Series) -> Unit,
    onToggleSave: (Series) -> Unit,
    onSearch: () -> Unit,
    onRetry: () -> Unit,
) {
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val popular = remember(state.home) {
        state.home.filterNot { it.kind == SeriesKind.MANGA }
            .sortedWith(compareByDescending<Series> { it.popularity ?: 0L }.thenByDescending { it.score?.tenPoint ?: 0f })
            .take(5)
    }
    val generalFeed = remember(state.home) { state.home.filterNot { it.kind == SeriesKind.MANGA } }
    val rails = remember(state.home, state.library) { homeRails(state.home, state.library) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 122.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { BrandHeader(onSearch = onSearch) }
        if (state.homeLoading && state.home.isNotEmpty()) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(CircleShape)) }
        }
        if (state.homeError != null && state.home.isEmpty()) {
            item { ErrorCard(state.homeError, onRetry) }
        }
        if (state.homeLoading && state.home.isEmpty()) {
            item { LoadingState("") }
        }
        if (popular.isNotEmpty()) {
            item { SectionHeader("Popular", icon = Icons.Rounded.Favorite) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(popular.size, key = { "featured-${popular[it].id}" }) { index ->
                        val series = popular[index]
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

        rails.forEach { rail ->
            item {
                SectionHeader(
                    rail.title,
                    icon = if (rail.title == "Trending") Icons.Rounded.LocalFireDepartment else null,
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(rail.items.size, key = { "${rail.title}-${rail.items[it].id}" }) { index ->
                        val series = rail.items[index]
                        SeriesCard(
                            series = series,
                            saved = state.isSaved(series),
                            rank = if (rail.ranked) index + 1 else null,
                            onOpen = { onOpen(series) },
                            onToggleSave = { onToggleSave(series) },
                            modifier = Modifier.width(126.dp),
                        )
                    }
                }
            }
        }

        if (generalFeed.size > 5) {
            item { SectionHeader("Explore") }
            items(generalFeed.drop(5).chunked(3), key = { row -> "explore-${row.first().id}" }) { row ->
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

private fun homeRails(feed: List<Series>, library: List<Series>): List<HomeRail> = buildList {
    val general = feed.filterNot { it.kind == SeriesKind.MANGA }
    val trending = general.sortedWith(
        compareByDescending<Series> { it.popularity ?: 0L }.thenByDescending { it.score?.tenPoint ?: 0f },
    ).take(12)
    if (trending.isNotEmpty()) add(HomeRail("Trending", trending, ranked = true))

    val recent = general.drop(40).take(12).ifEmpty { general.drop(5).take(12) }
    if (recent.isNotEmpty()) add(HomeRail("New", recent))

    if (library.isNotEmpty()) {
        val recommended = recommendedForYou(general, library).take(12)
        if (recommended.isNotEmpty()) add(HomeRail("For you", recommended))
    }

    listOf(
        SeriesKind.MANHWA to "Manhwa",
        SeriesKind.MANHUA to "Manhua",
    ).forEach { (kind, title) ->
        val matches = general.filter { it.kind == kind }.take(12)
        if (matches.size >= 3) add(HomeRail(title, matches))
    }

    val manga = feed.filter { it.kind == SeriesKind.MANGA }.take(12)
    if (manga.isNotEmpty()) add(HomeRail("Manga", manga, ranked = true))

    val niche = general.drop(24).filterNot { it in recent }.take(12)
    if (niche.size >= 4) add(HomeRail("Hidden gems", niche))

    general.flatMap { it.genres }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .take(2)
        .forEach { (genre, _) ->
            val matches = general.withGenre(genre)
                .sortedWith(
                    compareByDescending<Series> { it.popularity ?: 0L }
                        .thenByDescending { it.score?.tenPoint ?: 0f },
                )
                .take(12)
            if (matches.size >= 3) add(HomeRail("Popular in $genre", matches, ranked = true))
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
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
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
        if (rank != null) {
            RankBadge(rank, Modifier.align(Alignment.TopStart).padding(12.dp), onCover = true)
        }
        if (saved) {
            SaveIconButton(
                saved = true,
                onClick = onToggleSave,
                onCover = true,
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            )
        }
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(
                series.title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            series.score?.let { score ->
                RatingRow(
                    score = score,
                    modifier = Modifier.padding(top = 5.dp),
                    color = Color.White,
                )
            }
        }
    }
}
