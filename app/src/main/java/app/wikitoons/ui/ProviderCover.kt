package app.wikitoons.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
    val coverUrl = series.coverUrl?.let { if (highResolution) it.replace(".512.jpg", ".jpg") else it }
    val fallbackUrl = series.coverFallbackUrl?.let { if (highResolution) it.replace(".512.jpg", ".jpg") else it }
    var useFallback by remember(series.id, coverUrl, fallbackUrl) {
        mutableStateOf(coverUrl == null && fallbackUrl != null)
    }
    var failed by remember(series.id, coverUrl, fallbackUrl) { mutableStateOf(false) }
    val model = if (useFallback) fallbackUrl else coverUrl
    var loaded by remember(model) { mutableStateOf(false) }
    val context = LocalContext.current
    val request = remember<ImageRequest?>(model, highResolution) {
        model?.let {
            ImageRequest.Builder(context)
                .data(it)
                .size(if (highResolution) Size(768, 1152) else Size(256, 384))
                .crossfade(140)
                .build()
        }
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
                    if (!useFallback && series.coverFallbackUrl != null) {
                        useFallback = true
                    } else {
                        failed = true
                    }
                },
            )
        }
    }
}
