package com.masakapa.app.data.remote

import android.net.Uri
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.masakapa.app.data.local.DatabaseSeeder
import com.masakapa.app.data.local.MasakApaDatabase
import com.masakapa.app.data.local.RecipeJsonConverter
import com.masakapa.app.data.local.entity.PantryIngredientEntity
import com.masakapa.app.data.local.entity.RecipeEntity
import com.masakapa.app.data.preferences.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task ->
        if (task.isSuccessful) {
            @Suppress("UNCHECKED_CAST")
            cont.resume(task.result as T)
        } else if (task.isCanceled) {
            cont.cancel()
        } else {
            cont.resumeWithException(task.exception ?: RuntimeException("Operasi Firebase gagal"))
        }
    }
}

/**
 * Coordinates real-time bidirectional synchronization between Cloud Firestore and local Room tables:
 * - `recipes/{cloudId}`: Global public recipes shared live across all app installations.
 * - `users/{uid}/saved_recipes/{recipeCloudId}`: Per-account bookmarked recipes.
 * - `users/{uid}/pantry_ingredients/{pantryCloudId}`: Per-account pantry inventory.
 * - `users/{uid}`: Per-account profile details (name, bio, compressed avatar).
 */
class FirebaseSyncManager(
    private val database: MasakApaDatabase,
    private val sessionManager: SessionManager,
    private val scope: CoroutineScope,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val syncMutex = Mutex()

    private var recipesListener: ListenerRegistration? = null
    private var savedListener: ListenerRegistration? = null
    private var pantryListener: ListenerRegistration? = null
    private var profileListener: ListenerRegistration? = null

    @Volatile
    private var activeUid: String = ""

    @Volatile
    private var currentSavedCloudIds: Set<String> = emptySet()

    fun start() {
        scope.launch {
            seedGlobalRecipesIfMissing()
            attachGlobalRecipesListener()
        }
        scope.launch {
            sessionManager.sessionFlow
                .map { it?.firebaseUid.orEmpty() }
                .distinctUntilChanged()
                .collect { uid ->
                    onUserUidChanged(uid)
                }
        }
    }

    private suspend fun seedGlobalRecipesIfMissing() {
        runCatching {
            val recipesCol = firestore.collection(COLLECTION_RECIPES)
            val probe = recipesCol.document("seed_pad_thai_udang").get().awaitTask()
            if (!probe.exists()) {
                val batch = firestore.batch()
                val now = System.currentTimeMillis()
                DatabaseSeeder.defaultRecipes().forEachIndexed { index, recipe ->
                    val docId = recipe.cloudId.ifBlank { "seed_${index + 1}" }
                    val docRef = recipesCol.document(docId)
                    batch.set(docRef, recipeToFirestoreMap(recipe.copy(cloudId = docId), createdAt = now + index), SetOptions.merge())
                }
                batch.commit().awaitTask()
            }
        }
    }

    private fun attachGlobalRecipesListener() {
        recipesListener?.remove()
        recipesListener = firestore.collection(COLLECTION_RECIPES)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val docs = snapshot.documents
                val fromCache = snapshot.metadata.isFromCache
                scope.launch {
                    syncMutex.withLock {
                        reconcileRecipesFromCloud(docs, fromCache)
                    }
                }
            }
    }

    private suspend fun onUserUidChanged(uid: String) {
        savedListener?.remove()
        pantryListener?.remove()
        profileListener?.remove()
        savedListener = null
        pantryListener = null
        profileListener = null
        activeUid = uid

        if (uid.isBlank()) {
            currentSavedCloudIds = emptySet()
            syncMutex.withLock {
                database.pantryDao().clearAll()
                database.recipeDao().clearAllSavedFlags()
            }
            return
        }

        ensureUserCloudDataSeeded(uid)
        attachUserListeners(uid)
    }

    suspend fun ensureUserCloudDataSeeded(uid: String) {
        if (uid.isBlank()) return
        runCatching {
            val userRef = firestore.collection(COLLECTION_USERS).document(uid)
            val snap = userRef.get().awaitTask()
            val pantrySeeded = snap.getBoolean("pantrySeeded") == true
            val bookmarksSeeded = snap.getBoolean("bookmarksSeeded") == true
            if (pantrySeeded && bookmarksSeeded) return@runCatching

            val batch = firestore.batch()
            val now = System.currentTimeMillis()

            if (!pantrySeeded) {
                val pantryCol = userRef.collection(SUBCOLLECTION_PANTRY)
                DatabaseSeeder.defaultPantryIngredients().forEachIndexed { idx, item ->
                    val cid = item.cloudId.ifBlank { "seed_pantry_${idx + 1}" }
                    batch.set(
                        pantryCol.document(cid),
                        pantryToFirestoreMap(item.copy(cloudId = cid), updatedAt = now + idx),
                        SetOptions.merge()
                    )
                }
            }

            if (!bookmarksSeeded) {
                val savedCol = userRef.collection(SUBCOLLECTION_SAVED)
                DatabaseSeeder.DEFAULT_SAVED_RECIPE_CLOUD_IDS.forEach { recipeCloudId ->
                    batch.set(
                        savedCol.document(recipeCloudId),
                        mapOf("recipeCloudId" to recipeCloudId, "savedAt" to now),
                        SetOptions.merge()
                    )
                }
            }

            batch.set(
                userRef,
                mapOf("pantrySeeded" to true, "bookmarksSeeded" to true),
                SetOptions.merge()
            )
            batch.commit().awaitTask()
        }
    }

    private fun attachUserListeners(uid: String) {
        val userRef = firestore.collection(COLLECTION_USERS).document(uid)

        savedListener = userRef.collection(SUBCOLLECTION_SAVED)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || activeUid != uid) return@addSnapshotListener
                val savedIds = snapshot.documents.map { it.id }.toSet()
                currentSavedCloudIds = savedIds
                scope.launch {
                    syncMutex.withLock {
                        val recipeDao = database.recipeDao()
                        recipeDao.clearAllSavedFlags()
                        if (savedIds.isNotEmpty()) {
                            recipeDao.markSavedByCloudIds(savedIds.toList())
                        }
                    }
                }
            }

        pantryListener = userRef.collection(SUBCOLLECTION_PANTRY)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || activeUid != uid) return@addSnapshotListener
                val docs = snapshot.documents
                val fromCache = snapshot.metadata.isFromCache
                scope.launch {
                    syncMutex.withLock {
                        reconcilePantryFromCloud(docs, fromCache)
                    }
                }
            }

        profileListener = userRef.addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null || !snapshot.exists() || activeUid != uid) return@addSnapshotListener
            val session = sessionManager.sessionFlow.value ?: return@addSnapshotListener
            if (session.firebaseUid != uid) return@addSnapshotListener

            val remoteName = snapshot.getString("fullName").orEmpty().ifBlank { session.fullName }
            val remoteBio = snapshot.getString("bio").orEmpty().ifBlank { session.bio }
            val remoteAvatar = snapshot.getString("avatarData").orEmpty().ifBlank { session.avatarUri }

            if (remoteName != session.fullName || remoteBio != session.bio ||
                (remoteAvatar.isNotBlank() && remoteAvatar != session.avatarUri)
            ) {
                sessionManager.updateProfile(remoteName, remoteBio, remoteAvatar)
            }
        }
    }

    private suspend fun reconcileRecipesFromCloud(
        docs: List<DocumentSnapshot>,
        fromCache: Boolean
    ) {
        if (docs.isEmpty() && fromCache) return
        val recipeDao = database.recipeDao()
        val session = sessionManager.sessionFlow.value
        val activeCloudIds = mutableListOf<String>()

        for (doc in docs) {
            val cloudId = doc.id
            val title = doc.getString("title").orEmpty()
            if (title.isBlank()) continue
            activeCloudIds.add(cloudId)

            val existing = recipeDao.getByCloudId(cloudId)
            val authorUid = doc.getString("authorUid").orEmpty()
            val localAuthorId = if (authorUid.isNotBlank() && authorUid == session?.firebaseUid) {
                session.userId
            } else {
                0
            }
            val isSaved = if (activeUid.isNotBlank()) {
                cloudId in currentSavedCloudIds
            } else {
                existing?.isSaved ?: false
            }

            val remoteStepsJson = doc.getString("stepsJson").orEmpty().ifBlank { "[]" }
            val mergedStepsJson = mergeLocalVideoStepsIfPresent(existing?.stepsJson, remoteStepsJson)

            val mapped = RecipeEntity(
                id = existing?.id ?: 0,
                title = title,
                description = doc.getString("description").orEmpty(),
                category = doc.getString("category").orEmpty().ifBlank { "Menu Harian" },
                cookingTimeMinutes = (doc.getLong("cookingTimeMinutes") ?: 20L).toInt(),
                servings = (doc.getLong("servings") ?: 2L).toInt(),
                rating = (doc.getDouble("rating") ?: 4.8).toFloat(),
                imageUrl = doc.getString("imageUrl").orEmpty().ifBlank { "local:salmon" },
                ingredientsJson = doc.getString("ingredientsJson").orEmpty().ifBlank { "[]" },
                stepsJson = mergedStepsJson,
                isSaved = isSaved,
                isUserCreated = doc.getBoolean("isUserCreated") ?: authorUid.isNotBlank(),
                authorId = localAuthorId,
                authorName = doc.getString("authorName").orEmpty().ifBlank { "Chef MasakApa" },
                tagsJson = doc.getString("tagsJson").orEmpty().ifBlank { "[]" },
                cookedCount = (doc.getLong("cookedCount") ?: 1L).toInt(),
                youtubeUrl = doc.getString("youtubeUrl").orEmpty(),
                cloudId = cloudId,
                authorUid = authorUid
            )

            if (existing == null) {
                recipeDao.insert(mapped)
            } else if (existing != mapped) {
                recipeDao.update(mapped)
            }
        }

        if (activeCloudIds.isNotEmpty()) {
            recipeDao.deleteMissingCloudRecipes(activeCloudIds)
        } else if (!fromCache) {
            recipeDao.deleteAllCloudRecipes()
        }
    }

    /**
     * Preserves local `.mp4` step video file URIs on the creator's own device when those files
     * still exist locally, since multi-MB raw videos are not embedded in Firestore documents.
     */
    private fun mergeLocalVideoStepsIfPresent(
        existingStepsJson: String?,
        remoteStepsJson: String
    ): String {
        if (existingStepsJson.isNullOrBlank()) return remoteStepsJson
        return runCatching {
            val localSteps = RecipeJsonConverter.fromStepsJson(existingStepsJson)
            val hasLocalVideo = localSteps.any { it.mediaType == "video" && it.mediaUri.startsWith("file://") }
            if (!hasLocalVideo) return@runCatching remoteStepsJson

            val remoteSteps = RecipeJsonConverter.fromStepsJson(remoteStepsJson)
            val merged = remoteSteps.mapIndexed { idx, remoteStep ->
                val localMatch = localSteps.getOrNull(idx)
                if (remoteStep.mediaUri.isBlank() &&
                    localMatch != null &&
                    localMatch.mediaType == "video" &&
                    localMatch.mediaUri.startsWith("file://")
                ) {
                    val fileExists = Uri.parse(localMatch.mediaUri).path?.let { File(it).exists() } == true
                    if (fileExists) {
                        remoteStep.copy(mediaUri = localMatch.mediaUri, mediaType = "video")
                    } else {
                        remoteStep
                    }
                } else {
                    remoteStep
                }
            }
            RecipeJsonConverter.toStepsJson(merged)
        }.getOrDefault(remoteStepsJson)
    }

    private suspend fun reconcilePantryFromCloud(
        docs: List<DocumentSnapshot>,
        fromCache: Boolean
    ) {
        if (docs.isEmpty() && fromCache) return
        val pantryDao = database.pantryDao()
        val activeCloudIds = mutableListOf<String>()

        for (doc in docs) {
            val cloudId = doc.id
            val name = doc.getString("name").orEmpty()
            if (name.isBlank()) continue
            activeCloudIds.add(cloudId)

            val existing = pantryDao.getByCloudId(cloudId)
            val mapped = PantryIngredientEntity(
                id = existing?.id ?: 0,
                name = name,
                quantity = doc.getString("quantity").orEmpty().ifBlank { "Secukupnya" },
                category = doc.getString("category").orEmpty().ifBlank { "Bahan Pokok" },
                isOutOfStock = doc.getBoolean("isOutOfStock") ?: false,
                iconType = doc.getString("iconType").orEmpty().ifBlank { "default" },
                cloudId = cloudId
            )

            if (existing == null) {
                pantryDao.insert(mapped)
            } else if (existing != mapped) {
                pantryDao.update(mapped)
            }
        }

        if (activeCloudIds.isNotEmpty()) {
            pantryDao.deleteMissingCloudItems(activeCloudIds)
        } else if (!fromCache) {
            pantryDao.clearAll()
        }
    }

    companion object {
        const val COLLECTION_USERS = "users"
        const val COLLECTION_RECIPES = "recipes"
        const val SUBCOLLECTION_SAVED = "saved_recipes"
        const val SUBCOLLECTION_PANTRY = "pantry_ingredients"

        fun recipeToFirestoreMap(
            recipe: RecipeEntity,
            createdAt: Long = System.currentTimeMillis()
        ): Map<String, Any> = mapOf(
            "cloudId" to recipe.cloudId,
            "title" to recipe.title,
            "description" to recipe.description,
            "category" to recipe.category,
            "cookingTimeMinutes" to recipe.cookingTimeMinutes,
            "servings" to recipe.servings,
            "rating" to recipe.rating.toDouble(),
            "imageUrl" to recipe.imageUrl,
            "youtubeUrl" to recipe.youtubeUrl,
            "ingredientsJson" to recipe.ingredientsJson,
            "stepsJson" to recipe.stepsJson,
            "isUserCreated" to recipe.isUserCreated,
            "authorUid" to recipe.authorUid,
            "authorName" to recipe.authorName,
            "tagsJson" to recipe.tagsJson,
            "cookedCount" to recipe.cookedCount,
            "createdAt" to createdAt
        )

        fun pantryToFirestoreMap(
            item: PantryIngredientEntity,
            updatedAt: Long = System.currentTimeMillis()
        ): Map<String, Any> = mapOf(
            "cloudId" to item.cloudId,
            "name" to item.name,
            "quantity" to item.quantity,
            "category" to item.category,
            "isOutOfStock" to item.isOutOfStock,
            "iconType" to item.iconType,
            "updatedAt" to updatedAt
        )
    }
}
