package com.masakapa.app.data.preferences

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserSession(
    val userId: Int,
    val fullName: String,
    val email: String,
    val firebaseUid: String = "",
    val handle: String = "@koki.masakapa",
    val bio: String = "Suka bereksperimen dengan resep cepat dan bahan segar yang ada di kulkas.",
    val avatarUri: String = ""
)

/**
 * Persists authenticated user session, profile details, Dark Mode, unit preference, and seed version.
 */
class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isDarkModeFlow = MutableStateFlow(prefs.getBoolean(KEY_DARK_MODE, false))
    val isDarkModeFlow: StateFlow<Boolean> = _isDarkModeFlow.asStateFlow()

    private val _unitPreferenceFlow = MutableStateFlow(
        prefs.getString(KEY_UNIT_PREF, "Metrik") ?: "Metrik"
    )
    val unitPreferenceFlow: StateFlow<String> = _unitPreferenceFlow.asStateFlow()

    private val _sessionFlow = MutableStateFlow(readSession())
    val sessionFlow: StateFlow<UserSession?> = _sessionFlow.asStateFlow()

    private fun buildHandle(name: String): String {
        val slug = name.trim().lowercase()
            .replace(Regex("[^a-z0-9]+"), ".")
            .trim('.')
        return if (slug.isEmpty()) "@koki.masakapa" else "@$slug"
    }

    private fun readSession(): UserSession? {
        if (!prefs.getBoolean(KEY_LOGGED_IN, false)) return null
        val userId = prefs.getInt(KEY_USER_ID, -1)
        val fullName = prefs.getString(KEY_FULL_NAME, null).orEmpty()
        val email = prefs.getString(KEY_EMAIL, null).orEmpty()
        val firebaseUid = prefs.getString(KEY_FIREBASE_UID, null).orEmpty()
        val bio = prefs.getString(KEY_BIO, null) ?: DEFAULT_BIO
        val avatarUri = prefs.getString(KEY_AVATAR_URI, null).orEmpty()
        return if (userId > 0 && email.isNotBlank() && firebaseUid.isNotBlank()) {
            UserSession(
                userId = userId,
                fullName = fullName,
                email = email,
                firebaseUid = firebaseUid,
                handle = buildHandle(fullName),
                bio = bio,
                avatarUri = avatarUri
            )
        } else {
            null
        }
    }

    fun isLoggedIn(): Boolean = _sessionFlow.value != null

    fun saveSession(
        userId: Int,
        fullName: String,
        email: String,
        firebaseUid: String = "",
        bio: String? = null,
        avatarUri: String? = null
    ) {
        val resolvedBio = bio?.ifBlank { DEFAULT_BIO }
            ?: prefs.getString(KEY_BIO, null)
            ?: DEFAULT_BIO
        val resolvedAvatar = avatarUri ?: prefs.getString(KEY_AVATAR_URI, null).orEmpty()
        prefs.edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .putInt(KEY_USER_ID, userId)
            .putString(KEY_FULL_NAME, fullName)
            .putString(KEY_EMAIL, email)
            .putString(KEY_FIREBASE_UID, firebaseUid)
            .putString(KEY_BIO, resolvedBio)
            .putString(KEY_AVATAR_URI, resolvedAvatar)
            .apply()
        _sessionFlow.value = UserSession(
            userId = userId,
            fullName = fullName,
            email = email,
            firebaseUid = firebaseUid,
            handle = buildHandle(fullName),
            bio = resolvedBio,
            avatarUri = resolvedAvatar
        )
    }

    fun updateProfile(fullName: String, bio: String, avatarUri: String) {
        val current = _sessionFlow.value ?: return
        val cleanName = fullName.trim().ifEmpty { current.fullName }
        val cleanBio = bio.trim().ifEmpty { DEFAULT_BIO }
        prefs.edit()
            .putString(KEY_FULL_NAME, cleanName)
            .putString(KEY_BIO, cleanBio)
            .putString(KEY_AVATAR_URI, avatarUri)
            .apply()
        _sessionFlow.value = current.copy(
            fullName = cleanName,
            handle = buildHandle(cleanName),
            bio = cleanBio,
            avatarUri = avatarUri
        )
    }

    fun clearSession() {
        prefs.edit()
            .putBoolean(KEY_LOGGED_IN, false)
            .remove(KEY_USER_ID)
            .remove(KEY_FULL_NAME)
            .remove(KEY_EMAIL)
            .remove(KEY_FIREBASE_UID)
            .remove(KEY_BIO)
            .remove(KEY_AVATAR_URI)
            .apply()
        _sessionFlow.value = null
    }

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
        _isDarkModeFlow.value = enabled
    }

    fun toggleUnitPreference() {
        val next = if (_unitPreferenceFlow.value == "Metrik") "Umum" else "Metrik"
        prefs.edit().putString(KEY_UNIT_PREF, next).apply()
        _unitPreferenceFlow.value = next
    }

    fun getSeedVersion(): Int {
        val explicit = prefs.getInt(KEY_SEED_VERSION, 0)
        if (explicit > 0) return explicit
        return if (prefs.getBoolean(KEY_SEEDED, false)) 1 else 0
    }

    fun markSeedVersion(version: Int) {
        prefs.edit()
            .putBoolean(KEY_SEEDED, true)
            .putInt(KEY_SEED_VERSION, version)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "masak_apa_prefs"
        private const val KEY_LOGGED_IN = "is_logged_in"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_FIREBASE_UID = "firebase_uid"
        private const val KEY_FULL_NAME = "full_name"
        private const val KEY_EMAIL = "email"
        private const val KEY_BIO = "user_bio"
        private const val KEY_AVATAR_URI = "user_avatar_uri"
        private const val KEY_DARK_MODE = "is_dark_mode"
        private const val KEY_UNIT_PREF = "unit_preference"
        private const val KEY_SEEDED = "is_seeded"
        private const val KEY_SEED_VERSION = "seed_version"
        private const val DEFAULT_BIO =
            "Suka bereksperimen dengan resep cepat dan bahan segar yang ada di kulkas."
    }
}
