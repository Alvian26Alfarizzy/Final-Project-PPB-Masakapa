package com.masakapa.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.masakapa.app.ui.navigation.MasakApaNavHost
import com.masakapa.app.ui.theme.MasakApaTheme
import com.masakapa.app.ui.viewmodel.MasakApaViewModelFactory
import com.masakapa.app.ui.viewmodel.ThemeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MasakApaApplication

        setContent {
            val themeViewModel: ThemeViewModel = viewModel(
                factory = MasakApaViewModelFactory(app)
            )
            val isDarkMode by themeViewModel.isDarkMode.collectAsStateWithLifecycle()

            MasakApaTheme(darkTheme = isDarkMode) {
                MasakApaNavHost(
                    app = app,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = themeViewModel::toggleDarkMode
                )
            }
        }
    }
}
