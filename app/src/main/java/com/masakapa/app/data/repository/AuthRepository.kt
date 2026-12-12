package com.masakapa.app.data.repository

import android.content.Context
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.masakapa.app.data.local.LocalMediaStorage
import com.masakapa.app.data.local.dao.UserDao
import com.masakapa.app.data.local.entity.UserEntity
import com.masakapa.app.data.model.PasswordHasher
import com.masakapa.app.data.preferences.SessionManager
import com.masakapa.app.data.preferences.UserSession
import com.masakapa.app.data.remote.FirebaseSyncManager
import com.masakapa.app.data.remote.awaitTask
import kotlinx.coroutines.flow.StateFlow

class AuthRepository(
    context: Context,
    private val userDao: UserDao,
    private val sessionManager: SessionManager,
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val appContext = context.applicationContext
    val currentSessionFlow: StateFlow<UserSession?> = sessionManager.sessionFlow

    init {
        val cachedSession = sessionManager.sessionFlow.value
        val fbUser = firebaseAuth.currentUser
        if (cachedSession != null && fbUser == null) {
            sessionManager.clearSession()
        }
    }

    suspend fun register(fullName: String, email: String, password: String): Result<UserEntity> {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()

        return try {
            val authResult = firebaseAuth.createUserWithEmailAndPassword(cleanEmail, password).awaitTask()
            val fbUser = authResult.user
                ?: return Result.failure(IllegalStateException("Gagal membuat akun di server."))

            runCatching {
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                fbUser.updateProfile(profileUpdates).awaitTask()
            }

            val now = System.currentTimeMillis()
            val userDoc = mapOf(
                "uid" to fbUser.uid,
                "fullName" to cleanName,
                "email" to cleanEmail,
                "bio" to DEFAULT_BIO,
                "avatarData" to "",
                "pantrySeeded" to false,
                "bookmarksSeeded" to false,
                "createdAt" to now
            )
            runCatching {
                firestore.collection(FirebaseSyncManager.COLLECTION_USERS)
                    .document(fbUser.uid)
                    .set(userDoc, SetOptions.merge())
                    .awaitTask()
            }

            val savedLocal = upsertLocalUser(cleanName, cleanEmail, password)
            sessionManager.saveSession(
                userId = savedLocal.id,
                fullName = cleanName,
                email = cleanEmail,
                firebaseUid = fbUser.uid,
                bio = DEFAULT_BIO,
                avatarUri = ""
            )
            Result.success(savedLocal)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(mapFirebaseAuthError(e)))
        }
    }

    suspend fun login(email: String, password: String): Result<UserEntity> {
        val cleanEmail = email.trim().lowercase()

        return try {
            val authResult = firebaseAuth.signInWithEmailAndPassword(cleanEmail, password).awaitTask()
            val fbUser = authResult.user
                ?: return Result.failure(IllegalStateException("Gagal masuk ke akun."))

            val userRef = firestore.collection(FirebaseSyncManager.COLLECTION_USERS).document(fbUser.uid)
            val snap = runCatching { userRef.get().awaitTask() }.getOrNull()

            val resolvedName = snap?.getString("fullName")?.takeIf { it.isNotBlank() }
                ?: fbUser.displayName?.takeIf { it.isNotBlank() }
                ?: cleanEmail.substringBefore('@').replaceFirstChar { it.uppercase() }
            val resolvedBio = snap?.getString("bio")?.takeIf { it.isNotBlank() } ?: DEFAULT_BIO
            val resolvedAvatar = snap?.getString("avatarData").orEmpty()

            if (snap == null || !snap.exists()) {
                runCatching {
                    userRef.set(
                        mapOf(
                            "uid" to fbUser.uid,
                            "fullName" to resolvedName,
                            "email" to cleanEmail,
                            "bio" to resolvedBio,
                            "avatarData" to resolvedAvatar,
                            "createdAt" to System.currentTimeMillis()
                        ),
                        SetOptions.merge()
                    ).awaitTask()
                }
            }

            val savedLocal = upsertLocalUser(resolvedName, cleanEmail, password)
            sessionManager.saveSession(
                userId = savedLocal.id,
                fullName = resolvedName,
                email = cleanEmail,
                firebaseUid = fbUser.uid,
                bio = resolvedBio,
                avatarUri = resolvedAvatar
            )
            Result.success(savedLocal)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(mapFirebaseAuthError(e)))
        }
    }

    suspend fun loginWithGoogleDemo(): Result<UserEntity> {
        val demoEmail = "sari.wijaya@masakapa.id"
        val demoPass = "MasakApaDemo#2026"
        val loginAttempt = login(demoEmail, demoPass)
        if (loginAttempt.isSuccess) return loginAttempt
        return register("Sari Wijaya", demoEmail, demoPass)
    }

    suspend fun updateProfile(
        userId: Int,
        fullName: String,
        bio: String,
        avatarUri: String
    ) {
        val cleanName = fullName.trim()
        val cleanBio = bio.trim().ifEmpty { DEFAULT_BIO }
        val encodedAvatar = LocalMediaStorage.encodeImageForCloudSync(
            context = appContext,
            uriOrKey = avatarUri,
            maxDimensionPx = 220,
            maxBytes = 28_000
        )
        val finalAvatar = encodedAvatar.ifBlank { avatarUri }

        if (cleanName.isNotEmpty()) {
            userDao.updateFullName(userId, cleanName)
        }
        sessionManager.updateProfile(cleanName, cleanBio, finalAvatar)

        val uid = sessionManager.sessionFlow.value?.firebaseUid.orEmpty()
        if (uid.isNotBlank()) {
            runCatching {
                if (cleanName.isNotEmpty()) {
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(cleanName)
                        .build()
                    firebaseAuth.currentUser?.updateProfile(profileUpdates)?.awaitTask()
                }
                val payload = mutableMapOf<String, Any>(
                    "fullName" to cleanName.ifEmpty {
                        sessionManager.sessionFlow.value?.fullName ?: "Koki MasakApa"
                    },
                    "bio" to cleanBio
                )
                if (encodedAvatar.isNotBlank() || avatarUri.isEmpty()) {
                    payload["avatarData"] = encodedAvatar
                }
                firestore.collection(FirebaseSyncManager.COLLECTION_USERS)
                    .document(uid)
                    .set(payload, SetOptions.merge())
                    .awaitTask()
            }
        }
    }

    fun logout() {
        runCatching { firebaseAuth.signOut() }
        sessionManager.clearSession()
    }

    private suspend fun upsertLocalUser(
        fullName: String,
        email: String,
        password: String
    ): UserEntity {
        val existing = userDao.getByEmail(email)
        return if (existing != null) {
            if (existing.fullName != fullName) {
                userDao.updateFullName(existing.id, fullName)
            }
            existing.copy(fullName = fullName)
        } else {
            val entity = UserEntity(
                fullName = fullName,
                email = email,
                passwordHash = PasswordHasher.hash(password)
            )
            val newId = userDao.insert(entity).toInt()
            entity.copy(id = newId)
        }
    }

    private fun mapFirebaseAuthError(e: Exception): String = when (e) {
        is FirebaseAuthUserCollisionException ->
            "Email sudah terdaftar. Silakan masuk dengan akun tersebut."
        is FirebaseAuthWeakPasswordException ->
            "Kata sandi terlalu lemah. Gunakan minimal 8 karakter."
        is FirebaseAuthInvalidUserException ->
            "Akun tidak ditemukan. Periksa email atau daftar akun baru."
        is FirebaseAuthInvalidCredentialsException ->
            "Email atau kata sandi salah. Silakan periksa kembali."
        is FirebaseNetworkException ->
            "Tidak dapat terhubung ke internet. Periksa jaringan Anda."
        else -> e.localizedMessage ?: "Terjadi kesalahan autentikasi Firebase."
    }

    companion object {
        private const val DEFAULT_BIO =
            "Suka bereksperimen dengan resep cepat dan bahan segar yang ada di kulkas."
    }
}
