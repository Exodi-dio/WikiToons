package app.wikitoons.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wikitoons.WikiToonsApplication
import app.wikitoons.core.model.Chapter
import app.wikitoons.data.ReaderBackground
import app.wikitoons.data.ReaderFit
import app.wikitoons.data.ReaderPage
import app.wikitoons.data.ReaderSettings
import app.wikitoons.data.ReadingMode
import app.wikitoons.data.ReadingPosition
import coil3.compose.AsyncImage

@Composable
internal fun ReaderScreen(
    app: WikiToonsApplication,
    request: ReaderRequest,
    settings: ReaderSettings,
    position: ReadingPosition?,
    onPosition: (Chapter, Int, Int) -> Unit,
    onSettingsChange: ((ReaderSettings) -> ReaderSettings) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var chapterKey by rememberSaveable(request.initialChapter.readingKey) { mutableStateOf(request.initialChapter.readingKey) }
    val chapter = request.chapters.firstOrNull { it.readingKey == chapterKey } ?: request.initialChapter
    var pages by remember(chapter.readingKey) { mutableStateOf<List<ReaderPage>>(emptyList()) }
    var loading by remember(chapter.readingKey) { mutableStateOf(true) }
    var error by remember(chapter.readingKey) { mutableStateOf<String?>(null) }
    var attempt by remember(chapter.readingKey) { mutableIntStateOf(0) }
    var currentPage by rememberSaveable(request.initialChapter.readingKey) {
        mutableIntStateOf(if (position?.chapterKey == chapter.readingKey) position.page else request.initialPage)
    }
    var controlsVisible by rememberSaveable { mutableStateOf(false) }
    var scrubbing by remember { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val view = LocalView.current
    val chapterIndex = request.chapters.indexOfFirst { it.readingKey == chapter.readingKey }.coerceAtLeast(0)
    val background = when (settings.background) {
        ReaderBackground.BLACK -> Color(0xFF090909)
        ReaderBackground.GRAY -> Color(0xFF202124)
        ReaderBackground.WHITE -> Color.White
    }
    val contentColor = if (settings.background == ReaderBackground.WHITE) Color(0xFF171717) else Color.White

    fun openChapter(target: Chapter) {
        chapterKey = target.readingKey
        currentPage = 0
        controlsVisible = false
    }

    fun turnPage(direction: Int) {
        val target = currentPage + direction
        when {
            target in pages.indices -> currentPage = target
            direction > 0 && chapterIndex < request.chapters.lastIndex -> openChapter(request.chapters[chapterIndex + 1])
            direction < 0 && chapterIndex > 0 -> {
                val previous = request.chapters[chapterIndex - 1]
                chapterKey = previous.readingKey
                currentPage = Int.MAX_VALUE
                controlsVisible = false
            }
        }
    }

    DisposableEffect(view, settings.keepScreenOn) {
        view.keepScreenOn = settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(chapter.readingKey, attempt) {
        loading = true
        error = null
        pages = emptyList()
        try {
            pages = app.reader.pages(request.series, chapter)
            if (currentPage == Int.MAX_VALUE) currentPage = pages.lastIndex.coerceAtLeast(0)
            currentPage = currentPage.coerceIn(0, pages.lastIndex.coerceAtLeast(0))
            focusRequester.requestFocus()
        } catch (failure: Exception) {
            error = failure.message ?: "This chapter could not load"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(chapter.readingKey, currentPage, pages.size) {
        if (pages.isNotEmpty() && !scrubbing) onPosition(chapter, currentPage, pages.size)
    }

    LaunchedEffect(pages, currentPage, settings.preloadPages) {
        if (pages.isNotEmpty() && settings.preloadPages > 0) {
            val indices = (currentPage + 1..currentPage + settings.preloadPages).filter { it in pages.indices }
            app.reader.preload(request.series, chapter, pages, indices)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (!settings.volumeKeys || event.type != KeyEventType.KeyUp) return@onKeyEvent false
                when (event.key) {
                    Key.VolumeDown -> {
                        turnPage(1)
                        true
                    }
                    Key.VolumeUp -> {
                        turnPage(-1)
                        true
                    }
                    else -> false
                }
            },
    ) {
        when {
            loading -> Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator(color = contentColor)
                Text(
                    chapter.displayLabel(),
                    modifier = Modifier.padding(top = 14.dp),
                    color = contentColor,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            error != null -> Box(modifier = Modifier.align(Alignment.Center).padding(24.dp)) {
                ErrorCard(error.orEmpty(), onRetry = { attempt++ })
            }
            pages.isNotEmpty() && settings.mode.isContinuous -> {
                val listState = rememberLazyListState()
                LaunchedEffect(chapter.readingKey, pages) {
                    if (currentPage in pages.indices) listState.scrollToItem(currentPage)
                }
                LaunchedEffect(listState.firstVisibleItemIndex) {
                    currentPage = listState.firstVisibleItemIndex.coerceIn(pages.indices)
                }
                LaunchedEffect(currentPage) {
                    if (listState.firstVisibleItemIndex != currentPage && currentPage in pages.indices) {
                        listState.scrollToItem(currentPage)
                    }
                }
                var overscroll by remember(chapter.readingKey) { mutableStateOf(0f) }
                val transitionConnection = remember(chapterIndex, listState) {
                    object : NestedScrollConnection {
                        override fun onPostScroll(
                            consumed: Offset,
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset {
                            if (available.y != 0f) overscroll = (overscroll + available.y).coerceIn(-220f, 220f)
                            if (overscroll < -160f && chapterIndex < request.chapters.lastIndex) {
                                overscroll = 0f
                                openChapter(request.chapters[chapterIndex + 1])
                            } else if (overscroll > 160f && chapterIndex > 0) {
                                overscroll = 0f
                                openChapter(request.chapters[chapterIndex - 1])
                            }
                            return Offset.Zero
                        }
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().nestedScroll(transitionConnection),
                    verticalArrangement = if (settings.mode == ReadingMode.WEBTOON_GAPS) {
                        Arrangement.spacedBy(12.dp)
                    } else {
                        Arrangement.Top
                    },
                ) {
                    if (chapterIndex > 0) {
                        item {
                            ChapterTransitionCard(
                                direction = "Previous chapter",
                                chapter = request.chapters[chapterIndex - 1],
                                onClick = { openChapter(request.chapters[chapterIndex - 1]) },
                            )
                        }
                    }
                    items(pages.size, key = { pages[it].url }) { index ->
                        ReaderPageImage(
                            app = app,
                            request = request,
                            chapter = chapter,
                            page = pages[index],
                            index = index,
                            settings = settings,
                            contentColor = contentColor,
                            showLoading = index == currentPage,
                            onTap = { fraction ->
                                when {
                                    fraction > 0.35f && fraction < 0.65f -> controlsVisible = !controlsVisible
                                    fraction <= 0.35f -> turnPage(if (settings.invertTaps) 1 else -1)
                                    else -> turnPage(if (settings.invertTaps) -1 else 1)
                                }
                            },
                        )
                    }
                    if (chapterIndex < request.chapters.lastIndex) {
                        item {
                            ChapterTransitionCard(
                                direction = "Next chapter",
                                chapter = request.chapters[chapterIndex + 1],
                                onClick = { openChapter(request.chapters[chapterIndex + 1]) },
                            )
                        }
                    }
                }
            }
            pages.isNotEmpty() && settings.mode == ReadingMode.PAGED_VERTICAL -> {
                key(chapter.readingKey) {
                    val pagerState = rememberPagerState(initialPage = currentPage) { pages.size }
                    LaunchedEffect(pagerState.currentPage) { currentPage = pagerState.currentPage }
                    LaunchedEffect(currentPage) {
                        if (pagerState.currentPage != currentPage) {
                            if (settings.transitions && !scrubbing) {
                                pagerState.animateScrollToPage(currentPage)
                            } else {
                                pagerState.scrollToPage(currentPage)
                            }
                        }
                    }
                    VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { index ->
                        ReaderPageImage(
                            app = app,
                            request = request,
                            chapter = chapter,
                            page = pages[index],
                            index = index,
                            settings = settings,
                            contentColor = contentColor,
                            showLoading = index == currentPage,
                            onTap = { fraction ->
                                when {
                                    fraction > 0.35f && fraction < 0.65f -> controlsVisible = !controlsVisible
                                    fraction <= 0.35f -> turnPage(if (settings.invertTaps) 1 else -1)
                                    else -> turnPage(if (settings.invertTaps) -1 else 1)
                                }
                            },
                        )
                    }
                }
            }
            pages.isNotEmpty() -> {
                key(chapter.readingKey) {
                    val pagerState = rememberPagerState(initialPage = currentPage) { pages.size }
                    LaunchedEffect(pagerState.currentPage) { currentPage = pagerState.currentPage }
                    LaunchedEffect(currentPage) {
                        if (pagerState.currentPage != currentPage) {
                            if (settings.transitions && !scrubbing) {
                                pagerState.animateScrollToPage(currentPage)
                            } else {
                                pagerState.scrollToPage(currentPage)
                            }
                        }
                    }
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        reverseLayout = settings.mode == ReadingMode.RIGHT_TO_LEFT,
                        beyondViewportPageCount = 1,
                    ) { index ->
                        ReaderPageImage(
                            app = app,
                            request = request,
                            chapter = chapter,
                            page = pages[index],
                            index = index,
                            settings = settings,
                            contentColor = contentColor,
                            showLoading = index == currentPage,
                            onTap = { fraction ->
                                when {
                                    fraction > 0.35f && fraction < 0.65f -> controlsVisible = !controlsVisible
                                    fraction <= 0.35f -> turnPage(if (settings.invertTaps) 1 else -1)
                                    else -> turnPage(if (settings.invertTaps) -1 else 1)
                                }
                            },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
        ) {
            ReaderTopBar(
                title = request.series.title,
                chapter = chapter,
                contentColor = contentColor,
                background = background,
                onBack = onBack,
                onSettings = { showSettings = true },
            )
        }

        AnimatedVisibility(
            visible = controlsVisible || (settings.showPageNumber && pages.isNotEmpty()),
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
        ) {
            ReaderBottomBar(
                page = currentPage + 1,
                pageCount = pages.size,
                hasPrevious = chapterIndex > 0,
                hasNext = chapterIndex < request.chapters.lastIndex,
                contentColor = contentColor,
                background = background,
                onPrevious = { if (chapterIndex > 0) openChapter(request.chapters[chapterIndex - 1]) },
                onNext = { if (chapterIndex < request.chapters.lastIndex) openChapter(request.chapters[chapterIndex + 1]) },
            )
        }
        if (pages.size > 1 && (controlsVisible || settings.showPageNumber)) {
            ReaderScrubber(
                page = currentPage,
                pageCount = pages.size,
                onPage = { currentPage = it.coerceIn(pages.indices) },
                onScrubbingChanged = { scrubbing = it },
                contentColor = contentColor,
                background = background,
                modifier = Modifier.align(
                    if (settings.leftHandedScrubber) Alignment.CenterStart else Alignment.CenterEnd,
                ).padding(horizontal = 8.dp),
            )
        }
    }

    if (showSettings) {
        AppFloatingDialog(onDismiss = { showSettings = false }) {
            Text("Reader settings", modifier = Modifier.padding(6.dp), style = MaterialTheme.typography.titleLarge)
            DialogActionButton(
                title = "Mode · ${settings.mode.label}",
                onClick = {
                    val modes = ReadingMode.entries
                    onSettingsChange { it.copy(mode = modes[(modes.indexOf(settings.mode) + 1) % modes.size]) }
                },
                modifier = Modifier.padding(top = 10.dp),
            )
            DialogActionButton(
                title = "Background · ${settings.background.label}",
                onClick = {
                    val backgrounds = ReaderBackground.entries
                    onSettingsChange { it.copy(background = backgrounds[(backgrounds.indexOf(settings.background) + 1) % backgrounds.size]) }
                },
                modifier = Modifier.padding(top = 8.dp),
            )
            DialogActionButton(
                title = "Image fit · ${settings.fit.label}",
                onClick = {
                    onSettingsChange {
                        it.copy(fit = if (settings.fit == ReaderFit.FIT_WIDTH) ReaderFit.FILL_SCREEN else ReaderFit.FIT_WIDTH)
                    }
                },
                modifier = Modifier.padding(top = 8.dp),
            )
            DialogActionButton(
                title = if (settings.invertTaps) "Use normal tap zones" else "Invert tap zones",
                onClick = { onSettingsChange { it.copy(invertTaps = !settings.invertTaps) } },
                modifier = Modifier.padding(top = 8.dp),
            )
            DialogActionButton(
                title = "Done",
                emphasized = true,
                onClick = { showSettings = false },
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun ReaderPageImage(
    app: WikiToonsApplication,
    request: ReaderRequest,
    chapter: Chapter,
    page: ReaderPage,
    index: Int,
    settings: ReaderSettings,
    contentColor: Color,
    showLoading: Boolean,
    onTap: (Float) -> Unit,
) {
    var bytes by remember(page.url) { mutableStateOf<ByteArray?>(null) }
    var failed by remember(page.url) { mutableStateOf(false) }
    var zoomed by remember(page.url) { mutableStateOf(false) }
    val zoom by animateFloatAsState(if (zoomed) 2f else 1f, label = "reader zoom")
    LaunchedEffect(page.url) {
        failed = false
        bytes = runCatching { app.reader.pageBytes(request.series, chapter, page, index) }.getOrNull()
        failed = bytes == null
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (settings.mode.isContinuous) Modifier.wrapContentHeight() else Modifier.fillMaxSize())
            .defaultMinSize(minHeight = 160.dp)
            .pointerInput(settings.doubleTapZoom, settings.mode) {
                detectTapGestures(
                    onTap = { offset -> onTap(offset.x / size.width) },
                    onDoubleTap = { if (settings.doubleTapZoom) zoomed = !zoomed },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        when {
            bytes != null -> AsyncImage(
                model = bytes,
                contentDescription = "Page ${index + 1}",
                modifier = Modifier
                    .then(if (settings.mode.isContinuous) Modifier.fillMaxWidth() else Modifier.fillMaxSize())
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                    },
                contentScale = when {
                    settings.fit == ReaderFit.FILL_SCREEN -> ContentScale.Crop
                    settings.mode.isContinuous -> ContentScale.FillWidth
                    else -> ContentScale.Fit
                },
            )
            failed -> Text("Page unavailable", color = contentColor, style = MaterialTheme.typography.bodyMedium)
            showLoading -> CircularProgressIndicator(modifier = Modifier.size(28.dp), color = contentColor, strokeWidth = 2.dp)
            else -> Unit
        }
    }
}

@Composable
private fun ChapterTransitionCard(
    direction: String,
    chapter: Chapter,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF242424),
        contentColor = Color.White,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(direction, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.68f))
            Text(
                chapter.displayLabel(),
                modifier = Modifier.padding(top = 5.dp),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            DialogActionButton(
                title = "Open ${chapter.displayLabel()}",
                onClick = onClick,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun ReaderTopBar(
    title: String,
    chapter: Chapter,
    contentColor: Color,
    background: Color,
    onBack: () -> Unit,
    onSettings: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxWidth(), color = background.copy(alpha = 0.94f), contentColor = contentColor) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, contentDescription = "Back") }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(chapter.displayLabel(), style = MaterialTheme.typography.bodySmall, maxLines = 1)
            }
            IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, contentDescription = "Reader settings") }
        }
    }
}

@Composable
private fun ReaderBottomBar(
    page: Int,
    pageCount: Int,
    hasPrevious: Boolean,
    hasNext: Boolean,
    contentColor: Color,
    background: Color,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxWidth(), color = background.copy(alpha = 0.94f), contentColor = contentColor) {
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrevious, enabled = hasPrevious) {
                Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Previous chapter")
            }
            Surface(shape = CircleShape, color = contentColor.copy(alpha = 0.10f)) {
                Text(
                    "$page / $pageCount",
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onNext, enabled = hasNext) {
                Icon(Icons.Rounded.ArrowForwardIos, contentDescription = "Next chapter")
            }
        }
    }
}

private val ReadingMode.isContinuous: Boolean
    get() = this == ReadingMode.WEBTOON || this == ReadingMode.WEBTOON_GAPS

internal fun Chapter.displayLabel(): String = number?.stripTrailingZeros()?.toPlainString()?.let { "Chapter $it" } ?: title
