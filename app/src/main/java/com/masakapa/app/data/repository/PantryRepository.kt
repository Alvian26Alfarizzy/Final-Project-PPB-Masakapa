package com.masakapa.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.masakapa.app.data.local.dao.PantryDao
import com.masakapa.app.data.local.entity.PantryIngredientEntity
import com.masakapa.app.data.preferences.SessionManager
import com.masakapa.app.data.remote.FirebaseSyncManager
import com.masakapa.app.data.remote.awaitTask
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class PantryRepository(
    private val pantryDao: PantryDao,
    private val sessionManager: SessionManager,
    private val scope: CoroutineScope,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun observeAllPantry(): Flow<List<PantryIngredientEntity>> = pantryDao.observeAll()

    fun observeInStockCount(): Flow<Int> = pantryDao.observeInStockCount()

    suspend fun addIngredient(item: PantryIngredientEntity): Long {
        val uid = sessionManager.sessionFlow.value?.firebaseUid.orEmpty()
        val generatedCloudId = if (uid.isNotBlank() && item.cloudId.isBlank()) {
            firestore.collection(FirebaseSyncManager.COLLECTION_USERS)
                .document(uid)
                .collection(FirebaseSyncManager.SUBCOLLECTION_PANTRY)
                .document()
                .id
        } else {
            item.cloudId
        }

        val withCloudId = item.copy(cloudId = generatedCloudId)
        val localId = pantryDao.insert(withCloudId)

        if (uid.isNotBlank() && generatedCloudId.isNotBlank()) {
            scope.launch {
                runCatching {
                    firestore.collection(FirebaseSyncManager.COLLECTION_USERS)
                        .document(uid)
                        .collection(FirebaseSyncManager.SUBCOLLECTION_PANTRY)
                        .document(generatedCloudId)
                        .set(FirebaseSyncManager.pantryToFirestoreMap(withCloudId))
                        .awaitTask()
                }
            }
        }
        return localId
    }

    suspend fun updateIngredient(item: PantryIngredientEntity) {
        val uid = sessionManager.sessionFlow.value?.firebaseUid.orEmpty()
        val resolvedCloudId = if (uid.isNotBlank() && item.cloudId.isBlank()) {
            firestore.collection(FirebaseSyncManager.COLLECTION_USERS)
                .document(uid)
                .collection(FirebaseSyncManager.SUBCOLLECTION_PANTRY)
                .document()
                .id
        } else {
            item.cloudId
        }
        val updated = item.copy(cloudId = resolvedCloudId)
        pantryDao.update(updated)

        if (uid.isNotBlank() && resolvedCloudId.isNotBlank()) {
            scope.launch {
                runCatching {
                    firestore.collection(FirebaseSyncManager.COLLECTION_USERS)
                        .document(uid)
                        .collection(FirebaseSyncManager.SUBCOLLECTION_PANTRY)
                        .document(resolvedCloudId)
                        .set(FirebaseSyncManager.pantryToFirestoreMap(updated), SetOptions.merge())
                        .awaitTask()
                }
            }
        }
    }

    suspend fun deleteIngredient(id: Int) {
        val existing = pantryDao.getById(id)
        pantryDao.deleteById(id)

        val uid = sessionManager.sessionFlow.value?.firebaseUid.orEmpty()
        val cloudId = existing?.cloudId.orEmpty()
        if (uid.isNotBlank() && cloudId.isNotBlank()) {
            scope.launch {
                runCatching {
                    firestore.collection(FirebaseSyncManager.COLLECTION_USERS)
                        .document(uid)
                        .collection(FirebaseSyncManager.SUBCOLLECTION_PANTRY)
                        .document(cloudId)
                        .delete()
                        .awaitTask()
                }
            }
        }
    }
}
