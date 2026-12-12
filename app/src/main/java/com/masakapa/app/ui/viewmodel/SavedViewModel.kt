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

enum class CollectionSourceTab(val label: String) {
    ALL("Semua"),
    MINE("Buatanku"),
    SAVED("Tersimpan")
}

enum class SavedFilter {
    ALL,
    FROM_PANTRY,
    UNDER_30,
    GLUTEN_FREE,
    VEGETARIAN,
    EASY,
    HARD
}

data class SavedUiState(
    val userSession: UserSession? = null,
    val sourceTab: CollectionSourceTab = CollectionSourceTab.ALL,
    val searchQuery: String = "",
    val selectedFilter: SavedFilter = SavedFilter.ALL,
    val myRecipes: List<RecipeWithMatch> = emptyList(),
    val savedRecipes: List<RecipeWithMatch> = emptyList(),
    val totalMyCount: Int = 0,
    val totalSavedCount: Int = 0,
    val inStockPantryCount: Int = 0
)

class SavedViewModel(
    private val recipeRepository: RecipeRepository,
    pantryRepository: PantryRepository,
    sessionManager: SessionManager
) : ViewModel() {

    private val sourceTab = MutableStateFlow(CollectionSourceTab.ALL)
    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(SavedFilter.ALL)

    val uiState: StateFlow<SavedUiState> = combine(
        recipeRepository.observeAllRecipes(),
        pantryRepository.observeAllPantry(),
        combine(sourceTab, searchQuery, selectedFilter) { tab, q, filter ->
            Triple(tab, q, filter)
        },
        sessionManager.sessionFlow
    ) { allRecipes, pantryItems, params, session ->
        val (tab, query, filter) = params
        val currentUserId = session?.userId ?: -1

        val matchedAll = allRecipes.map { entity ->
            val ingredients = RecipeJsonConverter.fromIngredientsJson(entity.ingredientsJson)
            val steps = RecipeJsonConverter.fromStepsJson(entity.stepsJson)
            val tags = RecipeJsonConverter.fromTagsJson(entity.tagsJson)
            val matchInfo = IngredientMatcher.matchRecipe(ingredients, pantryItems)
            RecipeWithMatch(
                recipe = entity,
                ingredients = ingredients,
                steps = steps,
                tags = tags,
                matchInfo = matchInfo
            )
        }

        val mineAll = matchedAll.filter { it.recipe.authorId != 0 && it.recipe.authorId == currentUserId }
        val savedAll = matchedAll.filter { it.recipe.isSaved }

        val q = query.trim().lowercase()
        fun matchesPredicate(item: RecipeWithMatch): Boolean {
            val matchesFilter = when (filter) {
                SavedFilter.ALL -> true
                SavedFilter.FROM_PANTRY -> item.matchInfo.matchedCount > 0
                SavedFilter.UNDER_30 -> item.recipe.cookingTimeMinutes <= 30
                SavedFilter.GLUTEN_FREE -> item.tags.any { it.equals("Bebas Gluten", ignoreCase = true) }
                SavedFilter.VEGETARIAN -> item.tags.any { it.equals("Vegetarian", ignoreCase = true) }
                SavedFilter.EASY -> item.tags.any { it.equals("Mudah", ignoreCase = true) }
                SavedFilter.HARD -> item.tags.any { it.equals("Sulit", ignoreCase = true) }
            }
            val matchesQuery = q.isEmpty() ||
                item.recipe.title.lowercase().contains(q) ||
                item.recipe.description.lowercase().contains(q) ||
                item.recipe.authorName.lowercase().contains(q) ||
                item.tags.any { it.lowercase().contains(q) } ||
                item.ingredients.any { it.name.lowercase().contains(q) }
            return matchesFilter && matchesQuery
        }

        SavedUiState(
            userSession = session,
            sourceTab = tab,
            searchQuery = query,
            selectedFilter = filter,
            myRecipes = mineAll.filter(::matchesPredicate),
            savedRecipes = savedAll.filter(::matchesPredicate),
            totalMyCount = mineAll.size,
            totalSavedCount = savedAll.size,
            inStockPantryCount = pantryItems.count { !it.isOutOfStock }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SavedUiState(userSession = sessionManager.sessionFlow.value)
    )

    fun onSourceTabSelected(tab: CollectionSourceTab) {
        sourceTab.value = tab
    }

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

    fun recordCookStart(recipeId: Int) {
        viewModelScope.launch {
            recipeRepository.incrementCookedCount(recipeId)
        }
    }
}
