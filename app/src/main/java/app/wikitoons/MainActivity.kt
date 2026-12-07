package app.wikitoons

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import app.wikitoons.ui.WikiToonsApp
import app.wikitoons.ui.WikiToonsTheme
import app.wikitoons.ui.WikiToonsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as WikiToonsApplication
        setContent {
            val viewModel = viewModel<WikiToonsViewModel>()
            WikiToonsTheme {
                WikiToonsApp(app = app, viewModel = viewModel)
            }
        }
    }
}
