package com.masakapa.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.masakapa.app.data.preferences.SessionManager
import kotlinx.coroutines.flow.StateFlow

class ThemeViewModel(
    private val sessionManager: SessionManager
) : ViewModel() {
    val isDarkMode: StateFlow<Boolean> = sessionManager.isDarkModeFlow

    fun toggleDarkMode(enabled: Boolean) {
        sessionManager.setDarkMode(enabled)
    }
}
