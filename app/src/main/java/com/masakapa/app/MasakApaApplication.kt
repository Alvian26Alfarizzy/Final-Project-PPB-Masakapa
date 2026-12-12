package com.masakapa.app

import android.app.Application
import com.masakapa.app.data.local.DatabaseSeeder
import com.masakapa.app.data.local.MasakApaDatabase
import com.masakapa.app.data.preferences.SessionManager
import com.masakapa.app.data.remote.FirebaseSyncManager
import com.masakapa.app.data.repository.AuthRepository
import com.masakapa.app.data.repository.PantryRepository
import com.masakapa.app.data.repository.RecipeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MasakApaApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: MasakApaDatabase by lazy { MasakApaDatabase.getInstance(this) }
    val sessionManager: SessionManager by lazy { SessionManager(this) }
    val authRepository: AuthRepository by lazy {
        AuthRepository(this, database.userDao(), sessionManager)
    }
    val recipeRepository: RecipeRepository by lazy {
        RecipeRepository(this, database.recipeDao(), sessionManager, appScope)
    }
    val pantryRepository: PantryRepository by lazy {
        PantryRepository(database.pantryDao(), sessionManager, appScope)
    }
    val firebaseSyncManager: FirebaseSyncManager by lazy {
        FirebaseSyncManager(database, sessionManager, appScope)
    }

    override fun onCreate() {
        super.onCreate()
        // Force AuthRepository init check early so stale pre-Firebase sessions clear cleanly
        authRepository
        appScope.launch {
            DatabaseSeeder.seedIfNeeded(database, sessionManager)
            firebaseSyncManager.start()
        }
    }
}
