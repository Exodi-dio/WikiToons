package app.wikitoons.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
                onToggleSave = viewModel::toggleSaved,
                onEnriched = viewModel::updateSavedCopy,
                onBack = viewModel::closeSeries,
            )
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    AppBottomBar(
                        selected = state.selectedTab,
                        onSelected = viewModel::selectTab,
                    )
                },
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    when (state.selectedTab) {
                        AppTab.HOME -> HomeScreen(
                            state = state,
                            onOpen = viewModel::openSeries,
                            onToggleSave = viewModel::toggleSaved,
                            onToggleAdult = viewModel::toggleAdultMode,
                            onSearch = { viewModel.selectTab(AppTab.SEARCH) },
                            onRetry = viewModel::refreshHome,
                        )
                        AppTab.SEARCH -> SearchScreen(
                            state = state,
                            onQueryChange = viewModel::updateQuery,
                            onOpen = viewModel::openSeries,
                            onToggleSave = viewModel::toggleSaved,
                            onToggleAdult = viewModel::toggleAdultMode,
                            onRetryHome = viewModel::refreshHome,
                        )
                        AppTab.LIBRARY -> LibraryScreen(
                            state = state,
                            onOpen = viewModel::openSeries,
                            onToggleSave = viewModel::toggleSaved,
                            onToggleAdult = viewModel::toggleAdultMode,
                            onExplore = { viewModel.selectTab(AppTab.HOME) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppBottomBar(
    selected: AppTab,
    onSelected: (AppTab) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 30.dp, end = 30.dp, bottom = 14.dp)
            .height(64.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 16.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppTab.entries.forEach { tab ->
                val isSelected = tab == selected
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .clickable { onSelected(tab) }
                        .alpha(if (isSelected) 1f else 0.62f),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when (tab) {
                            AppTab.HOME -> Icons.Outlined.Home
                            AppTab.SEARCH -> Icons.Outlined.Search
                            AppTab.LIBRARY -> if (isSelected) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder
                        },
                        contentDescription = tab.label,
                        modifier = Modifier.size(25.dp),
                    )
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
