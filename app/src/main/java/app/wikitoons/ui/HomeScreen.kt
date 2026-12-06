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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.Series

private val homeGenres = listOf("Action", "Romance", "Fantasy", "Drama", "Comedy", "Thriller")
private val collections = listOf(
    Triple("Action rush", "Big fights. Bigger stakes.", "Action"),
    Triple("Love stories", "Slow burns and soft landings.", "Romance"),
    Triple("Other worlds", "Get lost somewhere new.", "Fantasy"),
)

@Composable
internal fun HomeScreen(
    state: AppUiState,
    onOpen: (Series) -> Unit,
    onToggleSave: (Series) -> Unit,
    onToggleAdult: () -> Unit,
    onRetry: () -> Unit,
) {
    var selectedGenre by rememberSaveable { mutableStateOf<String?>(null) }
    val feed = state.home.withGenre(selectedGenre)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            BrandHeader(state.adultMode, onToggleAdult = onToggleAdult)
        }
        item {
            ScreenHeading(
                title = if (state.adultMode) "After dark" else "Find your next obsession",
                subtitle = if (state.adultMode) {
                    "A separate 18+ catalog, kept out of general discovery."
                } else {
                    "Fresh stories, hidden gems, and something for every mood."
                },
            )
        }
        if (state.homeLoading && state.home.isNotEmpty()) {
            item {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(CircleShape))
            }
        }
        if (state.homeError != null && state.home.isEmpty()) {
            item { ErrorCard(state.homeError, onRetry) }
        }
        if (state.homeLoading && state.home.isEmpty()) {
            item { LoadingState("Curating your reading list…") }
        }
        if (state.home.isNotEmpty()) {
            item {
                SectionHeader(
                    when {
                        state.adultMode -> "18+ series by category"
                        selectedGenre == null -> "Popular series by category"
                        else -> "Browse by category"
                    },
                )
                LazyRow(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item { FilterPill("All", selectedGenre == null) { selectedGenre = null } }
                    items(homeGenres) { genre ->
                        FilterPill(genre, selectedGenre == genre) { selectedGenre = genre }
                    }
                }
            }
        }
        if (feed.isEmpty() && !state.homeLoading && state.home.isNotEmpty()) {
            item {
                EmptyState(
                    title = "Nothing in this mood yet",
                    subtitle = "Try another category for more titles.",
                    actionLabel = "Show all",
                    onAction = { selectedGenre = null },
                )
            }
        }
        feed.firstOrNull()?.let { featured ->
            item {
                FeaturedCard(
                    series = featured,
                    saved = state.isSaved(featured.id),
                    onOpen = { onOpen(featured) },
                    onToggleSave = { onToggleSave(featured) },
                )
            }
        }
        val popular = feed.drop(1).take(6)
        if (popular.isNotEmpty()) {
            item {
                SectionHeader(if (state.adultMode) "18+ picks" else "Popular now")
                LazyRow(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                ) {
                    itemsIndexed(popular, key = { _, series -> "popular-${series.id}" }) { index, series ->
                        SeriesCard(
                            series = series,
                            saved = state.isSaved(series.id),
                            onOpen = { onOpen(series) },
                            onToggleSave = { onToggleSave(series) },
                            modifier = Modifier.width(148.dp),
                            rank = if (state.adultMode) null else index + 1,
                            showSave = true,
                        )
                    }
                }
            }
        }
        item {
            SectionHeader("Featured collections")
            LazyRow(
                modifier = Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(collections) { index, collection ->
                    CollectionCard(
                        index = index + 1,
                        title = collection.first,
                        subtitle = collection.second,
                        selected = selectedGenre == collection.third,
                        onClick = { selectedGenre = collection.third },
                    )
                }
            }
        }
        val fresh = feed.drop(7).take(6)
        if (fresh.isNotEmpty()) {
            item {
                SectionHeader("New & noteworthy")
                LazyRow(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                ) {
                    items(fresh, key = { "fresh-${it.id}" }) { series ->
                        SeriesCard(
                            series = series,
                            saved = state.isSaved(series.id),
                            onOpen = { onOpen(series) },
                            onToggleSave = { onToggleSave(series) },
                            modifier = Modifier.width(148.dp),
                            showSave = true,
                        )
                    }
                }
            }
        }
        val recommended = recommendedForYou(feed, state.library).drop(1).take(6)
        if (recommended.isNotEmpty()) {
            item {
                SectionHeader(if (state.library.isEmpty()) "More stories to discover" else "Picked for your shelf")
                LazyRow(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                ) {
                    items(recommended, key = { "recommended-${it.id}" }) { series ->
                        SeriesCard(
                            series = series,
                            saved = state.isSaved(series.id),
                            onOpen = { onOpen(series) },
                            onToggleSave = { onToggleSave(series) },
                            modifier = Modifier.width(148.dp),
                            showSave = true,
                        )
                    }
                }
            }
        }
        val explore = feed.drop(13).take(6)
        if (explore.isNotEmpty()) {
            item { SectionHeader(if (state.adultMode) "Explore 18+" else "Keep exploring") }
            items(explore.chunked(2)) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                    row.forEach { series ->
                        SeriesCard(
                            series = series,
                            saved = state.isSaved(series.id),
                            onOpen = { onOpen(series) },
                            onToggleSave = { onToggleSave(series) },
                            modifier = Modifier.weight(1f),
                            showSave = true,
                        )
                    }
                    if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        item { Spacer(modifier = Modifier.height(4.dp)) }
    }
}

@Composable
private fun FeaturedCard(
    series: Series,
    saved: Boolean,
    onOpen: () -> Unit,
    onToggleSave: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(330.dp)
            .clip(RoundedCornerShape(30.dp))
            .clickable(onClick = onOpen),
    ) {
        ProviderCover(series, Modifier.fillMaxSize())
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.04f),
                    0.42f to Color.Black.copy(alpha = 0.12f),
                    1f to Color.Black.copy(alpha = 0.92f),
                ),
            ),
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(22.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.18f),
                contentColor = Color.White,
            ) {
                Text(
                    if (series.contentRating == ContentRating.ADULT) "18+ SPOTLIGHT" else "SPOTLIGHT",
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Text(
                series.title,
                modifier = Modifier.padding(top = 10.dp),
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(
                    series.genres.take(2).joinToString(" · ").ifEmpty { null },
                    series.year?.toString(),
                    series.score?.let { "★ %.1f".format(it.tenPoint) },
                ).joinToString("  ·  "),
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(modifier = Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onOpen,
                    modifier = Modifier.height(44.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                ) {
                    Text("View title", style = MaterialTheme.typography.labelLarge)
                }
                SaveIconButton(
                    saved = saved,
                    onClick = onToggleSave,
                    onCover = true,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun CollectionCard(
    index: Int,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.width(184.dp).height(112.dp).clip(RoundedCornerShape(26.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(26.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "%02d".format(index),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            )
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
