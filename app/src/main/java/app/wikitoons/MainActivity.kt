package app.wikitoons

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.ActivityCompat
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.wikitoons.ui.WikiToonsApp
import app.wikitoons.ui.WikiToonsSplash
import app.wikitoons.ui.WikiToonsTheme
import app.wikitoons.ui.WikiToonsViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 41)
        }
        val app = application as WikiToonsApplication
        setContent {
            val viewModel = viewModel<WikiToonsViewModel>()
            val state by viewModel.state.collectAsStateWithLifecycle()
            var splashVisible by rememberSaveable { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                delay(350)
                splashVisible = false
            }
            WikiToonsTheme(themeMode = state.themeMode) {
                Crossfade(targetState = splashVisible, label = "splash") { visible ->
                    if (visible) WikiToonsSplash() else WikiToonsApp(app = app, viewModel = viewModel)
                }
            }
        }
    }
}
