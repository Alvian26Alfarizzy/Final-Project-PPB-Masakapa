package com.masakapa.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masakapa.app.data.local.RecipeJsonConverter
import com.masakapa.app.data.local.entity.RecipeEntity
import com.masakapa.app.data.model.CookingStep
import com.masakapa.app.data.model.RecipeIngredient
import com.masakapa.app.data.repository.RecipeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class IngredientDraft(
    val name: String = "",
    val quantity: String = "",
    val unit: String = ""
)

data class StepDraft(
    val title: String = "",
    val instruction: String = "",
    val durationMinutesText: String = "3",
    val stepIngredientsText: String = ""
)

data class RecipeFormUiState(
    val isEditMode: Boolean = false,
    val title: String = "",
    val description: String = "",
    val category: String = "Makan Malam",
    val cookingTimeText: String = "25",
    val servingsText: String = "2",
    val imageUrl: String = "",
    val ingredients: List<IngredientDraft> = listOf(IngredientDraft()),
    val steps: List<StepDraft> = listOf(StepDraft()),
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val isLoaded: Boolean = false
)

class RecipeFormViewModel(
    private val recipeId: Int?,
    private val recipeRepository: RecipeRepository
) : ViewModel() {

    private var existingRecipe: RecipeEntity? = null

    private val _uiState = MutableStateFlow(RecipeFormUiState(isEditMode = recipeId != null))
    val uiState: StateFlow<RecipeFormUiState> = _uiState.asStateFlow()

    init {
        if (recipeId != null) {
            loadRecipe(recipeId)
        } else {
            _uiState.update { it.copy(isLoaded = true) }
        }
    }

    private fun loadRecipe(id: Int) {
        viewModelScope.launch {
            val entity = recipeRepository.getRecipeById(id)
            if (entity != null) {
                existingRecipe = entity
                val ingDrafts = RecipeJsonConverter.fromIngredientsJson(entity.ingredientsJson)
                    .map { IngredientDraft(it.name, it.quantity, it.unit) }
                    .ifEmpty { listOf(IngredientDraft()) }
                val stepDrafts = RecipeJsonConverter.fromStepsJson(entity.stepsJson)
                    .map {
                        StepDraft(
                            title = it.title,
                            instruction = it.instruction,
                            durationMinutesText = (it.durationSeconds / 60).coerceAtLeast(1).toString(),
                            stepIngredientsText = it.stepIngredients.joinToString(", ")
                        )
                    }
                    .ifEmpty { listOf(StepDraft()) }

                _uiState.update {
                    it.copy(
                        isEditMode = true,
                        title = entity.title,
                        description = entity.description,
                        category = entity.category,
                        cookingTimeText = entity.cookingTimeMinutes.toString(),
                        servingsText = entity.servings.toString(),
                        imageUrl = if (entity.imageUrl.startsWith("local:")) "" else entity.imageUrl,
                        ingredients = ingDrafts,
                        steps = stepDrafts,
                        isLoaded = true
                    )
                }
            } else {
                _uiState.update { it.copy(isLoaded = true) }
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value, errorMessage = null) }
    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value, errorMessage = null) }
    fun onCategoryChange(value: String) = _uiState.update { it.copy(category = value, errorMessage = null) }
    fun onCookingTimeChange(value: String) = _uiState.update { it.copy(cookingTimeText = value.filter { ch -> ch.isDigit() }, errorMessage = null) }
    fun onServingsChange(value: String) = _uiState.update { it.copy(servingsText = value.filter { ch -> ch.isDigit() }, errorMessage = null) }
    fun onImageUrlChange(value: String) = _uiState.update { it.copy(imageUrl = value, errorMessage = null) }

    fun updateIngredient(index: Int, updated: IngredientDraft) {
        _uiState.update { state ->
            val list = state.ingredients.toMutableList()
            if (index in list.indices) list[index] = updated
            state.copy(ingredients = list, errorMessage = null)
        }
    }

    fun addIngredientRow() {
        _uiState.update { it.copy(ingredients = it.ingredients + IngredientDraft()) }
    }

    fun removeIngredientRow(index: Int) {
        _uiState.update { state ->
            if (state.ingredients.size <= 1) state
            else state.copy(ingredients = state.ingredients.filterIndexed { i, _ -> i != index })
        }
    }

    fun updateStep(index: Int, updated: StepDraft) {
        _uiState.update { state ->
            val list = state.steps.toMutableList()
            if (index in list.indices) list[index] = updated
            state.copy(steps = list, errorMessage = null)
        }
    }

    fun addStepRow() {
        _uiState.update { it.copy(steps = it.steps + StepDraft()) }
    }

    fun removeStepRow(index: Int) {
        _uiState.update { state ->
            if (state.steps.size <= 1) state
            else state.copy(steps = state.steps.filterIndexed { i, _ -> i != index })
        }
    }

    fun saveRecipe(onSaved: (Int) -> Unit) {
        val state = _uiState.value
        val title = state.title.trim()
        val desc = state.description.trim()
        val time = state.cookingTimeText.toIntOrNull()
        val servings = state.servingsText.toIntOrNull()

        val validIngredients = state.ingredients
            .filter { it.name.isNotBlank() }
            .map {
                RecipeIngredient(
                    name = it.name.trim(),
                    quantity = it.quantity.trim().ifEmpty { "1" },
                    unit = it.unit.trim().ifEmpty { "porsi" },
                    note = "${it.quantity.trim().ifEmpty { "1" }} ${it.unit.trim().ifEmpty { "porsi" }}",
                    iconType = "default"
                )
            }

        val validSteps = state.steps
            .filter { it.title.isNotBlank() || it.instruction.isNotBlank() }
            .mapIndexed { idx, draft ->
                val minutes = draft.durationMinutesText.toIntOrNull()?.coerceAtLeast(1) ?: 3
                val stepIngs = draft.stepIngredientsText
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                CookingStep(
                    stepNumber = idx + 1,
                    title = draft.title.trim().ifEmpty { "Langkah ${idx + 1}" },
                    instruction = draft.instruction.trim().ifEmpty { draft.title.trim() },
                    durationSeconds = minutes * 60,
                    stepIngredients = stepIngs
                )
            }

        val validationError = when {
            title.isEmpty() -> "Judul resep wajib diisi"
            desc.isEmpty() -> "Deskripsi singkat resep wajib diisi"
            time == null || time <= 0 -> "Waktu masak harus berupa angka lebih dari 0"
            servings == null || servings <= 0 -> "Jumlah porsi harus berupa angka lebih dari 0"
            validIngredients.isEmpty() -> "Minimal 1 bahan harus diisi"
            validSteps.isEmpty() -> "Minimal 1 langkah memasak harus diisi"
            else -> null
        }

        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        val resolvedImage = state.imageUrl.trim().ifEmpty {
            existingRecipe?.imageUrl ?: "local:default"
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val existing = existingRecipe
            val resultId = if (existing != null) {
                val updated = existing.copy(
                    title = title,
                    description = desc,
                    category = state.category,
                    cookingTimeMinutes = time!!,
                    servings = servings!!,
                    imageUrl = resolvedImage,
                    ingredientsJson = RecipeJsonConverter.toIngredientsJson(validIngredients),
                    stepsJson = RecipeJsonConverter.toStepsJson(validSteps)
                )
                recipeRepository.updateRecipe(updated)
                updated.id
            } else {
                val created = RecipeEntity(
                    title = title,
                    description = desc,
                    category = state.category,
                    cookingTimeMinutes = time!!,
                    servings = servings!!,
                    rating = 4.8f,
                    imageUrl = resolvedImage,
                    ingredientsJson = RecipeJsonConverter.toIngredientsJson(validIngredients),
                    stepsJson = RecipeJsonConverter.toStepsJson(validSteps),
                    isSaved = true,
                    isUserCreated = true
                )
                recipeRepository.saveRecipe(created).toInt()
            }
            _uiState.update { it.copy(isSaving = false) }
            onSaved(resultId)
        }
    }
}
