package com.masakapa.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masakapa.app.data.local.RecipeJsonConverter
import com.masakapa.app.data.model.IngredientMatcher
import com.masakapa.app.data.model.RecipeWithMatch
import com.masakapa.app.data.preferences.SessionManager
import com.masakapa.app.data.preferences.UserSession
import com.masakapa.app.data.repository.AuthRepository
import com.masakapa.app.data.repository.PantryRepository
import com.masakapa.app.data.repository.RecipeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val session: UserSession? = null,
    val createdRecipes: List<RecipeWithMatch> = emptyList(),
    val createdCount: Int = 0,
    val savedCount: Int = 0,
    val pantryCount: Int = 0,
    val unitPreference: String = "Metrik"
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val recipeRepository: RecipeRepository,
    pantryRepository: PantryRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = combine(
        sessionManager.sessionFlow,
        sessionManager.unitPreferenceFlow,
        recipeRepository.observeAllRecipes(),
        pantryRepository.observeAllPantry()
    ) { session, unitPref, allRecipes, pantryItems ->
        val userId = session?.userId ?: -1
        val created = allRecipes
            .filter { it.authorId != 0 && it.authorId == userId }
            .map { entity ->
                val ingredients = RecipeJsonConverter.fromIngredientsJson(entity.ingredientsJson)
                val steps = RecipeJsonConverter.fromStepsJson(entity.stepsJson)
                val tags = RecipeJsonConverter.fromTagsJson(entity.tagsJson)
                val matchInfo = IngredientMatcher.matchRecipe(ingredients, pantryItems)
                RecipeWithMatch(entity, ingredients, steps, tags, matchInfo)
            }

        ProfileUiState(
            session = session,
            createdRecipes = created,
            createdCount = created.size,
            savedCount = allRecipes.count { it.isSaved },
            pantryCount = pantryItems.count { !it.isOutOfStock },
            unitPreference = unitPref
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState(
            session = sessionManager.sessionFlow.value,
            unitPreference = sessionManager.unitPreferenceFlow.value
        )
    )

    fun saveProfile(fullName: String, bio: String, avatarUri: String) {
        val current = sessionManager.sessionFlow.value ?: return
        viewModelScope.launch {
            authRepository.updateProfile(current.userId, fullName, bio, avatarUri)
            val cleanName = fullName.trim()
            if (cleanName.isNotEmpty()) {
                recipeRepository.updateAuthorName(current.userId, cleanName)
            }
        }
    }

    fun toggleUnitPreference() {
        sessionManager.toggleUnitPreference()
    }
}
