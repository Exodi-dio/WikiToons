package app.wikitoons.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import app.wikitoons.R

@Composable
internal fun WikiToonsSplash() {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(
                    if (isSystemInDarkTheme()) R.drawable.brand_lockup_white else R.drawable.brand_lockup_black,
                ),
                contentDescription = "WikiToons",
                modifier = Modifier.fillMaxWidth(0.64f).height(88.dp),
                contentScale = ContentScale.Fit,
            )
        }
    }
}
