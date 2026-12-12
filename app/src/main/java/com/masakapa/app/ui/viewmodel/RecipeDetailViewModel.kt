package com.masakapa.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masakapa.app.data.local.RecipeJsonConverter
import com.masakapa.app.data.local.entity.RecipeEntity
import com.masakapa.app.data.model.CookingStep
import com.masakapa.app.data.model.IngredientMatcher
import com.masakapa.app.data.model.RecipeIngredient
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
    val checklist: List<ChecklistIngredient> = emptyList(),
    val steps: List<CookingStep> = emptyList(),
    val readyCount: Int = 0,
    val totalIngredients: Int = 0,
    val isLoading: Boolean = true
)

class RecipeDetailViewModel(
    private val recipeId: Int,
    private val recipeRepository: RecipeRepository,
    pantryRepository: PantryRepository
) : ViewModel() {

    private val manualOverrides = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    val uiState: StateFlow<RecipeDetailUiState> = combine(
        recipeRepository.observeRecipeById(recipeId),
        pantryRepository.observeAllPantry(),
        manualOverrides
    ) { recipe, pantryItems, overrides ->
        if (recipe == null) {
            RecipeDetailUiState(isLoading = false)
        } else {
            val ingredients = RecipeJsonConverter.fromIngredientsJson(recipe.ingredientsJson)
            val steps = RecipeJsonConverter.fromStepsJson(recipe.stepsJson)
            val matchInfo = IngredientMatcher.matchRecipe(ingredients, pantryItems)

            val checklist = ingredients.map { ing ->
                val inPantry = ing.name in matchInfo.matchedIngredientNames
                val checked = overrides[ing.name] ?: inPantry
                ChecklistIngredient(
                    ingredient = ing,
                    isInPantry = inPantry,
                    isChecked = checked
                )
            }

            RecipeDetailUiState(
                recipe = recipe,
                checklist = checklist,
                steps = steps,
                readyCount = checklist.count { it.isChecked },
                totalIngredients = checklist.size,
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

    fun deleteRecipe(onDeleted: () -> Unit) {
        viewModelScope.launch {
            recipeRepository.deleteRecipe(recipeId)
            onDeleted()
        }
    }
}
