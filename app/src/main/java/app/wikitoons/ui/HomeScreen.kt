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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.Series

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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            BrandHeader(state.adultMode, onToggleAdult = onToggleAdult, onSearch = onSearch)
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
        if (feed.isNotEmpty()) {
            item {
                SectionHeader(if (state.adultMode) "18+ spotlight" else "Most popular")
            }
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

        val recent = feed.drop(5).take(8)
        if (recent.isNotEmpty()) {
            item {
                SectionHeader(
                    title = if (state.adultMode) "New 18+" else "Recent releases",
                    trailing = "See more",
                    onClick = onSearch,
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recent, key = { "recent-${it.id}" }) { series ->
                        SeriesCard(
                            series = series,
                            saved = state.isSaved(series.id),
                            onOpen = { onOpen(series) },
                            onToggleSave = { onToggleSave(series) },
                            modifier = Modifier.width(126.dp),
                        )
                    }
                }
            }
        }

        val more = if (state.library.isEmpty()) {
            feed.drop(13).take(8)
        } else {
            recommendedForYou(feed, state.library).take(8)
        }
        if (more.isNotEmpty()) {
            item {
                SectionHeader(
                    title = when {
                        state.adultMode -> "More 18+"
                        state.library.isEmpty() -> "New & noteworthy"
                        else -> "Picked for you"
                    },
                    trailing = "See more",
                    onClick = onSearch,
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(more, key = { "more-${it.id}" }) { series ->
                        SeriesCard(
                            series = series,
                            saved = state.isSaved(series.id),
                            onOpen = { onOpen(series) },
                            onToggleSave = { onToggleSave(series) },
                            modifier = Modifier.width(126.dp),
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(6.dp)) }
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
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(17.dp)) {
            Text(
                series.title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(modifier = Modifier.padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    series.compactMetadata(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.86f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
