package com.masakapa.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masakapa.app.ui.components.EmptyStateCard
import com.masakapa.app.ui.components.MasakApaBottomBar
import com.masakapa.app.ui.components.MasakApaFilterChip
import com.masakapa.app.ui.components.MasakApaSearchBar
import com.masakapa.app.ui.components.MasakApaTopBar
import com.masakapa.app.ui.components.ProfileSettingsBottomSheet
import com.masakapa.app.ui.components.SavedRecipeCard
import com.masakapa.app.ui.navigation.Screen
import com.masakapa.app.ui.viewmodel.SavedFilter
import com.masakapa.app.ui.viewmodel.SavedViewModel

@Composable
fun SavedRecipesScreen(
    viewModel: SavedViewModel,
    isDarkMode: Boolean,
    totalRecipes: Int,
    onToggleDarkMode: (Boolean) -> Unit,
    onNavigateTab: (String) -> Unit,
    onOpenRecipeDetail: (Int) -> Unit,
    onOpenCookingGuide: (Int) -> Unit,
    onOpenAddRecipe: () -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showProfileSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            MasakApaBottomBar(
                currentRoute = Screen.Saved.route,
                onNavigate = onNavigateTab
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                MasakApaTopBar(
                    userName = uiState.userSession?.fullName ?: "Koki",
                    pantryCount = uiState.inStockPantryCount,
                    onAvatarClick = { showProfileSheet = true },
                    onPantryClick = { onNavigateTab(Screen.Pantry.route) }
                )
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Resep Tersimpan",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Koleksi resep favoritmu yang siap dimasak kapan saja",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    MasakApaSearchBar(
                        query = uiState.searchQuery,
                        placeholder = "Cari resep tersimpan...",
                        onQueryChange = viewModel::onSearchQueryChange
                    )
                }
            }

            item {
                val filterChips = listOf(
                    SavedFilter.ALL to "Semua (${uiState.totalSavedCount})",
                    SavedFilter.FROM_PANTRY to "Dari Dapurku",
                    SavedFilter.UNDER_30 to "Di Bawah 30 mnt"
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filterChips) { (filter, label) ->
                        MasakApaFilterChip(
                            label = label,
                            selected = uiState.selectedFilter == filter,
                            onClick = { viewModel.onFilterSelected(filter) }
                        )
                    }
                }
            }

            if (uiState.recipes.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.BookmarkBorder,
                        title = "Belum ada resep tersimpan",
                        subtitle = if (uiState.totalSavedCount == 0) {
                            "Ketuk ikon bookmark pada resep di Beranda untuk menyimpannya di sini."
                        } else {
                            "Coba ubah kata kunci pencarian atau pilih filter lainnya."
                        },
                        actionLabel = if (uiState.totalSavedCount == 0) "Jelajahi Beranda" else "Reset Filter",
                        onAction = {
                            if (uiState.totalSavedCount == 0) {
                                onNavigateTab(Screen.Home.route)
                            } else {
                                viewModel.onSearchQueryChange("")
                                viewModel.onFilterSelected(SavedFilter.ALL)
                            }
                        },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            } else {
                items(
                    items = uiState.recipes,
                    key = { "saved_${it.recipe.id}" }
                ) { item ->
                    SavedRecipeCard(
                        item = item,
                        onCardClick = { onOpenRecipeDetail(item.recipe.id) },
                        onCookClick = { onOpenCookingGuide(item.recipe.id) },
                        onUnsaveClick = { viewModel.unsaveRecipe(item.recipe.id) },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }
        }
    }

    if (showProfileSheet) {
        ProfileSettingsBottomSheet(
            session = uiState.userSession,
            isDarkMode = isDarkMode,
            totalRecipes = totalRecipes,
            savedRecipes = uiState.totalSavedCount,
            pantryCount = uiState.inStockPantryCount,
            onToggleDarkMode = onToggleDarkMode,
            onAddRecipe = onOpenAddRecipe,
            onLogout = onLogout,
            onDismiss = { showProfileSheet = false }
        )
    }
}
