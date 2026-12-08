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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.wikitoons.WikiToonsApplication
import app.wikitoons.data.DownloadItem
import app.wikitoons.data.ReadingPosition
import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.Series
import kotlin.math.roundToInt

private sealed interface AppRoute {
    data class Main(val tab: AppTab) : AppRoute
    data class Discover(val category: String) : AppRoute
    data class SettingsPage(val section: SettingsSection) : AppRoute
    data class Title(val series: Series) : AppRoute
    data class Reader(val request: ReaderRequest) : AppRoute
}

@Composable
internal fun WikiToonsApp(
    app: WikiToonsApplication,
    viewModel: WikiToonsViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val downloadTasks by app.downloads.tasks.collectAsStateWithLifecycle()
    var showExitConfirmation by rememberSaveable { mutableStateOf(false) }
    val routeStateHolder = rememberSaveableStateHolder()
    val selectedSeries = state.selectedSeries
    val selectedCategory = state.selectedCategory
    val selectedSettingsSection = state.selectedSettingsSection
    val readerRequest = state.readerRequest
    val route: AppRoute = when {
        readerRequest != null -> AppRoute.Reader(readerRequest)
        selectedSeries != null -> AppRoute.Title(selectedSeries)
        selectedCategory != null -> AppRoute.Discover(selectedCategory)
        selectedSettingsSection != null -> AppRoute.SettingsPage(selectedSettingsSection)
        else -> AppRoute.Main(state.selectedTab)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = route,
                transitionSpec = {
                    val lightweight = initialState is AppRoute.Title || targetState is AppRoute.Title ||
                        initialState is AppRoute.Reader || targetState is AppRoute.Reader
                    if (initialState is AppRoute.Main && targetState is AppRoute.Main) {
                        fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                    } else if (lightweight) {
                        fadeIn(tween(90)) togetherWith fadeOut(tween(70))
                    } else {
                        val direction = navigationDirection(initialState, targetState)
                        (fadeIn(tween(200)) + slideInHorizontally(tween(200)) { direction * it / 4 }) togetherWith
                            (fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { -direction * it / 5 })
                    }
                },
                label = "destination",
            ) { destination ->
                routeStateHolder.SaveableStateProvider(destination.stateKey) {
                    when (destination) {
                    is AppRoute.Reader -> ReaderScreen(
                        app = app,
                        request = destination.request,
                        settings = state.readerSettings,
                        position = state.reading.positions[destination.request.series.id],
                        onPosition = { chapter, page, count ->
                            viewModel.saveReadingPosition(destination.request.series, chapter, page, count)
                        },
                        onSettingsChange = viewModel::updateReaderSettings,
                        onBack = viewModel::closeReader,
                    )
                    is AppRoute.Title -> TitleScreen(
                        app = app,
                        original = destination.series,
                        saved = state.isSaved(destination.series),
                        suggestions = suggestionsFor(
                            if (destination.series.contentRating == ContentRating.ADULT) state.adultCatalog else state.home,
                            destination.series,
                        ),
                        isSuggestionSaved = state::isSaved,
                        readChapterKeys = state.reading.readChapters[destination.series.id].orEmpty(),
                        bookmarkedChapterKeys = state.reading.bookmarks[destination.series.id].orEmpty(),
                        readingPosition = state.reading.positions[destination.series.id],
                        chapterPositions = state.reading.history.filter { it.series.id == destination.series.id }
                            .associate {
                                it.chapter.readingKey to ReadingPosition(
                                    it.chapter.readingKey,
                                    it.page,
                                    it.pageCount,
                                )
                            },
                        onToggleSave = viewModel::toggleSaved,
                        onOpenSuggestion = viewModel::openSeries,
                        onOpenChapter = { chapters, chapter ->
                            viewModel.openReader(destination.series, chapters, chapter)
                        },
                        onChapterRead = { chapter, read ->
                            viewModel.setChapterRead(destination.series, chapter, read)
                        },
                        onChapterBookmark = { chapter, bookmarked ->
                            viewModel.setChapterBookmark(destination.series, chapter, bookmarked)
                        },
                        onChaptersRead = { chapters, read ->
                            viewModel.setChaptersRead(destination.series, chapters, read)
                        },
                        onChaptersBookmark = { chapters, bookmarked ->
                            viewModel.setChaptersBookmark(destination.series, chapters, bookmarked)
                        },
                        onMarkPreviousRead = { chapters, chapter ->
                            viewModel.markPreviousRead(destination.series, chapters, chapter)
                        },
                        onDownloadsChanged = viewModel::refreshDownloadedSeries,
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
                    is AppRoute.SettingsPage -> SettingsSectionScreen(
                        section = destination.section,
                        state = state,
                        onAdultVisibilityChange = viewModel::setAdultCategoryVisible,
                        onColumnsChange = viewModel::setLibraryColumns,
                        onThemeModeChange = viewModel::setThemeMode,
                        onReaderSettingsChange = viewModel::updateReaderSettings,
                        onCheckUpdates = { viewModel.checkForUpdates(manual = true) },
                        onOpenSection = viewModel::openSettingsSection,
                        onBack = viewModel::closeSettingsSection,
                    )
                    is AppRoute.Main -> MainTabScreen(
                        tab = destination.tab,
                        app = app,
                        state = state,
                        viewModel = viewModel,
                        downloadTasks = downloadTasks,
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
        AppFloatingDialog(onDismiss = { showExitConfirmation = false }) {
            Text("Exit WikiToons?", style = MaterialTheme.typography.titleLarge)
            Text(
                "Your library will be here when you return.",
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DialogActionButton(
                title = "Stay",
                emphasized = true,
                onClick = { showExitConfirmation = false },
                modifier = Modifier.padding(top = 16.dp),
            )
            DialogActionButton(
                title = "Exit",
                onClick = { activity?.finish() },
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun MainTabScreen(
    app: WikiToonsApplication,
    tab: AppTab,
    state: AppUiState,
    viewModel: WikiToonsViewModel,
    downloadTasks: List<DownloadItem>,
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
            onSubmitSearch = viewModel::submitSearch,
            onSelectQuery = viewModel::selectSearchQuery,
            onRemoveHistory = viewModel::removeSearchHistory,
            onRetryHome = viewModel::refreshHome,
        )
        AppTab.UPDATES -> UpdatesScreen(
            state = state,
            onOpen = viewModel::openSeries,
            onToggleRead = { update ->
                val read = update.chapter.readingKey in state.reading.readChapters[update.series.id].orEmpty()
                viewModel.setChapterRead(update.series, update.chapter, !read)
            },
            onRefresh = viewModel::refreshChapterUpdates,
            onContinue = { entry ->
                viewModel.openReader(entry.series, listOf(entry.chapter), entry.chapter, entry.page)
            },
            onDeleteHistory = viewModel::deleteHistory,
            downloadTasks = downloadTasks,
            onOpenTitle = viewModel::openSeries,
            onPause = app.downloads::pause,
            onResume = app.downloads::resume,
            onCancel = app.downloads::cancel,
            onCancelChapter = app.downloads::cancelChapter,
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
            onOpenSection = viewModel::openSettingsSection,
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
        AppFloatingDialog(onDismiss = { if (progress == null) onDismiss() }) {
            Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                Text("Update available", style = MaterialTheme.typography.titleLarge)
                Text(update.title, modifier = Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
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
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                    )
                    Text(
                        "${(progress * 100).roundToInt()}%",
                        modifier = Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            DialogActionButton(
                title = if (progress == null) "Update" else "Downloading…",
                emphasized = true,
                onClick = { if (progress == null) onUpdate() },
                modifier = Modifier.padding(top = 14.dp),
            )
            if (progress == null) {
                DialogActionButton(title = "Later", onClick = onDismiss, modifier = Modifier.padding(top = 8.dp))
            }
        }
    } else if (state.updateMessage != null) {
        AppFloatingDialog(onDismiss = onDismissMessage) {
            Text("Updates", style = MaterialTheme.typography.titleLarge)
            Text(
                state.updateMessage.orEmpty(),
                modifier = Modifier.padding(top = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
            DialogActionButton(
                title = "OK",
                emphasized = true,
                onClick = onDismissMessage,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Composable
private fun AppBottomBar(
    selected: AppTab,
    onSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val darkTheme = LocalAppDarkTheme.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, bottom = 14.dp)
            .height(78.dp),
        shape = RoundedCornerShape(26.dp),
        color = if (darkTheme) Color(0xFF1B1B1B) else Color.White,
        border = if (darkTheme) null else BorderStroke(1.dp, Color(0xFFE4E4E4)),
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
                color = if (darkTheme) Color.White else Color(0xFF171717),
            ) {}
            Row(modifier = Modifier.fillMaxSize()) {
                AppTab.entries.forEach { tab ->
                    val isSelected = tab == selected
                    val contentColor by animateColorAsState(
                        targetValue = when {
                            isSelected && darkTheme -> Color(0xFF171717)
                            isSelected -> Color.White
                            darkTheme -> Color(0xFFA3A3A3)
                            else -> Color(0xFF737373)
                        },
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
                                AppTab.UPDATES -> Icons.Rounded.Notifications
                                AppTab.LIBRARY -> if (isSelected) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder
                                AppTab.SETTINGS -> Icons.Rounded.Settings
                            },
                            contentDescription = tab.label,
                            modifier = Modifier.size(22.dp),
                            tint = contentColor,
                        )
                        Text(
                            tab.label,
                            modifier = Modifier.padding(top = 2.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 11.sp,
                            color = contentColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private fun navigationDirection(initial: AppRoute, target: AppRoute): Int {
    if (initial is AppRoute.Main && target is AppRoute.Main) {
        return if (target.tab.ordinal >= initial.tab.ordinal) 1 else -1
    }
    fun AppRoute.depth(): Int = when (this) {
        is AppRoute.Main -> 0
        is AppRoute.Discover -> 1
        is AppRoute.SettingsPage -> if (section == SettingsSection.LICENSES) 2 else 1
        is AppRoute.Title -> 2
        is AppRoute.Reader -> 3
    }
    return if (target.depth() >= initial.depth()) 1 else -1
}

private val AppRoute.stateKey: String
    get() = when (this) {
        is AppRoute.Main -> "main:${tab.name}"
        is AppRoute.Discover -> "discover:$category"
        is AppRoute.SettingsPage -> "settings:${section.name}"
        is AppRoute.Title -> "title:${series.id}"
        is AppRoute.Reader -> "reader:${request.series.id}:${request.initialChapter.readingKey}"
    }

private val AppTab.label: String
    get() = when (this) {
        AppTab.HOME -> "Home"
        AppTab.SEARCH -> "Search"
        AppTab.UPDATES -> "Updates"
        AppTab.LIBRARY -> "Library"
        AppTab.SETTINGS -> "Settings"
    }
