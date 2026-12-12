package com.masakapa.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masakapa.app.data.local.RecipeJsonConverter
import com.masakapa.app.data.model.IngredientMatcher
import com.masakapa.app.data.model.RecipeWithMatch
import com.masakapa.app.data.preferences.SessionManager
import com.masakapa.app.data.preferences.UserSession
import com.masakapa.app.data.repository.PantryRepository
import com.masakapa.app.data.repository.RecipeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SavedFilter {
    ALL,
    FROM_PANTRY,
    UNDER_30
}

data class SavedUiState(
    val userSession: UserSession? = null,
    val searchQuery: String = "",
    val selectedFilter: SavedFilter = SavedFilter.ALL,
    val recipes: List<RecipeWithMatch> = emptyList(),
    val totalSavedCount: Int = 0,
    val inStockPantryCount: Int = 0
)

class SavedViewModel(
    private val recipeRepository: RecipeRepository,
    pantryRepository: PantryRepository,
    sessionManager: SessionManager
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(SavedFilter.ALL)

    val uiState: StateFlow<SavedUiState> = combine(
        recipeRepository.observeSavedRecipes(),
        pantryRepository.observeAllPantry(),
        searchQuery,
        selectedFilter,
        sessionManager.sessionFlow
    ) { savedRecipes, pantryItems, query, filter, session ->
        val matchedAll = savedRecipes.map { entity ->
            val ingredients = RecipeJsonConverter.fromIngredientsJson(entity.ingredientsJson)
            val steps = RecipeJsonConverter.fromStepsJson(entity.stepsJson)
            val matchInfo = IngredientMatcher.matchRecipe(ingredients, pantryItems)
            RecipeWithMatch(
                recipe = entity,
                ingredients = ingredients,
                steps = steps,
                matchInfo = matchInfo
            )
        }

        val q = query.trim().lowercase()
        val filtered = matchedAll.filter { item ->
            val matchesFilter = when (filter) {
                SavedFilter.ALL -> true
                SavedFilter.FROM_PANTRY -> item.matchInfo.matchedCount > 0
                SavedFilter.UNDER_30 -> item.recipe.cookingTimeMinutes <= 30
            }
            val matchesQuery = q.isEmpty() ||
                item.recipe.title.lowercase().contains(q) ||
                item.recipe.description.lowercase().contains(q) ||
                item.ingredients.any { it.name.lowercase().contains(q) }
            matchesFilter && matchesQuery
        }

        SavedUiState(
            userSession = session,
            searchQuery = query,
            selectedFilter = filter,
            recipes = filtered,
            totalSavedCount = savedRecipes.size,
            inStockPantryCount = pantryItems.count { !it.isOutOfStock }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavedUiState(userSession = sessionManager.sessionFlow.value)
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onFilterSelected(filter: SavedFilter) {
        selectedFilter.value = filter
    }

    fun unsaveRecipe(recipeId: Int) {
        viewModelScope.launch {
            recipeRepository.toggleBookmark(recipeId, currentlySaved = true)
        }
    }
}
