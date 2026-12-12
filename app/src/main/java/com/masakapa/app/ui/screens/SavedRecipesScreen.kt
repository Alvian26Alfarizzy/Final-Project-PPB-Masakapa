package com.masakapa.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masakapa.app.ui.components.EmptyStateCard
import com.masakapa.app.ui.components.MasakApaBottomBar
import com.masakapa.app.ui.components.MasakApaFilterChip
import com.masakapa.app.ui.components.MasakApaSearchBar
import com.masakapa.app.ui.components.MasakApaTopBar
import com.masakapa.app.ui.components.SavedRecipeCard
import com.masakapa.app.ui.navigation.Screen
import com.masakapa.app.ui.theme.MasakApaThemeTokens
import com.masakapa.app.ui.viewmodel.CollectionSourceTab
import com.masakapa.app.ui.viewmodel.SavedFilter
import com.masakapa.app.ui.viewmodel.SavedViewModel

@Composable
fun SavedRecipesScreen(
    viewModel: SavedViewModel,
    onNavigateTab: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenRecipeDetail: (Int) -> Unit,
    onOpenCookingGuide: (Int) -> Unit,
    onOpenAddRecipe: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val ext = MasakApaThemeTokens.colors
    val currentUserId = uiState.userSession?.userId ?: -1

    val showMineSection = uiState.sourceTab == CollectionSourceTab.ALL || uiState.sourceTab == CollectionSourceTab.MINE
    val showSavedSection = uiState.sourceTab == CollectionSourceTab.ALL || uiState.sourceTab == CollectionSourceTab.SAVED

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
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Koleksi Resep",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Resep buatanmu sendiri dan koleksi resep favorit yang tersimpan",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // 3-tab source segmented switcher: Semua | Buatanku | Tersimpan
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ext.inputFill,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CollectionSourceTab.entries.forEach { tab ->
                                val selected = uiState.sourceTab == tab
                                Surface(
                                    onClick = { viewModel.onSourceTabSelected(tab) },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                    contentColor = if (selected) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }

                    MasakApaSearchBar(
                        query = uiState.searchQuery,
                        placeholder = "Cari resep buatanmu atau tersimpan...",
                        onQueryChange = viewModel::onSearchQueryChange
                    )
                }
            }

            item {
                val filterChips = listOf(
                    SavedFilter.ALL to "Semua (${uiState.totalSavedCount + uiState.totalMyCount})",
                    SavedFilter.FROM_PANTRY to "Dari Dapurku",
                    SavedFilter.UNDER_30 to "Di Bawah 30 mnt",
                    SavedFilter.GLUTEN_FREE to "Bebas Gluten",
                    SavedFilter.VEGETARIAN to "Vegetarian",
                    SavedFilter.EASY to "Mudah",
                    SavedFilter.HARD to "Sulit"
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

            // Resep Buatanmu section
            if (showMineSection) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Resep Buatanmu",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ext.inputFill
                            ) {
                                Text(
                                    text = "${uiState.myRecipes.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Button(
                            onClick = onOpenAddRecipe,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tambah", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (uiState.myRecipes.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Belum ada resep buatanmu",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Tulis resep andalanmu dan simpan di sini.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Surface(
                                    onClick = onOpenAddRecipe,
                                    shape = RoundedCornerShape(50),
                                    color = ext.blushContainer,
                                    contentColor = ext.onBlushContainer
                                ) {
                                    Text(
                                        text = "Buat",
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.myRecipes,
                        key = { "mine_${it.recipe.id}" }
                    ) { item ->
                        SavedRecipeCard(
                            item = item,
                            currentUserId = currentUserId,
                            onCardClick = { onOpenRecipeDetail(item.recipe.id) },
                            onCookClick = {
                                viewModel.recordCookStart(item.recipe.id)
                                onOpenCookingGuide(item.recipe.id)
                            },
                            onBookmarkClick = {
                                if (item.recipe.isSaved) viewModel.unsaveRecipe(item.recipe.id)
                            },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }

            // Resep Tersimpan section
            if (showSavedSection) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Resep Tersimpan",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ext.inputFill
                        ) {
                            Text(
                                text = "${uiState.savedRecipes.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (uiState.savedRecipes.isEmpty()) {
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
                        items = uiState.savedRecipes,
                        key = { "saved_${it.recipe.id}" }
                    ) { item ->
                        SavedRecipeCard(
                            item = item,
                            currentUserId = currentUserId,
                            onCardClick = { onOpenRecipeDetail(item.recipe.id) },
                            onCookClick = {
                                viewModel.recordCookStart(item.recipe.id)
                                onOpenCookingGuide(item.recipe.id)
                            },
                            onBookmarkClick = { viewModel.unsaveRecipe(item.recipe.id) },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }
        }
    }
}
