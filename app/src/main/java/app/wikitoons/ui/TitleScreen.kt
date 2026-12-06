package app.wikitoons.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wikitoons.WikiToonsApplication
import app.wikitoons.core.model.Chapter
import app.wikitoons.core.model.ChapterSelection
import app.wikitoons.core.model.ContentRating
import app.wikitoons.core.model.Series
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun TitleScreen(
    app: WikiToonsApplication,
    original: Series,
    saved: Boolean,
    onToggleSave: (Series) -> Unit,
    onEnriched: (Series) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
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
            series = enriched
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
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 30.dp),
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
            Column(modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 22.dp)) {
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
                if (series.genres.isNotEmpty()) {
                    Text(
                        series.genres.sorted().take(5).joinToString(" · "),
                        modifier = Modifier.padding(top = 14.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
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
            Box(modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 10.dp)) {
                ChapterCard(series = series, chapter = chapter)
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
            .height(326.dp)
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF383838), Color(0xFF171717), Color(0xFF090909)),
                ),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.12f),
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
                .padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                shadowElevation = 12.dp,
            ) {
                ProviderCover(
                    series,
                    Modifier.width(118.dp).height(166.dp).clip(RoundedCornerShape(22.dp)),
                    highResolution = true,
                )
            }
            Column(modifier = Modifier.padding(start = 16.dp).weight(1f)) {
                if (series.contentRating == ContentRating.ADULT) {
                    Text(
                        "18+",
                        modifier = Modifier.padding(bottom = 7.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                }
                Text(
                    series.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    titleMetadata(series),
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.76f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val creators = series.artists.ifEmpty { series.authors }
                if (creators.isNotEmpty()) {
                    Text(
                        creators.sorted().take(2).joinToString(" · "),
                        modifier = Modifier.padding(top = 7.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun titleMetadata(series: Series): String = buildList {
    add(series.kind.displayName)
    series.year?.let { add(it.toString()) }
    series.status?.takeIf { it.isNotBlank() }?.let { add(it) }
}.joinToString(" · ")

@Composable
private fun ChapterCard(series: Series, chapter: Chapter) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ProviderCover(
                series,
                Modifier.width(62.dp).height(74.dp).clip(RoundedCornerShape(16.dp)),
            )
            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                val numberLabel = chapter.number?.stripTrailingZeros()?.toPlainString()?.let { "Chapter $it" } ?: "Chapter"
                if (chapter.title.equals(numberLabel, ignoreCase = true)) {
                    Text(numberLabel, style = MaterialTheme.typography.titleSmall)
                } else {
                    Text(
                        numberLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        chapter.title,
                        modifier = Modifier.padding(top = 2.dp),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
