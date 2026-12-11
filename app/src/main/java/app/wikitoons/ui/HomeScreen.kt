package app.wikitoons.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind
import app.wikitoons.data.ReadingHistoryEntry

private val PosterShape = RoundedCornerShape(6.dp)

@Composable
internal fun HomeScreen(
    state: AppUiState,
    onOpen: (Series) -> Unit,
    onToggleSave: (Series) -> Unit,
    onStartReading: (Series) -> Unit,
    onContinue: (ReadingHistoryEntry) -> Unit,
    onSearch: () -> Unit,
    onCategory: (String) -> Unit,
    onRetry: () -> Unit,
) {
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val content = remember(state.home, state.library, state.reading.history) { homeContent(state) }
    var selectedGenre by rememberSaveable { mutableStateOf("Action") }
    val genres = remember(content.trending) {
        listOf("Action", "Romance", "Fantasy", "Comedy", "Sci-Fi", "Historical")
            .filter { genre -> content.trending.withGenre(genre).size >= 2 }
    }
    val activeGenre = selectedGenre.takeIf { it in genres } ?: genres.firstOrNull()
    val popular = activeGenre?.let { content.trending.withGenre(it).take(12) }.orEmpty()
        .ifEmpty { content.trending.take(12) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { BrandHeader(onSearch = onSearch) }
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
            item { SectionHeader("Continue reading") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(recent, key = { it.key }) { entry ->
                        ContinueReadingCard(entry = entry, onClick = { onContinue(entry) })
                    }
                }
            }
        }

        if (content.featured.isNotEmpty()) {
            item { SectionHeader("Featured") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(content.featured.size, key = { "featured-${content.featured[it].id}" }) { index ->
                        val series = content.featured[index]
                        FeaturedCard(
                            series = series,
                            saved = state.isSaved(series),
                            starting = state.startingReadingId == series.id,
                            onToggleSave = { onToggleSave(series) },
                            onStartReading = { onStartReading(series) },
                            onOpen = { onOpen(series) },
                            modifier = Modifier.fillParentMaxWidth(0.94f).height(348.dp),
                        )
                    }
                }
            }
        }

        if (content.spotlight.isNotEmpty()) {
            item { SectionHeader("Spotlight") }
            item { HomeSeriesRail(content.spotlight, state, onOpen, onToggleSave, "spotlight") }
        }

        if (content.trending.isNotEmpty()) {
            item { SectionHeader("Popular by genre", onClick = { activeGenre?.let(onCategory) }) }
            if (genres.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(genres) { genre ->
                            FilterPill(genre, selected = genre == activeGenre, onClick = { selectedGenre = genre })
                        }
                    }
                }
            }
            item { HomeSeriesRail(popular, state, onOpen, onToggleSave, "popular-$activeGenre", ranked = true) }
        }

        if (content.personal.isNotEmpty()) {
            item { SectionHeader("Picked for you") }
            item { HomeSeriesRail(content.personal, state, onOpen, onToggleSave, "personal") }
        }

        if (content.fresh.isNotEmpty()) {
            item { SectionHeader("New & noteworthy") }
            item { HomeSeriesRail(content.fresh, state, onOpen, onToggleSave, "fresh") }
        }

        if (content.manhua.isNotEmpty()) {
            item { SectionHeader("Manhua") }
            item { HomeSeriesRail(content.manhua, state, onOpen, onToggleSave, "manhua") }
        }

        if (content.explore.isNotEmpty()) {
            item { SectionHeader("Explore") }
            items(content.explore.chunked(3), key = { row -> "explore-${row.first().id}" }) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(items.size, key = { "$key-${items[it].id}" }) { index ->
            val series = items[index]
            if (ranked) {
                RankedPosterCard(series, index + 1, { onOpen(series) }, Modifier.width(126.dp))
            } else {
                SeriesCard(
                    series = series,
                    saved = state.isSaved(series),
                    onOpen = { onOpen(series) },
                    onToggleSave = { onToggleSave(series) },
                    modifier = Modifier.width(126.dp),
                )
            }
        }
    }
}

@Composable
private fun RankedPosterCard(series: Series, rank: Int, onOpen: () -> Unit, modifier: Modifier) {
    Column(modifier = modifier.clip(PosterShape).clickable(onClick = onOpen)) {
        Box {
            ProviderCover(series, Modifier.fillMaxWidth().aspectRatio(0.72f).clip(PosterShape))
            Text(
                rank.toString(),
                modifier = Modifier.align(Alignment.BottomStart).offset(x = (-2).dp, y = 7.dp),
                color = Color.White,
                fontSize = 38.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        Text(
            series.title,
            modifier = Modifier.padding(start = 25.dp, top = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class HomeContent(
    val featured: List<Series>,
    val spotlight: List<Series>,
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
    val featured = byPopularity.take(4)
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
    val trending = byPopularity.take(36)
    val fresh = general.drop(40).take(12).ifEmpty { general.drop(12).take(12) }
    val manhua = general.filter { it.kind == SeriesKind.MANHUA }
        .sortedByDescending { it.score?.tenPoint ?: 0f }
        .take(12)
    val shown = buildSet {
        addAll(featured.map { it.id })
        addAll(spotlight.map { it.id })
        addAll(personal.map { it.id })
        addAll(fresh.map { it.id })
    }
    val explore = general.filterNot { it.id in shown }.take(24)
    return HomeContent(featured, spotlight, personal, trending, fresh, manhua, explore)
}

@Composable
private fun ContinueReadingCard(entry: ReadingHistoryEntry, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.width(258.dp).height(104.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onClick,
    ) {
        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ProviderCover(entry.series, Modifier.width(58.dp).height(88.dp).clip(PosterShape))
            Column(modifier = Modifier.padding(start = 11.dp).weight(1f)) {
                Text(entry.series.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    entry.chapter.displayLabel(),
                    modifier = Modifier.padding(top = 4.dp),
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
                }
            }
        }
    }
}

@Composable
private fun FeaturedCard(
    series: Series,
    saved: Boolean,
    starting: Boolean,
    onToggleSave: () -> Unit,
    onStartReading: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpen)) {
        ProviderCover(series, Modifier.fillMaxSize(), highResolution = true)
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.02f),
                    0.36f to Color.Black.copy(alpha = 0.08f),
                    0.72f to Color.Black.copy(alpha = 0.64f),
                    1f to Color.Black.copy(alpha = 0.94f),
                ),
            ),
        )
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(18.dp)) {
            Text(
                series.title,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val genres = series.genres.sorted().take(3)
            if (genres.isNotEmpty()) {
                Text(
                    genres.joinToString(", "),
                    modifier = Modifier.padding(top = 5.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onStartReading,
                    enabled = !starting,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                ) {
                    Text(if (starting) "Opening…" else "Start Reading", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onToggleSave,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.76f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                ) {
                    Icon(
                        if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.width(17.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (saved) "Saved" else "Save", maxLines = 1)
                }
            }
        }
    }
}
