package com.masakapa.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.masakapa.app.MasakApaApplication

class MasakApaViewModelFactory(
    private val app: MasakApaApplication,
    private val recipeId: Int? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(ThemeViewModel::class.java) ->
                ThemeViewModel(app.sessionManager) as T

            modelClass.isAssignableFrom(AuthViewModel::class.java) ->
                AuthViewModel(app.authRepository) as T

            modelClass.isAssignableFrom(HomeViewModel::class.java) ->
                HomeViewModel(app.recipeRepository, app.pantryRepository, app.sessionManager) as T

            modelClass.isAssignableFrom(RecipeDetailViewModel::class.java) ->
                RecipeDetailViewModel(
                    recipeId = recipeId ?: 0,
                    recipeRepository = app.recipeRepository,
                    pantryRepository = app.pantryRepository,
                    sessionManager = app.sessionManager
                ) as T

            modelClass.isAssignableFrom(PantryViewModel::class.java) ->
                PantryViewModel(app.pantryRepository, app.sessionManager) as T

            modelClass.isAssignableFrom(SavedViewModel::class.java) ->
                SavedViewModel(app.recipeRepository, app.pantryRepository, app.sessionManager) as T

            modelClass.isAssignableFrom(RecipeFormViewModel::class.java) ->
                RecipeFormViewModel(
                    recipeId = recipeId,
                    recipeRepository = app.recipeRepository,
                    pantryRepository = app.pantryRepository,
                    sessionManager = app.sessionManager
                ) as T

            modelClass.isAssignableFrom(ProfileViewModel::class.java) ->
                ProfileViewModel(
                    authRepository = app.authRepository,
                    recipeRepository = app.recipeRepository,
                    pantryRepository = app.pantryRepository,
                    sessionManager = app.sessionManager
                ) as T

            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
