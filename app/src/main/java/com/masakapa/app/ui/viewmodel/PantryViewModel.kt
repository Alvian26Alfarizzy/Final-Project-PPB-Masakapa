package com.masakapa.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masakapa.app.data.local.entity.PantryIngredientEntity
import com.masakapa.app.data.preferences.SessionManager
import com.masakapa.app.data.preferences.UserSession
import com.masakapa.app.data.repository.PantryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PantryUiState(
    val userSession: UserSession? = null,
    val searchQuery: String = "",
    val selectedCategory: String = "Semua",
    val showOutOfStock: Boolean = false,
    val isGridView: Boolean = false,
    val items: List<PantryIngredientEntity> = emptyList(),
    val inStockCount: Int = 0
)

class PantryViewModel(
    private val pantryRepository: PantryRepository,
    sessionManager: SessionManager
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow("Semua")
    private val showOutOfStock = MutableStateFlow(false)
    private val isGridView = MutableStateFlow(false)

    val uiState: StateFlow<PantryUiState> = combine(
        pantryRepository.observeAllPantry(),
        combine(searchQuery, selectedCategory, showOutOfStock, isGridView) { q, cat, outOfStock, grid ->
            FilterParams(q, cat, outOfStock, grid)
        },
        sessionManager.sessionFlow
    ) { allItems, params, session ->
        val q = params.query.trim().lowercase()
        val filtered = allItems.filter { item ->
            val matchesStock = item.isOutOfStock == params.showOutOfStock
            val matchesCategory = params.category == "Semua" ||
                item.category.equals(params.category, ignoreCase = true)
            val matchesQuery = q.isEmpty() || item.name.lowercase().contains(q)
            matchesStock && matchesCategory && matchesQuery
        }

        PantryUiState(
            userSession = session,
            searchQuery = params.query,
            selectedCategory = params.category,
            showOutOfStock = params.showOutOfStock,
            isGridView = params.isGridView,
            items = filtered,
            inStockCount = allItems.count { !it.isOutOfStock }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PantryUiState(userSession = sessionManager.sessionFlow.value)
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onCategorySelected(category: String) {
        selectedCategory.value = category
    }

    fun onStockFilterSelected(outOfStock: Boolean) {
        showOutOfStock.value = outOfStock
    }

    fun onViewModeChanged(grid: Boolean) {
        isGridView.value = grid
    }

    fun addIngredient(
        name: String,
        quantity: String,
        category: String,
        isOutOfStock: Boolean
    ) {
        viewModelScope.launch {
            pantryRepository.addIngredient(
                PantryIngredientEntity(
                    name = name.trim(),
                    quantity = quantity.trim(),
                    category = category,
                    isOutOfStock = isOutOfStock,
                    iconType = inferIconType(name)
                )
            )
        }
    }

    fun updateIngredient(
        existing: PantryIngredientEntity,
        name: String,
        quantity: String,
        category: String,
        isOutOfStock: Boolean
    ) {
        viewModelScope.launch {
            pantryRepository.updateIngredient(
                existing.copy(
                    name = name.trim(),
                    quantity = quantity.trim(),
                    category = category,
                    isOutOfStock = isOutOfStock,
                    iconType = inferIconType(name)
                )
            )
        }
    }

    fun deleteIngredient(id: Int) {
        viewModelScope.launch {
            pantryRepository.deleteIngredient(id)
        }
    }

    private fun inferIconType(name: String): String {
        val lower = name.lowercase()
        return when {
            lower.contains("soba") -> "soba"
            lower.contains("mint") -> "mint"
            lower.contains("paprika") -> "paprika"
            lower.contains("saus") || lower.contains("tomat") -> "tomato_sauce"
            lower.contains("kwetiau") || lower.contains("pasta") || lower.contains("mi") -> "noodles"
            lower.contains("udang") -> "shrimp"
            else -> "default"
        }
    }

    private data class FilterParams(
        val query: String,
        val category: String,
        val showOutOfStock: Boolean,
        val isGridView: Boolean
    )
}
