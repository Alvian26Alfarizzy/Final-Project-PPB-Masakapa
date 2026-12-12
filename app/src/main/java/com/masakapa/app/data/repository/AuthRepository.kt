package com.masakapa.app.data.repository

import com.masakapa.app.data.local.dao.UserDao
import com.masakapa.app.data.local.entity.UserEntity
import com.masakapa.app.data.model.PasswordHasher
import com.masakapa.app.data.preferences.SessionManager
import com.masakapa.app.data.preferences.UserSession
import kotlinx.coroutines.flow.StateFlow

class AuthRepository(
    private val userDao: UserDao,
    private val sessionManager: SessionManager
) {
    val currentSessionFlow: StateFlow<UserSession?> = sessionManager.sessionFlow

    suspend fun register(fullName: String, email: String, password: String): Result<UserEntity> {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()

        val existing = userDao.getByEmail(cleanEmail)
        if (existing != null) {
            return Result.failure(IllegalArgumentException("Email sudah terdaftar. Silakan masuk."))
        }

        val entity = UserEntity(
            fullName = cleanName,
            email = cleanEmail,
            passwordHash = PasswordHasher.hash(password)
        )
        val newId = userDao.insert(entity).toInt()
        val saved = entity.copy(id = newId)
        sessionManager.saveSession(saved.id, saved.fullName, saved.email)
        return Result.success(saved)
    }

    suspend fun login(email: String, password: String): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase()
        val user = userDao.getByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("Akun tidak ditemukan. Periksa email atau daftar baru."))

        if (!PasswordHasher.verify(password, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("Kata sandi salah. Silakan coba lagi."))
        }

        sessionManager.saveSession(user.id, user.fullName, user.email)
        return Result.success(user)
    }

    suspend fun loginWithGoogleDemo(): Result<UserEntity> {
        val demoEmail = "sari.wijaya@masakapa.id"
        val existing = userDao.getByEmail(demoEmail)
        val user = if (existing != null) {
            existing
        } else {
            val demoUser = UserEntity(
                fullName = "Sari Wijaya",
                email = demoEmail,
                passwordHash = PasswordHasher.hash("MasakApaDemo#2026")
            )
            val id = userDao.insert(demoUser).toInt()
            demoUser.copy(id = id)
        }
        sessionManager.saveSession(user.id, user.fullName, user.email)
        return Result.success(user)
    }

    suspend fun updateProfile(
        userId: Int,
        fullName: String,
        bio: String,
        avatarUri: String
    ) {
        val cleanName = fullName.trim()
        if (cleanName.isNotEmpty()) {
            userDao.updateFullName(userId, cleanName)
        }
        sessionManager.updateProfile(cleanName, bio, avatarUri)
    }

    fun logout() {
        sessionManager.clearSession()
    }
}
