package com.masakapa.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.masakapa.app.ui.navigation.Screen
import com.masakapa.app.ui.viewmodel.HomeFilter
import com.masakapa.app.ui.viewmodel.HomeViewModel

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateTab: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenRecipeDetail: (Int) -> Unit,
    onOpenCookingGuide: (Int) -> Unit,
    onOpenAddRecipe: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentUserId = uiState.userSession?.userId ?: -1

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            MasakApaBottomBar(
                currentRoute = Screen.Home.route,
                onNavigate = onNavigateTab
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenAddRecipe,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(58.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Tambah Resep Baru",
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                MasakApaTopBar(
                    userName = uiState.userSession?.fullName ?: "Koki",
                    avatarUri = uiState.userSession?.avatarUri.orEmpty(),
                    pantryCount = uiState.inStockPantryCount,
                    onAvatarClick = onOpenProfile,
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
                                    currentUserId = currentUserId,
                                    onCardClick = { onOpenRecipeDetail(item.recipe.id) },
                                    onCookClick = {
                                        viewModel.recordCookStart(item.recipe.id)
                                        onOpenCookingGuide(item.recipe.id)
                                    },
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
                    TextButton(
                        onClick = {
                            viewModel.onSearchQueryChange("")
                            viewModel.onFilterSelected(HomeFilter.ALL)
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Lihat semua",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "Lihat semua resep",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (uiState.exploreRecipes.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.RestaurantMenu,
                        title = "Resep tidak ditemukan",
                        subtitle = "Coba kata kunci lain, ubah filter, atau tekan tombol + untuk menambahkan resepmu sendiri.",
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
                                currentUserId = currentUserId,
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
}
