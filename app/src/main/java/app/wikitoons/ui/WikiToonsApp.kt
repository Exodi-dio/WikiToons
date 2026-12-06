package app.wikitoons.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            .height(76.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
    ) {
        NavigationBar(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            AppTab.entries.forEach { tab ->
                val isSelected = tab == selected
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onSelected(tab) },
                    icon = {
                        androidx.compose.material3.Icon(
                            when (tab) {
                                AppTab.HOME -> Icons.Rounded.Home
                                AppTab.SEARCH -> Icons.Rounded.Search
                                AppTab.LIBRARY -> Icons.Rounded.LibraryBooks
                            },
                            contentDescription = tab.label,
                        )
                    },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = MaterialTheme.colorScheme.primary,
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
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
