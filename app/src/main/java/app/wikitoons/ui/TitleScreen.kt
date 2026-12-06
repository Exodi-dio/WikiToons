package app.wikitoons.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wikitoons.WikiToonsApplication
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
    var visibleChapters by remember(original.id) { mutableIntStateOf(32) }

    LaunchedEffect(original.id, attempt) {
        loading = true
        error = null
        selection = null
        visibleChapters = 32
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onBack),
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 16.dp, top = 9.dp, bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(19.dp))
                    Text("Back", modifier = Modifier.padding(start = 5.dp), style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            if (series.contentRating == ContentRating.ADULT) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
                    Text("18+", modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            ProviderCover(
                series,
                Modifier.width(142.dp).height(204.dp).clip(RoundedCornerShape(26.dp)),
            )
            Column(modifier = Modifier.padding(start = 16.dp).weight(1f)) {
                Text(
                    series.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    series.compactMetadata(),
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val creators = series.artists.ifEmpty { series.authors }
                if (creators.isNotEmpty()) {
                    Text(
                        creators.take(2).joinToString(" · "),
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (series.status != null || series.year != null) {
                    Text(
                        listOfNotNull(series.status, series.year?.toString()).joinToString(" · "),
                        modifier = Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        SaveButton(
            saved = saved,
            onClick = { onToggleSave(series) },
            modifier = Modifier.fillMaxWidth(),
        )
        if (series.genres.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(series.genres.toList()) { genre ->
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            genre,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Column {
            SectionHeader("Description")
            Surface(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Text(
                    series.synopsis?.takeIf { it.isNotBlank() } ?: "No description is available for this title yet.",
                    modifier = Modifier.padding(18.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (series.synopsis.isNullOrBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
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
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    selected.chapters.asReversed().take(visibleChapters).forEach { chapter ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                chapter.title,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (visibleChapters < selected.chapters.size) {
                        Button(
                            onClick = { visibleChapters += 32 },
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
