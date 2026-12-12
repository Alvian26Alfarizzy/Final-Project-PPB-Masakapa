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

enum class HomeFilter(val label: String) {
    ALL("Semua Resep"),
    FROM_PANTRY("Dari Bahan-bahanku"),
    UNDER_30("Di Bawah 30 mnt"),
    GLUTEN_FREE("Bebas Gluten"),
    VEGETARIAN("Vegetarian"),
    MEAT("Daging"),
    VEGETABLES("Sayuran"),
    EASY("Mudah"),
    HARD("Sulit")
}

data class HomeUiState(
    val userSession: UserSession? = null,
    val searchQuery: String = "",
    val selectedFilter: HomeFilter = HomeFilter.ALL,
    val featuredRecipes: List<RecipeWithMatch> = emptyList(),
    val exploreRecipes: List<RecipeWithMatch> = emptyList(),
    val allRecipeCount: Int = 0,
    val savedRecipeCount: Int = 0,
    val inStockPantryCount: Int = 0
)

class HomeViewModel(
    private val recipeRepository: RecipeRepository,
    pantryRepository: PantryRepository,
    sessionManager: SessionManager
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(HomeFilter.ALL)

    val uiState: StateFlow<HomeUiState> = combine(
        recipeRepository.observeAllRecipes(),
        pantryRepository.observeAllPantry(),
        searchQuery,
        selectedFilter,
        sessionManager.sessionFlow
    ) { recipes, pantryItems, query, filter, session ->
        val matchedAll = recipes.map { entity ->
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

        val q = query.trim().lowercase()
        val filtered = matchedAll.filter { item ->
            val matchesFilter = when (filter) {
                HomeFilter.ALL -> true
                HomeFilter.FROM_PANTRY -> item.matchInfo.matchedCount > 0
                HomeFilter.UNDER_30 -> item.recipe.cookingTimeMinutes <= 30
                HomeFilter.GLUTEN_FREE -> item.tags.any { it.equals("Bebas Gluten", ignoreCase = true) }
                HomeFilter.VEGETARIAN -> item.tags.any { it.equals("Vegetarian", ignoreCase = true) }
                HomeFilter.MEAT -> item.tags.any { it.equals("Daging", ignoreCase = true) }
                HomeFilter.VEGETABLES -> item.tags.any { it.equals("Sayuran", ignoreCase = true) }
                HomeFilter.EASY -> item.tags.any { it.equals("Mudah", ignoreCase = true) }
                HomeFilter.HARD -> item.tags.any { it.equals("Sulit", ignoreCase = true) }
            }
            val matchesQuery = q.isEmpty() ||
                item.recipe.title.lowercase().contains(q) ||
                item.recipe.description.lowercase().contains(q) ||
                item.recipe.authorName.lowercase().contains(q) ||
                item.recipe.category.lowercase().contains(q) ||
                item.tags.any { it.lowercase().contains(q) } ||
                item.ingredients.any { it.name.lowercase().contains(q) }

            matchesFilter && matchesQuery
        }

        val featured = filtered
            .sortedWith(
                compareByDescending<RecipeWithMatch> { it.matchInfo.matchedCount }
                    .thenByDescending { it.recipe.cookedCount }
            )
            .take(3)

        HomeUiState(
            userSession = session,
            searchQuery = query,
            selectedFilter = filter,
            featuredRecipes = featured,
            exploreRecipes = filtered,
            allRecipeCount = recipes.size,
            savedRecipeCount = recipes.count { it.isSaved },
            inStockPantryCount = pantryItems.count { !it.isOutOfStock }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(userSession = sessionManager.sessionFlow.value)
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onFilterSelected(filter: HomeFilter) {
        selectedFilter.value = filter
    }

    fun toggleBookmark(recipeId: Int, currentlySaved: Boolean) {
        viewModelScope.launch {
            recipeRepository.toggleBookmark(recipeId, currentlySaved)
        }
    }

    fun recordCookStart(recipeId: Int) {
        viewModelScope.launch {
            recipeRepository.incrementCookedCount(recipeId)
        }
    }
}
