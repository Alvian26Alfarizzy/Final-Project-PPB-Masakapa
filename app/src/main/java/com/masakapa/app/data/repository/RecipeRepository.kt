package com.masakapa.app.data.repository

import android.content.Context
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.masakapa.app.data.local.LocalMediaStorage
import com.masakapa.app.data.local.RecipeJsonConverter
import com.masakapa.app.data.local.dao.RecipeDao
import com.masakapa.app.data.local.entity.RecipeEntity
import com.masakapa.app.data.preferences.SessionManager
import com.masakapa.app.data.remote.FirebaseSyncManager
import com.masakapa.app.data.remote.awaitTask
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class RecipeRepository(
    context: Context,
    private val recipeDao: RecipeDao,
    private val sessionManager: SessionManager,
    private val scope: CoroutineScope,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val appContext = context.applicationContext

    fun observeAllRecipes(): Flow<List<RecipeEntity>> = recipeDao.observeAll()

    fun observeSavedRecipes(): Flow<List<RecipeEntity>> = recipeDao.observeSaved()

    fun observeRecipesByAuthor(userId: Int): Flow<List<RecipeEntity>> =
        recipeDao.observeByAuthor(userId)

    fun observeRecipeById(id: Int): Flow<RecipeEntity?> = recipeDao.observeById(id)

    suspend fun getRecipeById(id: Int): RecipeEntity? = recipeDao.getById(id)

    /**
     * Resolves a shared deep-link key (`cloudId` or `local-<id>`) to a local Room recipe ID.
     * If the recipe is not yet cached locally, fetches it directly from Cloud Firestore.
     */
    suspend fun resolveLocalIdForDeepLink(recipeKey: String): Int? {
        val cleanKey = recipeKey.trim()
        if (cleanKey.isEmpty()) return null

        if (cleanKey.startsWith("local-")) {
            val localId = cleanKey.removePrefix("local-").toIntOrNull() ?: return null
            return recipeDao.getById(localId)?.id
        }

        recipeDao.getByCloudId(cleanKey)?.let { return it.id }

        // Not yet in local cache — fetch directly from Firestore
        return runCatching {
            val doc = firestore.collection(FirebaseSyncManager.COLLECTION_RECIPES)
                .document(cleanKey)
                .get()
                .awaitTask()
            if (!doc.exists()) return@runCatching null
            val title = doc.getString("title").orEmpty()
            if (title.isBlank()) return@runCatching null

            val session = sessionManager.sessionFlow.value
            val authorUid = doc.getString("authorUid").orEmpty()
            val localAuthorId = if (authorUid.isNotBlank() && authorUid == session?.firebaseUid) {
                session.userId
            } else {
                0
            }

            val existing = recipeDao.getByCloudId(doc.id)
            if (existing != null) return@runCatching existing.id

            val entity = RecipeEntity(
                title = title,
                description = doc.getString("description").orEmpty(),
                category = doc.getString("category").orEmpty().ifBlank { "Menu Harian" },
                cookingTimeMinutes = (doc.getLong("cookingTimeMinutes") ?: 20L).toInt(),
                servings = (doc.getLong("servings") ?: 2L).toInt(),
                rating = (doc.getDouble("rating") ?: 4.8).toFloat(),
                imageUrl = doc.getString("imageUrl").orEmpty().ifBlank { "local:salmon" },
                ingredientsJson = doc.getString("ingredientsJson").orEmpty().ifBlank { "[]" },
                stepsJson = doc.getString("stepsJson").orEmpty().ifBlank { "[]" },
                isSaved = false,
                isUserCreated = doc.getBoolean("isUserCreated") ?: authorUid.isNotBlank(),
                authorId = localAuthorId,
                authorName = doc.getString("authorName").orEmpty().ifBlank { "Chef MasakApa" },
                tagsJson = doc.getString("tagsJson").orEmpty().ifBlank { "[]" },
                cookedCount = (doc.getLong("cookedCount") ?: 1L).toInt(),
                youtubeUrl = doc.getString("youtubeUrl").orEmpty(),
                cloudId = doc.id,
                authorUid = authorUid
            )
            recipeDao.insert(entity).toInt()
        }.getOrNull()
    }

    suspend fun toggleBookmark(id: Int, currentlySaved: Boolean) {
        val newSaved = !currentlySaved
        recipeDao.updateSavedStatus(id = id, isSaved = newSaved)

        val existing = recipeDao.getById(id) ?: return
        val uid = sessionManager.sessionFlow.value?.firebaseUid.orEmpty()
        val cloudId = existing.cloudId
        if (uid.isNotBlank() && cloudId.isNotBlank()) {
            scope.launch {
                runCatching {
                    val savedRef = firestore.collection(FirebaseSyncManager.COLLECTION_USERS)
                        .document(uid)
                        .collection(FirebaseSyncManager.SUBCOLLECTION_SAVED)
                        .document(cloudId)
                    if (newSaved) {
                        savedRef.set(
                            mapOf(
                                "recipeCloudId" to cloudId,
                                "savedAt" to System.currentTimeMillis()
                            )
                        ).awaitTask()
                    } else {
                        savedRef.delete().awaitTask()
                    }
                }
            }
        }
    }

    suspend fun incrementCookedCount(id: Int) {
        recipeDao.incrementCookedCount(id)
        val existing = recipeDao.getById(id) ?: return
        val cloudId = existing.cloudId
        if (cloudId.isNotBlank()) {
            scope.launch {
                runCatching {
                    firestore.collection(FirebaseSyncManager.COLLECTION_RECIPES)
                        .document(cloudId)
                        .update("cookedCount", FieldValue.increment(1))
                        .awaitTask()
                }
            }
        }
    }

    suspend fun updateAuthorName(authorId: Int, authorUid: String, authorName: String) {
        recipeDao.updateAuthorName(authorId, authorName)
        if (authorUid.isNotBlank()) {
            recipeDao.updateAuthorNameByUid(authorUid, authorName)
            scope.launch {
                runCatching {
                    val querySnap = firestore.collection(FirebaseSyncManager.COLLECTION_RECIPES)
                        .whereEqualTo("authorUid", authorUid)
                        .get()
                        .awaitTask()
                    if (!querySnap.isEmpty) {
                        val batch = firestore.batch()
                        querySnap.documents.forEach { doc ->
                            batch.update(doc.reference, "authorName", authorName)
                        }
                        batch.commit().awaitTask()
                    }
                }
            }
        }
    }

    suspend fun saveRecipe(recipe: RecipeEntity): Long {
        val uid = sessionManager.sessionFlow.value?.firebaseUid.orEmpty()
        val docRef = firestore.collection(FirebaseSyncManager.COLLECTION_RECIPES).document()
        val cloudId = recipe.cloudId.ifBlank { docRef.id }
        val resolvedAuthorUid = recipe.authorUid.ifBlank { uid }

        val localEntity = recipe.copy(
            cloudId = cloudId,
            authorUid = resolvedAuthorUid
        )
        val localId = recipeDao.insert(localEntity)

        scope.launch {
            runCatching {
                val cloudReady = prepareRecipeForCloud(localEntity)
                firestore.collection(FirebaseSyncManager.COLLECTION_RECIPES)
                    .document(cloudId)
                    .set(FirebaseSyncManager.recipeToFirestoreMap(cloudReady))
                    .awaitTask()

                if (uid.isNotBlank() && localEntity.isSaved) {
                    firestore.collection(FirebaseSyncManager.COLLECTION_USERS)
                        .document(uid)
                        .collection(FirebaseSyncManager.SUBCOLLECTION_SAVED)
                        .document(cloudId)
                        .set(
                            mapOf(
                                "recipeCloudId" to cloudId,
                                "savedAt" to System.currentTimeMillis()
                            )
                        )
                        .awaitTask()
                }
            }
        }

        return localId
    }

    suspend fun updateRecipe(recipe: RecipeEntity) {
        val session = sessionManager.sessionFlow.value
        if (!recipe.isOwnedBy(session)) return

        val uid = session?.firebaseUid.orEmpty()
        val cloudId = recipe.cloudId.ifBlank {
            firestore.collection(FirebaseSyncManager.COLLECTION_RECIPES).document().id
        }
        val updatedLocal = recipe.copy(
            cloudId = cloudId,
            authorUid = recipe.authorUid.ifBlank { uid }
        )
        recipeDao.update(updatedLocal)

        scope.launch {
            runCatching {
                val cloudReady = prepareRecipeForCloud(updatedLocal)
                firestore.collection(FirebaseSyncManager.COLLECTION_RECIPES)
                    .document(cloudId)
                    .set(FirebaseSyncManager.recipeToFirestoreMap(cloudReady), SetOptions.merge())
                    .awaitTask()
            }
        }
    }

    suspend fun deleteRecipe(id: Int) {
        val existing = recipeDao.getById(id) ?: return
        val session = sessionManager.sessionFlow.value
        if (!existing.isOwnedBy(session)) return

        recipeDao.deleteById(id)
        val cloudId = existing.cloudId
        val uid = session?.firebaseUid.orEmpty()
        if (cloudId.isNotBlank()) {
            scope.launch {
                runCatching {
                    firestore.collection(FirebaseSyncManager.COLLECTION_RECIPES)
                        .document(cloudId)
                        .delete()
                        .awaitTask()
                    if (uid.isNotBlank()) {
                        firestore.collection(FirebaseSyncManager.COLLECTION_USERS)
                            .document(uid)
                            .collection(FirebaseSyncManager.SUBCOLLECTION_SAVED)
                            .document(cloudId)
                            .delete()
                            .awaitTask()
                    }
                }
            }
        }
    }

    /**
     * Converts local `file://` image attachments into compact Base64 data URIs while keeping
     * the total Firestore document well below the 1 MiB limit.
     */
    private fun prepareRecipeForCloud(recipe: RecipeEntity): RecipeEntity {
        val encodedCover = LocalMediaStorage.encodeImageForCloudSync(
            context = appContext,
            uriOrKey = recipe.imageUrl,
            maxDimensionPx = 560,
            maxBytes = 48_000
        ).ifBlank { "local:salmon" }

        var remainingPayloadBudget = 550_000 - encodedCover.length

        val cloudIngredients = RecipeJsonConverter.fromIngredientsJson(recipe.ingredientsJson)
            .map { ing ->
                if (ing.imageUri.isBlank() || remainingPayloadBudget < 25_000) {
                    if (ing.imageUri.startsWith("file://") || ing.imageUri.startsWith("content://")) {
                        ing.copy(imageUri = "")
                    } else {
                        ing
                    }
                } else {
                    val encoded = LocalMediaStorage.encodeImageForCloudSync(
                        context = appContext,
                        uriOrKey = ing.imageUri,
                        maxDimensionPx = 180,
                        maxBytes = 16_000
                    )
                    if (encoded.length <= remainingPayloadBudget) {
                        remainingPayloadBudget -= encoded.length
                        ing.copy(imageUri = encoded)
                    } else {
                        ing.copy(imageUri = "")
                    }
                }
            }

        val cloudSteps = RecipeJsonConverter.fromStepsJson(recipe.stepsJson)
            .map { step ->
                when {
                    step.mediaUri.isBlank() -> step
                    step.mediaType == "video" -> {
                        // Raw local videos stay on creator's device; omit file:// path from cloud doc
                        if (step.mediaUri.startsWith("file://") || step.mediaUri.startsWith("content://")) {
                            step.copy(mediaUri = "", mediaType = "")
                        } else {
                            step
                        }
                    }
                    remainingPayloadBudget >= 45_000 -> {
                        val encoded = LocalMediaStorage.encodeImageForCloudSync(
                            context = appContext,
                            uriOrKey = step.mediaUri,
                            maxDimensionPx = 500,
                            maxBytes = 40_000
                        )
                        if (encoded.isNotBlank() && encoded.length <= remainingPayloadBudget) {
                            remainingPayloadBudget -= encoded.length
                            step.copy(mediaUri = encoded, mediaType = "image")
                        } else {
                            step.copy(mediaUri = "", mediaType = "")
                        }
                    }
                    else -> step.copy(mediaUri = "", mediaType = "")
                }
            }

        return recipe.copy(
            imageUrl = encodedCover,
            ingredientsJson = RecipeJsonConverter.toIngredientsJson(cloudIngredients),
            stepsJson = RecipeJsonConverter.toStepsJson(cloudSteps)
        )
    }
}
