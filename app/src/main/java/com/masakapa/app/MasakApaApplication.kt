package com.masakapa.app

import android.app.Application
import com.masakapa.app.data.local.DatabaseSeeder
import com.masakapa.app.data.local.MasakApaDatabase
import com.masakapa.app.data.preferences.SessionManager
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
    val authRepository: AuthRepository by lazy { AuthRepository(database.userDao(), sessionManager) }
    val recipeRepository: RecipeRepository by lazy { RecipeRepository(database.recipeDao()) }
    val pantryRepository: PantryRepository by lazy { PantryRepository(database.pantryDao()) }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            DatabaseSeeder.seedIfNeeded(database, sessionManager)
        }
    }
}
