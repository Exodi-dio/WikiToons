package app.wikitoons.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import app.wikitoons.R
import app.wikitoons.core.model.Series
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Size

@Composable
internal fun ProviderCover(
    series: Series,
    modifier: Modifier,
    highResolution: Boolean = false,
) {
    val candidates = remember(series.id, series.coverUrl, series.coverFallbackUrl, highResolution) {
        providerCoverCandidates(series.coverUrl, series.coverFallbackUrl, highResolution)
    }
    var candidateIndex by remember(candidates) { mutableIntStateOf(0) }
    var failed by remember(candidates) { mutableStateOf(candidates.isEmpty()) }
    val model = candidates.getOrNull(candidateIndex)
    var loaded by remember(model) { mutableStateOf(false) }
    val context = LocalContext.current
    val request = remember<ImageRequest?>(model, highResolution) {
        model?.let {
            ImageRequest.Builder(context)
                .data(it)
                .size(if (highResolution) Size(900, 1350) else Size(512, 768))
                .crossfade(140)
                .build()
        }
    }

    LaunchedEffect(model) {
        loaded = false
        failed = model == null
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (!loaded) {
            Image(
                painter = painterResource(
                    if (LocalAppDarkTheme.current) R.drawable.brand_glyph_white else R.drawable.brand_glyph_black,
                ),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth(0.34f).aspectRatio(1f),
                contentScale = ContentScale.Fit,
                alpha = 0.16f,
            )
        }
        if (request != null && !failed) {
            AsyncImage(
                model = request,
                contentDescription = series.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onSuccess = { loaded = true },
                onError = {
                    if (candidateIndex < candidates.lastIndex) {
                        candidateIndex += 1
                    } else {
                        failed = true
                    }
                },
            )
        }
    }
}

internal fun providerCoverCandidates(
    coverUrl: String?,
    fallbackUrl: String?,
    highResolution: Boolean,
): List<String> = buildList {
    val originals = listOfNotNull(coverUrl, fallbackUrl).filter { it.isNotBlank() }.distinct()
    if (highResolution) {
        originals.mapTo(this, ::highResolutionCoverUrl)
    }
    addAll(originals)
}.distinct()

private val appendedSizeSuffix = Regex(
    "\\.([A-Za-z0-9]{2,8})\\.(?:256|512|1024)\\.(?:jpg|jpeg|png|webp)$",
    RegexOption.IGNORE_CASE,
)
private val placedSizeSuffix = Regex(
    "\\.(?:256|512|1024)(\\.(?:jpg|jpeg|png|webp))$",
    RegexOption.IGNORE_CASE,
)

internal fun highResolutionCoverUrl(url: String): String {
    appendedSizeSuffix.find(url)?.let { match ->
        return url.replaceRange(match.range, ".${match.groupValues[1]}")
    }
    placedSizeSuffix.find(url)?.let { match ->
        return url.replaceRange(match.range, match.groupValues[1])
    }
    return url
}
