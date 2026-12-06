package app.wikitoons

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import app.wikitoons.ui.WikiToonsApp
import app.wikitoons.ui.WikiToonsTheme
import app.wikitoons.ui.WikiToonsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as WikiToonsApplication
        setContent {
            WikiToonsTheme {
                WikiToonsApp(
                    app = app,
                    viewModel = viewModel<WikiToonsViewModel>(),
                )
            }
        }
    }
}
