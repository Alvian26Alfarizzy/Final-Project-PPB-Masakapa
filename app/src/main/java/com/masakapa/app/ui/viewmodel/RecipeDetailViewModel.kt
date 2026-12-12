package com.masakapa.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masakapa.app.data.local.RecipeJsonConverter
import com.masakapa.app.data.local.entity.RecipeEntity
import com.masakapa.app.data.model.CookingStep
import com.masakapa.app.data.model.IngredientMatcher
import com.masakapa.app.data.model.RecipeIngredient
import com.masakapa.app.data.preferences.SessionManager
import com.masakapa.app.data.repository.PantryRepository
import com.masakapa.app.data.repository.RecipeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChecklistIngredient(
    val ingredient: RecipeIngredient,
    val isInPantry: Boolean,
    val isChecked: Boolean
)

data class RecipeDetailUiState(
    val recipe: RecipeEntity? = null,
    val tags: List<String> = emptyList(),
    val checklist: List<ChecklistIngredient> = emptyList(),
    val steps: List<CookingStep> = emptyList(),
    val pantryNamesLower: Set<String> = emptySet(),
    val readyCount: Int = 0,
    val totalIngredients: Int = 0,
    val isOwner: Boolean = false,
    val isLoading: Boolean = true
)

class RecipeDetailViewModel(
    private val recipeId: Int,
    private val recipeRepository: RecipeRepository,
    pantryRepository: PantryRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val manualOverrides = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    val uiState: StateFlow<RecipeDetailUiState> = combine(
        recipeRepository.observeRecipeById(recipeId),
        pantryRepository.observeAllPantry(),
        manualOverrides,
        sessionManager.sessionFlow
    ) { recipe, pantryItems, overrides, session ->
        if (recipe == null) {
            RecipeDetailUiState(isLoading = false)
        } else {
            val ingredients = RecipeJsonConverter.fromIngredientsJson(recipe.ingredientsJson)
            val steps = RecipeJsonConverter.fromStepsJson(recipe.stepsJson)
            val tags = RecipeJsonConverter.fromTagsJson(recipe.tagsJson)
            val matchInfo = IngredientMatcher.matchRecipe(ingredients, pantryItems)

            val checklist = ingredients
                .map { ing ->
                    val inPantry = ing.name in matchInfo.matchedIngredientNames
                    val checked = overrides[ing.name] ?: inPantry
                    ChecklistIngredient(
                        ingredient = ing,
                        isInPantry = inPantry,
                        isChecked = checked
                    )
                }
                .sortedBy { it.isChecked } // Missing items appear first like detail_resep.html

            val isOwner = session != null && recipe.authorId != 0 && recipe.authorId == session.userId
            val pantryLower = pantryItems
                .filter { !it.isOutOfStock }
                .map { IngredientMatcher.normalize(it.name) }
                .toSet()

            RecipeDetailUiState(
                recipe = recipe,
                tags = tags,
                checklist = checklist,
                steps = steps,
                pantryNamesLower = pantryLower,
                readyCount = checklist.count { it.isChecked },
                totalIngredients = checklist.size,
                isOwner = isOwner,
                isLoading = false
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecipeDetailUiState(isLoading = true)
    )

    fun toggleIngredientCheck(name: String, currentlyChecked: Boolean) {
        manualOverrides.update { current ->
            current.toMutableMap().apply {
                this[name] = !currentlyChecked
            }
        }
    }

    fun toggleBookmark() {
        val current = uiState.value.recipe ?: return
        viewModelScope.launch {
            recipeRepository.toggleBookmark(current.id, current.isSaved)
        }
    }

    fun recordCookStart() {
        viewModelScope.launch {
            recipeRepository.incrementCookedCount(recipeId)
        }
    }

    fun deleteRecipe(onDeleted: () -> Unit) {
        if (!uiState.value.isOwner) return
        viewModelScope.launch {
            recipeRepository.deleteRecipe(recipeId)
            onDeleted()
        }
    }
}
