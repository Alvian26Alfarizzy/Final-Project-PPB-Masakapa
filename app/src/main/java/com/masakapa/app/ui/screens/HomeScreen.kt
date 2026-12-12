package com.masakapa.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masakapa.app.ui.components.CompactRecipeCard
import com.masakapa.app.ui.components.EmptyStateCard
import com.masakapa.app.ui.components.FeaturedRecipeCard
import com.masakapa.app.ui.components.MasakApaBottomBar
import com.masakapa.app.ui.components.MasakApaFilterChip
import com.masakapa.app.ui.components.MasakApaSearchBar
import com.masakapa.app.ui.components.MasakApaTopBar
import com.masakapa.app.ui.components.ProfileSettingsBottomSheet
import com.masakapa.app.ui.navigation.Screen
import com.masakapa.app.ui.theme.MasakApaThemeTokens
import com.masakapa.app.ui.viewmodel.HomeFilter
import com.masakapa.app.ui.viewmodel.HomeViewModel

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onNavigateTab: (String) -> Unit,
    onOpenRecipeDetail: (Int) -> Unit,
    onOpenCookingGuide: (Int) -> Unit,
    onOpenAddRecipe: () -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val ext = MasakApaThemeTokens.colors
    var showProfileSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            MasakApaBottomBar(
                currentRoute = Screen.Home.route,
                onNavigate = onNavigateTab
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Inspirasi Harian",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    MasakApaSearchBar(
                        query = uiState.searchQuery,
                        placeholder = "Cari resep atau bahan...",
                        onQueryChange = viewModel::onSearchQueryChange
                    )
                }
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(HomeFilter.entries) { filter ->
                        MasakApaFilterChip(
                            label = filter.label,
                            selected = uiState.selectedFilter == filter,
                            onClick = { viewModel.onFilterSelected(filter) }
                        )
                    }
                }
            }

            if (uiState.featuredRecipes.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Pilihan Utama",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(
                                items = uiState.featuredRecipes,
                                key = { "featured_${it.recipe.id}" }
                            ) { item ->
                                FeaturedRecipeCard(
                                    item = item,
                                    onCardClick = { onOpenRecipeDetail(item.recipe.id) },
                                    onCookClick = { onOpenCookingGuide(item.recipe.id) },
                                    onBookmarkClick = {
                                        viewModel.toggleBookmark(item.recipe.id, item.recipe.isSaved)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Jelajahi Semua Resep",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenAddRecipe,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = ext.blushContainer,
                                contentColor = ext.onBlushContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tambah Resep", style = MaterialTheme.typography.labelMedium)
                        }
                        IconButton(
                            onClick = {
                                viewModel.onSearchQueryChange("")
                                viewModel.onFilterSelected(HomeFilter.ALL)
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChevronRight,
                                contentDescription = "Lihat semua resep"
                            )
                        }
                    }
                }
            }

            if (uiState.exploreRecipes.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.RestaurantMenu,
                        title = "Resep tidak ditemukan",
                        subtitle = "Coba kata kunci lain, ubah filter, atau buat resep kreasimu sendiri.",
                        actionLabel = "Reset Filter",
                        onAction = {
                            viewModel.onSearchQueryChange("")
                            viewModel.onFilterSelected(HomeFilter.ALL)
                        },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            } else {
                val rows = uiState.exploreRecipes.chunked(2)
                items(rows) { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { item ->
                            CompactRecipeCard(
                                item = item,
                                onCardClick = { onOpenRecipeDetail(item.recipe.id) },
                                onBookmarkClick = {
                                    viewModel.toggleBookmark(item.recipe.id, item.recipe.isSaved)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (showProfileSheet) {
        ProfileSettingsBottomSheet(
            session = uiState.userSession,
            isDarkMode = isDarkMode,
            totalRecipes = uiState.allRecipeCount,
            savedRecipes = uiState.savedRecipeCount,
            pantryCount = uiState.inStockPantryCount,
            onToggleDarkMode = onToggleDarkMode,
            onAddRecipe = onOpenAddRecipe,
            onLogout = onLogout,
            onDismiss = { showProfileSheet = false }
        )
    }
}
