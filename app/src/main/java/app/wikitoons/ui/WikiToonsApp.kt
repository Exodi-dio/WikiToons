package app.wikitoons.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.wikitoons.WikiToonsApplication

@Composable
internal fun WikiToonsApp(
    app: WikiToonsApplication,
    viewModel: WikiToonsViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val selected = state.selectedSeries
        if (selected != null) {
            TitleScreen(
                app = app,
                original = selected,
                saved = state.isSaved(selected.id),
                suggestions = suggestionsFor(state.home, selected),
                savedSuggestionIds = state.library.mapTo(HashSet()) { it.id },
                onToggleSave = viewModel::toggleSaved,
                onOpenSuggestion = viewModel::openSeries,
                onGenreClick = viewModel::openGenre,
                onEnriched = viewModel::updateSavedCopy,
                onBack = viewModel::closeSeries,
            )
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                when (state.selectedTab) {
                    AppTab.HOME -> HomeScreen(
                        state = state,
                        onOpen = viewModel::openSeries,
                        onToggleSave = viewModel::toggleSaved,
                        onSearch = { viewModel.selectTab(AppTab.SEARCH) },
                        onRetry = viewModel::refreshHome,
                    )
                    AppTab.SEARCH -> SearchScreen(
                        state = state,
                        onQueryChange = viewModel::updateQuery,
                        onOpen = viewModel::openSeries,
                        onToggleSave = viewModel::toggleSaved,
                        onSelectCategory = viewModel::selectCategory,
                        onRetryHome = viewModel::refreshHome,
                    )
                    AppTab.LIBRARY -> LibraryScreen(
                        state = state,
                        onOpen = viewModel::openSeries,
                        onToggleSave = viewModel::toggleSaved,
                        onExplore = { viewModel.selectTab(AppTab.HOME) },
                    )
                }
                AppBottomBar(
                    selected = state.selectedTab,
                    onSelected = viewModel::selectTab,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}

@Composable
private fun AppBottomBar(
    selected: AppTab,
    onSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 18.dp, end = 18.dp, bottom = 14.dp)
            .height(78.dp),
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF1B1B1B),
        shadowElevation = 20.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppTab.entries.forEach { tab ->
                val isSelected = tab == selected
                val shape = RoundedCornerShape(20.dp)
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(66.dp)
                        .clip(shape)
                        .clickable { onSelected(tab) },
                    shape = shape,
                    color = if (isSelected) Color.White else Color.Transparent,
                    contentColor = if (isSelected) Color(0xFF171717) else Color(0xFFA3A3A3),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = when (tab) {
                                AppTab.HOME -> Icons.Outlined.Home
                                AppTab.SEARCH -> Icons.Outlined.Search
                                AppTab.LIBRARY -> if (isSelected) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder
                            },
                            contentDescription = tab.label,
                            modifier = Modifier.size(23.dp),
                        )
                        Text(
                            tab.label,
                            modifier = Modifier.padding(top = 2.dp),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

private val AppTab.label: String
    get() = when (this) {
        AppTab.HOME -> "Home"
        AppTab.SEARCH -> "Search"
        AppTab.LIBRARY -> "Library"
    }
