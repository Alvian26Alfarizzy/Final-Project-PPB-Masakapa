package com.masakapa.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masakapa.app.data.local.RecipeJsonConverter
import com.masakapa.app.data.local.entity.PantryIngredientEntity
import com.masakapa.app.data.local.entity.RecipeEntity
import com.masakapa.app.data.model.CookingStep
import com.masakapa.app.data.model.RecipeIngredient
import com.masakapa.app.data.model.YouTubeUtils
import com.masakapa.app.data.preferences.SessionManager
import com.masakapa.app.data.repository.PantryRepository
import com.masakapa.app.data.repository.RecipeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class IngredientDraft(
    val name: String = "",
    val amount: String = "",
    val imageUri: String = ""
)

data class StepDraft(
    val title: String = "",
    val instruction: String = "",
    val durationMinutesText: String = "3",
    val selectedIngredients: List<String> = emptyList(),
    val mediaUri: String = "",
    val mediaType: String = "",
    val youtubeUrl: String = ""
)

data class RecipeFormUiState(
    val isEditMode: Boolean = false,
    val unauthorizedEdit: Boolean = false,
    val title: String = "",
    val description: String = "",
    val category: String = "Menu Harian",
    val cookingTimeText: String = "25",
    val servingsText: String = "2",
    val coverImageUri: String = "local:salmon",
    val selectedTags: Set<String> = setOf("Mudah"),
    val ingredients: List<IngredientDraft> = listOf(IngredientDraft("Paprika Merah", "2 bh")),
    val steps: List<StepDraft> = listOf(
        StepDraft(
            title = "Siapkan & Tumis Bahan",
            instruction = "Panaskan minyak dengan api sedang selama 2 menit lalu tumis bahan hingga harum.",
            durationMinutesText = "3"
        )
    ),
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val isLoaded: Boolean = false
)

class RecipeFormViewModel(
    private val recipeId: Int?,
    private val recipeRepository: RecipeRepository,
    pantryRepository: PantryRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private var existingRecipe: RecipeEntity? = null

    private val _uiState = MutableStateFlow(RecipeFormUiState(isEditMode = recipeId != null))
    val uiState: StateFlow<RecipeFormUiState> = _uiState.asStateFlow()

    val pantryItems: StateFlow<List<PantryIngredientEntity>> = pantryRepository.observeAllPantry()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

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
            val currentUserId = sessionManager.sessionFlow.value?.userId ?: -1

            if (entity != null) {
                val canEdit = entity.authorId != 0 && entity.authorId == currentUserId
                if (!canEdit) {
                    _uiState.update {
                        it.copy(
                            isEditMode = true,
                            unauthorizedEdit = true,
                            errorMessage = "Anda tidak dapat mengedit resep milik orang lain.",
                            isLoaded = true
                        )
                    }
                    return@launch
                }

                existingRecipe = entity
                val ingDrafts = RecipeJsonConverter.fromIngredientsJson(entity.ingredientsJson)
                    .map {
                        IngredientDraft(
                            name = it.name,
                            amount = it.formattedAmount(),
                            imageUri = it.imageUri
                        )
                    }
                    .ifEmpty { listOf(IngredientDraft()) }
                val stepDrafts = RecipeJsonConverter.fromStepsJson(entity.stepsJson)
                    .map {
                        val hasLocalMedia = it.mediaUri.isNotBlank()
                        StepDraft(
                            title = it.title,
                            instruction = it.instruction,
                            durationMinutesText = (it.durationSeconds / 60).coerceAtLeast(1).toString(),
                            selectedIngredients = it.stepIngredients,
                            mediaUri = it.mediaUri,
                            mediaType = it.mediaType,
                            youtubeUrl = if (hasLocalMedia) "" else it.youtubeUrl
                        )
                    }
                    .ifEmpty { listOf(StepDraft()) }
                val tags = RecipeJsonConverter.fromTagsJson(entity.tagsJson).toSet()
                    .ifEmpty { setOf("Mudah") }

                _uiState.update {
                    it.copy(
                        isEditMode = true,
                        unauthorizedEdit = false,
                        title = entity.title,
                        description = entity.description,
                        category = entity.category,
                        cookingTimeText = entity.cookingTimeMinutes.toString(),
                        servingsText = entity.servings.toString(),
                        coverImageUri = entity.imageUrl.ifBlank { "local:salmon" },
                        selectedTags = tags,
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
    fun onCoverImageSelected(uriOrPreset: String) = _uiState.update { it.copy(coverImageUri = uriOrPreset, errorMessage = null) }

    fun toggleTag(tag: String) {
        _uiState.update { state ->
            val updated = state.selectedTags.toMutableSet()
            if (tag in updated) {
                if (updated.size > 1) updated.remove(tag)
            } else {
                updated.add(tag)
            }
            state.copy(selectedTags = updated)
        }
    }

    fun updateIngredient(index: Int, updated: IngredientDraft) {
        _uiState.update { state ->
            val list = state.ingredients.toMutableList()
            if (index in list.indices) list[index] = updated
            state.copy(ingredients = list, errorMessage = null)
        }
    }

    fun addIngredientDraft(draft: IngredientDraft) {
        _uiState.update { it.copy(ingredients = it.ingredients + draft, errorMessage = null) }
    }

    fun removeIngredientRow(index: Int) {
        _uiState.update { state ->
            if (state.ingredients.size <= 1) state
            else state.copy(ingredients = state.ingredients.filterIndexed { i, _ -> i != index })
        }
    }

    fun updateStep(index: Int, updated: StepDraft) {
        val normalized = if (updated.mediaUri.isNotBlank()) updated.copy(youtubeUrl = "") else updated
        _uiState.update { state ->
            val list = state.steps.toMutableList()
            if (index in list.indices) list[index] = normalized
            state.copy(steps = list, errorMessage = null)
        }
    }

    fun toggleStepIngredient(stepIndex: Int, ingredientLabel: String) {
        _uiState.update { state ->
            val list = state.steps.toMutableList()
            val step = list.getOrNull(stepIndex) ?: return@update state
            val updatedIngs = if (ingredientLabel in step.selectedIngredients) {
                step.selectedIngredients - ingredientLabel
            } else {
                step.selectedIngredients + ingredientLabel
            }
            list[stepIndex] = step.copy(selectedIngredients = updatedIngs)
            state.copy(steps = list)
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

    fun availableStepIngredientLabels(): List<String> {
        return _uiState.value.ingredients
            .mapNotNull { draft ->
                val name = draft.name.trim()
                val amt = draft.amount.trim()
                if (name.isEmpty()) null else if (amt.isNotEmpty()) "$name · $amt" else name
            }
    }

    fun saveRecipe(onSaved: (Int) -> Unit) {
        val state = _uiState.value
        if (state.unauthorizedEdit) {
            _uiState.update { it.copy(errorMessage = "Anda tidak dapat mengedit resep milik orang lain.") }
            return
        }

        val session = sessionManager.sessionFlow.value
        val currentUserId = session?.userId ?: 1
        val currentAuthorName = session?.fullName?.ifBlank { "Kamu" } ?: "Kamu"

        val title = state.title.trim()
        val time = state.cookingTimeText.toIntOrNull()
        val servings = state.servingsText.toIntOrNull()
        val desc = state.description.trim().ifEmpty {
            "Resep buatan sendiri yang praktis dan lezat dalam ${time ?: 25} menit."
        }

        val validIngredients = state.ingredients
            .filter { it.name.isNotBlank() }
            .map { draft ->
                val cleanAmount = draft.amount.trim().ifEmpty { "Secukupnya" }
                val parts = cleanAmount.split(Regex("\\s+"), limit = 2)
                RecipeIngredient(
                    name = draft.name.trim(),
                    quantity = parts.getOrNull(0).orEmpty(),
                    unit = parts.getOrNull(1).orEmpty(),
                    note = cleanAmount,
                    iconType = "default",
                    imageUri = draft.imageUri
                )
            }

        val validSteps = state.steps
            .filter { it.title.isNotBlank() || it.instruction.isNotBlank() }
            .mapIndexed { idx, draft ->
                val minutes = draft.durationMinutesText.toIntOrNull()?.coerceAtLeast(1) ?: 3
                val hasLocalMedia = draft.mediaUri.isNotBlank()
                val effectiveYoutubeUrl = if (hasLocalMedia) "" else draft.youtubeUrl.trim()
                CookingStep(
                    stepNumber = idx + 1,
                    title = draft.title.trim().ifEmpty { "Langkah ${idx + 1}" },
                    instruction = draft.instruction.trim().ifEmpty { draft.title.trim() },
                    durationSeconds = minutes * 60,
                    stepIngredients = draft.selectedIngredients,
                    mediaUri = draft.mediaUri,
                    mediaType = draft.mediaType,
                    youtubeUrl = effectiveYoutubeUrl
                )
            }

        val invalidYoutubeStep = validSteps.indexOfFirst { !YouTubeUtils.isValidYouTubeUrl(it.youtubeUrl) }

        val validationError = when {
            title.isEmpty() -> "Nama resep wajib diisi"
            time == null || time <= 0 -> "Waktu masak harus berupa angka lebih dari 0"
            servings == null || servings <= 0 -> "Jumlah porsi harus berupa angka lebih dari 0"
            validIngredients.isEmpty() -> "Minimal 1 bahan harus diisi"
            validSteps.isEmpty() -> "Minimal 1 langkah memasak harus diisi"
            invalidYoutubeStep >= 0 ->
                "Link YouTube pada Langkah ${invalidYoutubeStep + 1} tidak valid"
            else -> null
        }

        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        val resolvedImage = state.coverImageUri.trim().ifEmpty { "local:salmon" }
        val tagsJson = RecipeJsonConverter.toTagsJson(state.selectedTags.toList())

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val existing = existingRecipe
            val resultId = if (existing != null) {
                if (existing.authorId != currentUserId || existing.authorId == 0) {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            unauthorizedEdit = true,
                            errorMessage = "Anda tidak dapat mengedit resep milik orang lain."
                        )
                    }
                    return@launch
                }
                val updated = existing.copy(
                    title = title,
                    description = desc,
                    category = state.category,
                    cookingTimeMinutes = time!!,
                    servings = servings!!,
                    imageUrl = resolvedImage,
                    ingredientsJson = RecipeJsonConverter.toIngredientsJson(validIngredients),
                    stepsJson = RecipeJsonConverter.toStepsJson(validSteps),
                    tagsJson = tagsJson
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
                    rating = 4.9f,
                    imageUrl = resolvedImage,
                    ingredientsJson = RecipeJsonConverter.toIngredientsJson(validIngredients),
                    stepsJson = RecipeJsonConverter.toStepsJson(validSteps),
                    isSaved = true,
                    isUserCreated = true,
                    authorId = currentUserId,
                    authorName = currentAuthorName,
                    tagsJson = tagsJson,
                    cookedCount = 1
                )
                recipeRepository.saveRecipe(created).toInt()
            }
            _uiState.update { it.copy(isSaving = false) }
            onSaved(resultId)
        }
    }
}
