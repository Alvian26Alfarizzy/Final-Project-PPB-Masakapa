package com.masakapa.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.masakapa.app.ui.navigation.MasakApaNavHost
import com.masakapa.app.ui.navigation.RecipeDeepLink
import com.masakapa.app.ui.theme.MasakApaTheme
import com.masakapa.app.ui.viewmodel.MasakApaViewModelFactory
import com.masakapa.app.ui.viewmodel.ThemeViewModel
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val pendingRecipeDeepLink = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLinkIntent(intent)
        val app = application as MasakApaApplication

        setContent {
            val themeViewModel: ThemeViewModel = viewModel(
                factory = MasakApaViewModelFactory(app)
            )
            val isDarkMode by themeViewModel.isDarkMode.collectAsStateWithLifecycle()
            val pendingDeepLink by pendingRecipeDeepLink.collectAsStateWithLifecycle()

            MasakApaTheme(darkTheme = isDarkMode) {
                MasakApaNavHost(
                    app = app,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = themeViewModel::toggleDarkMode,
                    pendingRecipeDeepLink = pendingDeepLink,
                    onConsumeRecipeDeepLink = { pendingRecipeDeepLink.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val key = RecipeDeepLink.parseRecipeKey(intent.data)
        if (!key.isNullOrBlank()) {
            pendingRecipeDeepLink.value = key
        }
    }
}
