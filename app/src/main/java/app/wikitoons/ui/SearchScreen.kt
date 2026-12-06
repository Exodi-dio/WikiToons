package app.wikitoons.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wikitoons.core.model.Series

private val searchCategories = listOf("Action", "Romance", "Fantasy", "Comedy", "Drama", "Thriller", "Sci-fi", "Slice of life")

@Composable
internal fun SearchScreen(
    state: AppUiState,
    onQueryChange: (String) -> Unit,
    onOpen: (Series) -> Unit,
    onToggleSave: (Series) -> Unit,
    onToggleAdult: () -> Unit,
    onRetryHome: () -> Unit,
) {
    var selectedGenre by rememberSaveable { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current
    val query = state.query.trim()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item { BrandHeader(state.adultMode, onToggleAdult = onToggleAdult) }
        item {
            ScreenHeading(
                title = "Search",
                subtitle = if (state.adultMode) "Search the 18+ catalog." else "Titles, genres, and your next favorite series.",
            )
        }
        item {
            OutlinedTextField(
                value = state.query,
                onValueChange = {
                    if (it.isNotBlank()) selectedGenre = null
                    onQueryChange(it)
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        if (state.adultMode) "Search 18+ titles" else "Search titles or keywords",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                trailingIcon = {
                    when {
                        state.searchLoading -> CircularProgressIndicator(modifier = Modifier.size(21.dp), strokeWidth = 2.dp)
                        state.query.isNotEmpty() -> IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                textStyle = MaterialTheme.typography.bodyLarge,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            )
        }

        if (query.isNotEmpty()) {
            if (state.searchLoading && state.searchResults.isNotEmpty()) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(CircleShape)) }
            }
            if (query.length == 1) {
                item { EmptyState("One more letter", "Keep typing to search the catalog.") }
            } else {
                if (state.searchError != null) {
                    item { ErrorCard(state.searchError, onRetry = { onQueryChange(state.query) }) }
                }
                if (state.searchLoading && state.searchResults.isEmpty() && state.searchError == null) {
                    item { LoadingState("Searching the catalog…") }
                }
                if (state.searchResults.isNotEmpty()) {
                    item {
                        SectionHeader(
                            "Search results",
                            trailing = "${state.searchResults.size} titles",
                        )
                    }
                    items(state.searchResults, key = { it.id }) { series ->
                        SearchResultCard(
                            series = series,
                            saved = state.isSaved(series.id),
                            onOpen = { onOpen(series) },
                            onToggleSave = { onToggleSave(series) },
                        )
                    }
                }
                if (!state.searchLoading && state.searchResults.isEmpty() && state.searchError == null) {
                    item {
                        EmptyState(
                            title = "No titles found",
                            subtitle = "Try a shorter title or a different keyword.",
                        )
                    }
                }
            }
        } else if (selectedGenre != null) {
            val categoryResults = state.home.withGenre(selectedGenre)
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionHeader(selectedGenre.orEmpty(), modifier = Modifier.weight(1f))
                    FilterPill("Clear", selected = true) { selectedGenre = null }
                }
            }
            if (categoryResults.isEmpty() && !state.homeLoading) {
                item {
                    EmptyState(
                        title = "No ${selectedGenre.orEmpty()} titles yet",
                        subtitle = "Try another category or search by title.",
                        actionLabel = "Browse all categories",
                        onAction = { selectedGenre = null },
                    )
                }
            }
            items(categoryResults, key = { it.id }) { series ->
                SearchResultCard(
                    series = series,
                    saved = state.isSaved(series.id),
                    onOpen = { onOpen(series) },
                    onToggleSave = { onToggleSave(series) },
                )
            }
        } else {
            if (state.homeLoading && state.home.isEmpty()) {
                item { LoadingState("Loading discovery…") }
            }
            if (state.homeError != null && state.home.isEmpty()) {
                item { ErrorCard(state.homeError, onRetryHome) }
            }
            if (state.home.isNotEmpty()) {
                item {
                    SectionHeader(
                        if (state.adultMode) "18+ discovery" else "What everyone’s searching",
                    )
                }
                items(state.home.take(6).chunked(3)) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                        row.forEach { series ->
                            SeriesCard(
                                series = series,
                                saved = state.isSaved(series.id),
                                onOpen = { onOpen(series) },
                                onToggleSave = { onToggleSave(series) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
                item { SectionHeader("Browse categories") }
                items(searchCategories.chunked(2)) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { genre ->
                            CategoryCard(
                                genre = genre,
                                sample = state.home.withGenre(genre).firstOrNull(),
                                count = state.home.withGenre(genre).size,
                                onClick = { selectedGenre = genre },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(4.dp)) }
    }
}

@Composable
private fun CategoryCard(
    genre: String,
    sample: Series?,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(82.dp).clip(RoundedCornerShape(24.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.padding(start = 15.dp).weight(1f)) {
                Text(
                    genre,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (count == 0) "Explore" else "$count ${if (count == 1) "title" else "titles"}",
                    modifier = Modifier.padding(top = 3.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (sample != null) {
                ProviderCover(
                    sample,
                    Modifier.padding(6.dp).width(60.dp).height(70.dp).clip(RoundedCornerShape(18.dp)),
                )
            }
        }
    }
}
