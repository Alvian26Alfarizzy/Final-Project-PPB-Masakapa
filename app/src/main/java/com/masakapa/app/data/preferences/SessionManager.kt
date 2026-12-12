package com.masakapa.app.data.preferences

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserSession(
    val userId: Int,
    val fullName: String,
    val email: String
)

/**
 * Persists authenticated user session, Dark Mode preference, and one-time seed state.
 */
class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isDarkModeFlow = MutableStateFlow(prefs.getBoolean(KEY_DARK_MODE, false))
    val isDarkModeFlow: StateFlow<Boolean> = _isDarkModeFlow.asStateFlow()

    private val _sessionFlow = MutableStateFlow(readSession())
    val sessionFlow: StateFlow<UserSession?> = _sessionFlow.asStateFlow()

    private fun readSession(): UserSession? {
        if (!prefs.getBoolean(KEY_LOGGED_IN, false)) return null
        val userId = prefs.getInt(KEY_USER_ID, -1)
        val fullName = prefs.getString(KEY_FULL_NAME, null).orEmpty()
        val email = prefs.getString(KEY_EMAIL, null).orEmpty()
        return if (userId > 0 && email.isNotBlank()) {
            UserSession(userId = userId, fullName = fullName, email = email)
        } else {
            null
        }
    }

    fun isLoggedIn(): Boolean = _sessionFlow.value != null

    fun saveSession(userId: Int, fullName: String, email: String) {
        prefs.edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .putInt(KEY_USER_ID, userId)
            .putString(KEY_FULL_NAME, fullName)
            .putString(KEY_EMAIL, email)
            .apply()
        _sessionFlow.value = UserSession(userId, fullName, email)
    }

    fun clearSession() {
        prefs.edit()
            .putBoolean(KEY_LOGGED_IN, false)
            .remove(KEY_USER_ID)
            .remove(KEY_FULL_NAME)
            .remove(KEY_EMAIL)
            .apply()
        _sessionFlow.value = null
    }

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
        _isDarkModeFlow.value = enabled
    }

    fun isSeeded(): Boolean = prefs.getBoolean(KEY_SEEDED, false)

    fun markSeeded() {
        prefs.edit().putBoolean(KEY_SEEDED, true).apply()
    }

    companion object {
        private const val PREFS_NAME = "masak_apa_prefs"
        private const val KEY_LOGGED_IN = "is_logged_in"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_FULL_NAME = "full_name"
        private const val KEY_EMAIL = "email"
        private const val KEY_DARK_MODE = "is_dark_mode"
        private const val KEY_SEEDED = "is_seeded"
    }
}
