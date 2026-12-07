package app.wikitoons.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind

@Composable
internal fun DiscoverScreen(
    category: String,
    state: AppUiState,
    onOpen: (Series) -> Unit,
    onToggleSave: (Series) -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val listState = rememberSaveable(category, saver = LazyListState.Saver) { LazyListState() }
    val adult = WikiToonsViewModel.isAdultCategory(category)
    val genre = category.substringAfter(':', "")
    val titles = when {
        adult && genre == "Manhwa" -> state.adultCatalog.filter { it.kind == SeriesKind.MANHWA }
        adult && genre == "Manhua" -> state.adultCatalog.filter { it.kind == SeriesKind.MANHUA }
        adult && genre == "Manga" -> state.adultCatalog.filter { it.kind == SeriesKind.MANGA }
        adult && genre.isNotEmpty() -> state.adultCatalog.withGenre(genre)
        adult -> state.adultCatalog
        category == "Manga" -> state.home.filter { it.kind == SeriesKind.MANGA }
        category == "Manhwa" -> state.home.filter { it.kind == SeriesKind.MANHWA }
        category == "Manhua" -> state.home.filter { it.kind == SeriesKind.MANHUA }
        else -> state.home.withGenre(category).filterNot { it.kind == SeriesKind.MANGA }
    }
    val loading = if (adult) state.adultLoading else state.homeLoading
    val error = if (adult) state.adultError else state.homeError
    val savedIds = state.library.mapTo(HashSet()) { it.id }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { ScreenHeader(if (genre.isEmpty()) category else "$genre · Adult", onBack = onBack) }
        if (loading && titles.isEmpty()) {
            item { LoadingState("") }
        }
        if (error != null && titles.isEmpty()) {
            item { ErrorCard(error, onRetry) }
        }
        if (!loading && error == null && titles.isEmpty()) {
            item { EmptyState("No titles") }
        }
        items(titles.chunked(3), key = { row -> row.first().id }) { row ->
            TitleGridRow(
                row = row,
                columns = 3,
                savedIds = savedIds,
                onOpen = onOpen,
                onToggleSave = onToggleSave,
            )
        }
    }
}
