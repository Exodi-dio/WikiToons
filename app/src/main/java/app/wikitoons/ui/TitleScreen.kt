package app.wikitoons.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsControllerCompat
import app.wikitoons.WikiToonsApplication
import app.wikitoons.core.chapter.ChapterDateFormatter
import app.wikitoons.core.chapter.ChapterScheduler
import app.wikitoons.core.model.Chapter
import app.wikitoons.core.model.ChapterSelection
import app.wikitoons.core.model.Series
import app.wikitoons.core.model.SeriesKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

@Composable
internal fun TitleScreen(
    app: WikiToonsApplication,
    original: Series,
    saved: Boolean,
    suggestions: List<Series>,
    isSuggestionSaved: (Series) -> Boolean,
    onToggleSave: (Series) -> Unit,
    onOpenSuggestion: (Series) -> Unit,
    onGenreClick: (String) -> Unit,
    onEnriched: (Series) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val view = LocalView.current
    val darkTheme = isSystemInDarkTheme()
    if (!view.isInEditMode) {
        DisposableEffect(view, darkTheme) {
            val controller = WindowInsetsControllerCompat((view.context as android.app.Activity).window, view)
            controller.isAppearanceLightStatusBars = false
            onDispose { controller.isAppearanceLightStatusBars = !darkTheme }
        }
    }
    var series by remember(original.id) { mutableStateOf(original) }
    var selection by remember(original.id) { mutableStateOf<ChapterSelection?>(null) }
    var loading by remember(original.id) { mutableStateOf(true) }
    var attempt by remember(original.id) { mutableIntStateOf(0) }
    var error by remember(original.id) { mutableStateOf<String?>(null) }
    var expanded by remember(original.id) { mutableStateOf(false) }

    LaunchedEffect(original.id, attempt) {
        loading = true
        error = null
        selection = null
        try {
            val (enriched, edition) = withContext(Dispatchers.IO) {
                val enriched = app.catalog.enrich(series)
                val edition = app.editions.load(enriched)
                if (edition.selection != null) {
                    app.availability.restore(enriched.id)
                } else if (edition.mappingsFound == 0 && edition.providerErrors.isEmpty()) {
                    app.availability.hide(enriched.id)
                }
                enriched to edition
            }
            series = series.withMissingMetadataFrom(enriched)
            onEnriched(enriched)
            selection = edition.selection
            if (edition.selection == null) error = "No chapters available"
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            error = "Couldn’t load this title"
        } finally {
            loading = false
        }
    }

    val synopsis = series.synopsis?.takeIf { it.isNotBlank() } ?: "No synopsis available"
    val chapters = remember(selection) { selection?.chapters?.asReversed().orEmpty() }
    val schedule = remember(selection, series.status) {
        ChapterScheduler.infer(series.status, selection?.chapters.orEmpty(), Instant.now())
    }
    val listState = remember(original.id) { LazyListState() }
    LaunchedEffect(original.id) { listState.scrollToItem(0) }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 36.dp),
    ) {
        item {
            TitleHero(
                series = series,
                saved = saved,
                onToggleSave = { onToggleSave(series) },
                onBack = onBack,
            )
        }
        item {
            Column(modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 20.dp).animateContentSize()) {
                Text("Synopsis", style = MaterialTheme.typography.titleLarge)
                Text(
                    synopsis,
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 4,
                    overflow = TextOverflow.Ellipsis,
                )
                if (synopsis.length > 220) {
                    Text(
                        if (expanded) "Less" else "More",
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clip(CircleShape)
                            .clickable { expanded = !expanded }
                            .padding(horizontal = 2.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        item {
            val tags = buildList {
                if (series.kind != SeriesKind.UNKNOWN) add(series.kind.displayName)
                addAll(series.genres.sorted())
            }.distinct()
            if (tags.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.padding(top = 16.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(tags, key = { it }) { tag ->
                        GenreTag(tag, onClick = { onGenreClick(tag) })
                    }
                }
            }
        }
        if (suggestions.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Suggestions",
                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 24.dp, bottom = 10.dp),
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(suggestions, key = { it.id }) { suggestion ->
                        SeriesCard(
                            series = suggestion,
                            saved = isSuggestionSaved(suggestion),
                            onOpen = { onOpenSuggestion(suggestion) },
                            onToggleSave = { onToggleSave(suggestion) },
                            modifier = Modifier.width(122.dp),
                        )
                    }
                }
            }
        }
        item {
            ScheduleCard(
                schedule = schedule,
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 22.dp),
            )
        }
        item {
            SectionHeader(
                title = "Chapters",
                trailing = selection?.let { "${it.chapters.size}" },
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 24.dp, bottom = 10.dp),
            )
        }
        if (loading) {
            item { LoadingState("") }
        }
        error?.let { message ->
            item {
                Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                    ErrorCard(message, onRetry = { attempt++ })
                }
            }
        }
        items(chapters, key = { "chapter-${it.id}" }) { chapter ->
            Box(modifier = Modifier.animateItem().padding(start = 18.dp, end = 18.dp, bottom = 10.dp)) {
                ChapterCard(chapter)
            }
        }
    }
}

@Composable
private fun TitleHero(
    series: Series,
    saved: Boolean,
    onToggleSave: () -> Unit,
    onBack: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(360.dp)
            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)),
    ) {
        ProviderCover(
            series,
            Modifier.fillMaxSize().blur(34.dp),
            highResolution = true,
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.30f),
                    0.58f to Color.Black.copy(alpha = 0.52f),
                    1f to Color.Black.copy(alpha = 0.90f),
                ),
            ),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.26f),
                contentColor = Color.White,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(42.dp)) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(21.dp))
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            SaveIconButton(saved = saved, onClick = onToggleSave, onCover = true)
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, end = 18.dp, bottom = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                shadowElevation = 12.dp,
            ) {
                ProviderCover(
                    series,
                    Modifier.width(122.dp).height(170.dp).clip(RoundedCornerShape(16.dp)),
                    highResolution = true,
                )
            }
            Column(modifier = Modifier.padding(start = 16.dp).weight(1f)) {
                Text(
                    series.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                val creators = (series.artists + series.authors).sorted()
                if (creators.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = Color.White.copy(alpha = 0.76f),
                        )
                        Text(
                            creators.take(2).joinToString(" · "),
                            modifier = Modifier.padding(start = 6.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    modifier = Modifier.padding(top = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = Color.White.copy(alpha = 0.72f),
                    )
                    Text(
                        titleStatus(series),
                        modifier = Modifier.padding(start = 6.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.76f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                series.score?.let { score ->
                    RatingRow(score = score, modifier = Modifier.padding(top = 7.dp), color = Color.White)
                }
            }
        }
    }
}

private fun titleStatus(series: Series): String = buildList {
    series.status?.takeIf { it.isNotBlank() }?.let { add(it) }
    series.year?.let { add(it.toString()) }
}.joinToString(" · ").ifEmpty { series.kind.displayName }

private fun Series.withMissingMetadataFrom(other: Series): Series = copy(
    synopsis = synopsis?.takeIf { it.isNotBlank() } ?: other.synopsis,
    coverUrl = coverUrl ?: other.coverUrl,
    coverFallbackUrl = coverFallbackUrl ?: other.coverFallbackUrl,
    kind = if (kind == SeriesKind.UNKNOWN) other.kind else kind,
    genres = genres.ifEmpty { other.genres },
    authors = authors.ifEmpty { other.authors },
    artists = artists.ifEmpty { other.artists },
    status = other.status ?: status,
    year = year ?: other.year,
    alternativeTitles = alternativeTitles + other.alternativeTitles,
    externalIds = externalIds + other.externalIds,
    score = score ?: other.score,
    popularity = popularity ?: other.popularity,
)

private val chapterPrefix = Regex(
    "(?i)^\\s*(?:chapter|chap|ch\\.?|episode|ep\\.?)\\s*#?\\s*\\d+(?:\\.\\d+)?\\s*(?:[-:–—]\\s*)?",
)

@Composable
private fun ChapterCard(chapter: Chapter) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 17.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val numberLabel = chapter.number?.stripTrailingZeros()?.toPlainString()?.let { "Chapter $it" }
                    ?: chapter.title
                val subtitle = if (chapter.number == null) "" else chapter.title.replace(chapterPrefix, "").trim()
                Text(numberLabel, style = MaterialTheme.typography.titleMedium)
                if (subtitle.isNotEmpty() && !subtitle.equals(numberLabel, ignoreCase = true)) {
                    Text(
                        subtitle,
                        modifier = Modifier.padding(top = 3.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                remember(chapter.publishedAt) { ChapterDateFormatter.format(chapter.publishedAt, Instant.now()) },
                modifier = Modifier.padding(start = 12.dp),
                style = MaterialTheme.typography.labelMedium,
                color = if (isSystemInDarkTheme()) Color(0xFFD8CCFF) else Color(0xFF5B467E),
                maxLines = 1,
            )
        }
    }
}
