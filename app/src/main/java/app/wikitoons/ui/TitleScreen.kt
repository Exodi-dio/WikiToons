package app.wikitoons.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Button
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
    var visibleChapters by remember(original.id) { mutableIntStateOf(16) }
    var expanded by remember(original.id) { mutableStateOf(false) }

    LaunchedEffect(original.id, attempt) {
        loading = true
        error = null
        selection = null
        visibleChapters = 16
        try {
            val enriched = app.catalog.enrich(series)
            series = enriched
            onEnriched(enriched)
            val edition = app.editions.load(enriched)
            selection = edition.selection
            if (selection != null) {
                app.availability.restore(enriched.id)
            } else {
                if (edition.mappingsFound == 0 && edition.providerErrors.isEmpty()) {
                    app.availability.hide(enriched.id)
                }
                error = "No chapters are available for this title yet."
            }
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            error = "This title could not load. Check your connection and try again."
        } finally {
            loading = false
        }
    }

    val synopsis = series.synopsis?.takeIf { it.isNotBlank() } ?: "No description is available for this title yet."
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(modifier = Modifier.fillMaxWidth().height(318.dp)) {
            ProviderCover(series, Modifier.fillMaxSize())
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.10f),
                        0.56f to Color.Black.copy(alpha = 0.02f),
                        1f to Color.Black.copy(alpha = 0.46f),
                    ),
                ),
            )
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.42f),
                    contentColor = Color.White,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(42.dp)) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(21.dp))
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (series.contentRating == ContentRating.ADULT) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.42f),
                        contentColor = Color.White,
                    ) {
                        Text(
                            "18+",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                SaveIconButton(
                    saved = saved,
                    onClick = { onToggleSave(series) },
                    onCover = true,
                )
            }
        }

        Column(
            modifier = Modifier.offset(y = (-42).dp).padding(start = 18.dp, end = 18.dp, bottom = 66.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        series.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        series.compactMetadata(),
                        modifier = Modifier.padding(top = 7.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val creators = series.artists.ifEmpty { series.authors }
                    if (creators.isNotEmpty()) {
                        Text(
                            creators.take(2).joinToString(" · "),
                            modifier = Modifier.padding(top = 6.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (series.genres.isNotEmpty()) {
                        Text(
                            series.genres.take(3).joinToString(" · "),
                            modifier = Modifier.padding(top = 6.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        "Synopsis",
                        modifier = Modifier.padding(top = 17.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        synopsis,
                        modifier = Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (synopsis.length > 220) {
                        Text(
                            if (expanded) "Show less" else "Read more",
                            modifier = Modifier
                                .padding(top = 9.dp)
                                .clip(CircleShape)
                                .clickable { expanded = !expanded },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Column {
                SectionHeader(
                    "Chapters",
                    trailing = selection?.let { "${it.chapters.size}" },
                )
                if (loading) {
                    LoadingState("Finding chapters…")
                }
                error?.let {
                    ErrorCard(it, onRetry = { attempt++ })
                }
                selection?.let { selected ->
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        selected.chapters.asReversed().take(visibleChapters).forEach { chapter ->
                            ChapterCard(series = series, chapter = chapter)
                        }
                        if (visibleChapters < selected.chapters.size) {
                            Button(
                                onClick = { visibleChapters += 24 },
                                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 20.dp),
                            ) {
                                Text("Show more chapters", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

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
                Modifier.width(58.dp).height(72.dp).clip(RoundedCornerShape(16.dp)),
            )
            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                val numberLabel = chapter.number?.stripTrailingZeros()?.toPlainString()?.let { "Chapter $it" } ?: "Chapter"
                if (chapter.title.equals(numberLabel, ignoreCase = true)) {
                    Text(
                        numberLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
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
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
