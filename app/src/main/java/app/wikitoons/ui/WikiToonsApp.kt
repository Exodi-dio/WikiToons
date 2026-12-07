package app.wikitoons.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.wikitoons.WikiToonsApplication
import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.Series
import kotlin.math.roundToInt

private sealed interface AppRoute {
    data class Main(val tab: AppTab) : AppRoute
    data class Discover(val category: String) : AppRoute
    data class Title(val series: Series) : AppRoute
}

@Composable
internal fun WikiToonsApp(
    app: WikiToonsApplication,
    viewModel: WikiToonsViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showExitConfirmation by rememberSaveable { mutableStateOf(false) }
    val routeStateHolder = rememberSaveableStateHolder()
    val selectedSeries = state.selectedSeries
    val selectedCategory = state.selectedCategory
    val route: AppRoute = when {
        selectedSeries != null -> AppRoute.Title(selectedSeries)
        selectedCategory != null -> AppRoute.Discover(selectedCategory)
        else -> AppRoute.Main(state.selectedTab)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = route,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 14 }) togetherWith
                        (fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { -it / 18 })
                },
                label = "destination",
            ) { destination ->
                routeStateHolder.SaveableStateProvider(destination.stateKey) {
                    when (destination) {
                    is AppRoute.Title -> TitleScreen(
                        app = app,
                        original = destination.series,
                        saved = state.isSaved(destination.series.id),
                        suggestions = suggestionsFor(
                            if (destination.series.contentRating == ContentRating.ADULT) state.adultCatalog else state.home,
                            destination.series,
                        ),
                        savedSuggestionIds = state.library.mapTo(HashSet()) { it.id },
                        onToggleSave = viewModel::toggleSaved,
                        onOpenSuggestion = viewModel::openSeries,
                        onGenreClick = viewModel::openGenre,
                        onEnriched = viewModel::updateSavedCopy,
                        onBack = viewModel::closeSeries,
                    )
                    is AppRoute.Discover -> DiscoverScreen(
                        category = destination.category,
                        state = state,
                        onOpen = viewModel::openSeries,
                        onToggleSave = viewModel::toggleSaved,
                        onBack = viewModel::clearCategory,
                        onRetry = {
                            if (WikiToonsViewModel.isAdultCategory(destination.category)) {
                                viewModel.loadAdultCatalog(force = true)
                            } else {
                                viewModel.refreshHome()
                            }
                        },
                    )
                    is AppRoute.Main -> MainTabScreen(
                        tab = destination.tab,
                        state = state,
                        viewModel = viewModel,
                    )
                    }
                }
            }

            if (route is AppRoute.Main) {
                BackHandler(enabled = !showExitConfirmation) {
                    if (route.tab == AppTab.HOME) {
                        showExitConfirmation = true
                    } else {
                        viewModel.selectTab(AppTab.HOME)
                    }
                }
                AppBottomBar(
                    selected = route.tab,
                    onSelected = viewModel::selectTab,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }

    UpdateDialogs(
        state = state,
        onDismiss = viewModel::dismissUpdate,
        onUpdate = viewModel::downloadUpdate,
        onDismissMessage = viewModel::dismissUpdateMessage,
    )

    if (showExitConfirmation) {
        val activity = LocalContext.current as? Activity
        AlertDialog(
            onDismissRequest = { showExitConfirmation = false },
            title = { Text("Exit WikiToons?") },
            text = { Text("Your library will be here when you return.") },
            confirmButton = {
                TextButton(onClick = { activity?.finish() }) { Text("Exit") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmation = false }) { Text("Stay") }
            },
        )
    }
}

@Composable
private fun MainTabScreen(
    tab: AppTab,
    state: AppUiState,
    viewModel: WikiToonsViewModel,
) {
    when (tab) {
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
            onColumnsChange = viewModel::setLibraryColumns,
            onExplore = { viewModel.selectTab(AppTab.HOME) },
        )
        AppTab.SETTINGS -> SettingsScreen(
            state = state,
            onAdultVisibilityChange = viewModel::setAdultCategoryVisible,
            onCheckUpdates = { viewModel.checkForUpdates(manual = true) },
        )
    }
}

@Composable
private fun UpdateDialogs(
    state: AppUiState,
    onDismiss: () -> Unit,
    onUpdate: () -> Unit,
    onDismissMessage: () -> Unit,
) {
    val update = state.availableUpdate
    val progress = state.updateDownloadProgress
    if (update != null) {
        AlertDialog(
            onDismissRequest = { if (progress == null) onDismiss() },
            title = { Text("Update available") },
            text = {
                Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    Text(update.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        update.notes,
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    state.updateMessage?.let {
                        Text(
                            it,
                            modifier = Modifier.padding(top = 10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (progress != null) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 16.dp))
                        Text(
                            "${(progress * 100).roundToInt()}%",
                            modifier = Modifier.padding(top = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onUpdate, enabled = progress == null) {
                    Text(if (progress == null) "Update" else "Downloading…")
                }
            },
            dismissButton = {
                if (progress == null) TextButton(onClick = onDismiss) { Text("Later") }
            },
        )
    } else if (state.updateMessage != null) {
        AlertDialog(
            onDismissRequest = onDismissMessage,
            title = { Text("Updates") },
            text = { Text(state.updateMessage.orEmpty()) },
            confirmButton = { TextButton(onClick = onDismissMessage) { Text("OK") } },
        )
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
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val segmentWidth = maxWidth / AppTab.entries.size
            val segmentWidthPx = with(LocalDensity.current) { segmentWidth.toPx() }
            val selection by animateFloatAsState(
                targetValue = selected.ordinal.toFloat(),
                animationSpec = tween(260),
                label = "dock selection",
            )
            Surface(
                modifier = Modifier
                    .offset { IntOffset((segmentWidthPx * selection).roundToInt(), 0) }
                    .width(segmentWidth)
                    .height(66.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
            ) {}
            Row(modifier = Modifier.fillMaxSize()) {
                AppTab.entries.forEach { tab ->
                    val isSelected = tab == selected
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) Color(0xFF171717) else Color(0xFFA3A3A3),
                        label = "dock content",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(66.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelected(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = when (tab) {
                                AppTab.HOME -> Icons.Outlined.Home
                                AppTab.SEARCH -> Icons.Outlined.Search
                                AppTab.LIBRARY -> if (isSelected) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder
                                AppTab.SETTINGS -> Icons.Rounded.Settings
                            },
                            contentDescription = tab.label,
                            modifier = Modifier.size(23.dp),
                            tint = contentColor,
                        )
                        Text(
                            tab.label,
                            modifier = Modifier.padding(top = 2.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = contentColor,
                        )
                    }
                }
            }
        }
    }
}

private val AppRoute.stateKey: String
    get() = when (this) {
        is AppRoute.Main -> "main:${tab.name}"
        is AppRoute.Discover -> "discover:$category"
        is AppRoute.Title -> "title:${series.id}"
    }

private val AppTab.label: String
    get() = when (this) {
        AppTab.HOME -> "Home"
        AppTab.SEARCH -> "Search"
        AppTab.LIBRARY -> "Library"
        AppTab.SETTINGS -> "Settings"
    }
