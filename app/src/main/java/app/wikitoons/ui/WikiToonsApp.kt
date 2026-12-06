package app.wikitoons.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
                            onSearch = { viewModel.selectTab(AppTab.SEARCH) },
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
            .padding(start = 64.dp, end = 64.dp, bottom = 14.dp)
            .height(62.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 10.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppTab.entries.forEach { tab ->
                val isSelected = tab == selected
                Surface(
                    modifier = Modifier.size(44.dp).clip(CircleShape).clickable { onSelected(tab) },
                    shape = CircleShape,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    contentColor = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (tab) {
                                AppTab.HOME -> Icons.Rounded.Home
                                AppTab.SEARCH -> Icons.Rounded.Search
                                AppTab.LIBRARY -> if (isSelected) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder
                            },
                            contentDescription = tab.label,
                            modifier = Modifier.size(23.dp),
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
