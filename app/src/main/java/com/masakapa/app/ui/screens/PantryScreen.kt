package com.masakapa.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masakapa.app.data.local.entity.PantryIngredientEntity
import com.masakapa.app.ui.components.CulinaryImage
import com.masakapa.app.ui.components.DeleteConfirmationDialog
import com.masakapa.app.ui.components.EmptyStateCard
import com.masakapa.app.ui.components.MasakApaBottomBar
import com.masakapa.app.ui.components.MasakApaFilterChip
import com.masakapa.app.ui.components.MasakApaSearchBar
import com.masakapa.app.ui.components.MasakApaTopBar
import com.masakapa.app.ui.components.ProfileSettingsBottomSheet
import com.masakapa.app.ui.navigation.Screen
import com.masakapa.app.ui.theme.MasakApaThemeTokens
import com.masakapa.app.ui.viewmodel.PantryViewModel

private val PANTRY_CATEGORIES = listOf(
    "Semua",
    "Protein",
    "Sayur & Rempah",
    "Bahan Pokok",
    "Bumbu & Saus"
)

private val EDITABLE_CATEGORIES = listOf(
    "Protein",
    "Sayur & Rempah",
    "Bahan Pokok",
    "Bumbu & Saus"
)

@Composable
fun PantryScreen(
    viewModel: PantryViewModel,
    isDarkMode: Boolean,
    totalRecipes: Int,
    savedRecipes: Int,
    onToggleDarkMode: (Boolean) -> Unit,
    onNavigateTab: (String) -> Unit,
    onOpenAddRecipe: () -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val ext = MasakApaThemeTokens.colors

    var showProfileSheet by remember { mutableStateOf(false) }
    var showFormSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<PantryIngredientEntity?>(null) }
    var pendingDeleteItem by remember { mutableStateOf<PantryIngredientEntity?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            MasakApaBottomBar(
                currentRoute = Screen.Pantry.route,
                onNavigate = onNavigateTab
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingItem = null
                    showFormSheet = true
                },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(58.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Tambah bahan",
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                MasakApaTopBar(
                    userName = uiState.userSession?.fullName ?: "Koki",
                    pantryCount = uiState.inStockCount,
                    onAvatarClick = { showProfileSheet = true },
                    onPantryClick = {}
                )
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Bahan-Bahan",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Catat bahan yang ada di kulkas dan dapurmu",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    MasakApaSearchBar(
                        query = uiState.searchQuery,
                        placeholder = "Cari bahan di kulkas...",
                        onQueryChange = viewModel::onSearchQueryChange
                    )
                }
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(PANTRY_CATEGORIES) { cat ->
                        MasakApaFilterChip(
                            label = cat,
                            selected = uiState.selectedCategory == cat,
                            onClick = { viewModel.onCategorySelected(cat) }
                        )
                    }
                }
            }

            // Control Row: Segmented toggle "Umum | Habis" + View toggle "Daftar | Grid"
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SegmentedPillToggle(
                        leftLabel = "Umum",
                        rightLabel = "Habis",
                        rightSelected = uiState.showOutOfStock,
                        onSelectLeft = { viewModel.onStockFilterSelected(false) },
                        onSelectRight = { viewModel.onStockFilterSelected(true) }
                    )

                    SegmentedViewToggle(
                        isGrid = uiState.isGridView,
                        onSelectList = { viewModel.onViewModeChanged(false) },
                        onSelectGrid = { viewModel.onViewModeChanged(true) }
                    )
                }
            }

            if (uiState.items.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Kitchen,
                        title = if (uiState.showOutOfStock) "Tidak ada bahan habis" else "Belum ada bahan yang cocok",
                        subtitle = "Ketuk tombol + di kanan bawah untuk menambah bahan ke dapurmu.",
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            } else if (!uiState.isGridView) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder)
                    ) {
                        Column {
                            uiState.items.forEachIndexed { idx, ing ->
                                PantryListRow(
                                    item = ing,
                                    onEditClick = {
                                        editingItem = ing
                                        showFormSheet = true
                                    }
                                )
                                if (idx < uiState.items.lastIndex) {
                                    HorizontalDivider(
                                        color = ext.cardBorder,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val rows = uiState.items.chunked(2)
                items(rows) { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { ing ->
                            PantryGridCard(
                                item = ing,
                                onEditClick = {
                                    editingItem = ing
                                    showFormSheet = true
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

    if (showFormSheet) {
        PantryIngredientFormSheet(
            existing = editingItem,
            defaultCategory = if (uiState.selectedCategory == "Semua") "Bahan Pokok" else uiState.selectedCategory,
            onDismiss = {
                showFormSheet = false
                editingItem = null
            },
            onSave = { name, quantity, category, isOutOfStock ->
                val target = editingItem
                if (target == null) {
                    viewModel.addIngredient(name, quantity, category, isOutOfStock)
                } else {
                    viewModel.updateIngredient(target, name, quantity, category, isOutOfStock)
                }
                showFormSheet = false
                editingItem = null
            },
            onRequestDelete = { target ->
                showFormSheet = false
                editingItem = null
                pendingDeleteItem = target
            }
        )
    }

    pendingDeleteItem?.let { item ->
        DeleteConfirmationDialog(
            title = "Hapus Bahan?",
            message = "Bahan \"${item.name}\" akan dihapus dari daftar dapurmu.",
            onConfirm = {
                viewModel.deleteIngredient(item.id)
                pendingDeleteItem = null
            },
            onDismiss = { pendingDeleteItem = null }
        )
    }

    if (showProfileSheet) {
        ProfileSettingsBottomSheet(
            session = uiState.userSession,
            isDarkMode = isDarkMode,
            totalRecipes = totalRecipes,
            savedRecipes = savedRecipes,
            pantryCount = uiState.inStockCount,
            onToggleDarkMode = onToggleDarkMode,
            onAddRecipe = onOpenAddRecipe,
            onLogout = onLogout,
            onDismiss = { showProfileSheet = false }
        )
    }
}

@Composable
private fun SegmentedPillToggle(
    leftLabel: String,
    rightLabel: String,
    rightSelected: Boolean,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primary
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToggleSegmentButton(
                label = leftLabel,
                selected = !rightSelected,
                onClick = onSelectLeft
            )
            ToggleSegmentButton(
                label = rightLabel,
                selected = rightSelected,
                onClick = onSelectRight
            )
        }
    }
}

@Composable
private fun ToggleSegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        contentColor = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun SegmentedViewToggle(
    isGrid: Boolean,
    onSelectList: () -> Unit,
    onSelectGrid: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primary
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ViewSegmentButton(
                icon = Icons.AutoMirrored.Outlined.ViewList,
                label = "Daftar",
                selected = !isGrid,
                onClick = onSelectList
            )
            ViewSegmentButton(
                icon = Icons.Outlined.GridView,
                label = "Grid",
                selected = isGrid,
                onClick = onSelectGrid
            )
        }
    }
}

@Composable
private fun ViewSegmentButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        contentColor = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun PantryListRow(
    item: PantryIngredientEntity,
    onEditClick: () -> Unit
) {
    val ext = MasakApaThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = item.quantity,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(68.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        CulinaryImage(
            imageKeyOrUrl = item.iconType.ifEmpty { item.name },
            contentDescription = item.name,
            isIngredient = true,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(ext.inputFill)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.category,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        IconButton(onClick = onEditClick, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = "Edit ${item.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PantryGridCard(
    item: PantryIngredientEntity,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = MasakApaThemeTokens.colors
    Surface(
        modifier = modifier.clickable(onClick = onEditClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Box(modifier = Modifier.padding(14.dp)) {
            IconButton(
                onClick = onEditClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(ext.inputFill)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit ${item.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CulinaryImage(
                    imageKeyOrUrl = item.iconType.ifEmpty { item.name },
                    contentDescription = item.name,
                    isIngredient = true,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(ext.inputFill)
                )
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.quantity,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PantryIngredientFormSheet(
    existing: PantryIngredientEntity?,
    defaultCategory: String,
    onDismiss: () -> Unit,
    onSave: (name: String, quantity: String, category: String, isOutOfStock: Boolean) -> Unit,
    onRequestDelete: (PantryIngredientEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = MasakApaThemeTokens.colors

    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var quantity by remember(existing) { mutableStateOf(existing?.quantity ?: "1 bh") }
    var category by remember(existing) { mutableStateOf(existing?.category ?: defaultCategory) }
    var isOutOfStock by remember(existing) { mutableStateOf(existing?.isOutOfStock ?: false) }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "Tambah Bahan" else "Edit Bahan",
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(ext.inputFill)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Tutup",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    validationError = null
                },
                label = { Text("Nama Bahan") },
                placeholder = { Text("mis. Bawang Putih") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ext.inputFill,
                    unfocusedContainerColor = ext.inputFill
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (existing == null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Bawang Putih", "Telur Ayam", "Kecap Manis").forEach { suggestion ->
                        Surface(
                            onClick = {
                                name = suggestion
                                validationError = null
                            },
                            shape = RoundedCornerShape(50),
                            color = ext.blushContainer,
                            contentColor = ext.onBlushContainer
                        ) {
                            Text(
                                text = "+ $suggestion",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = quantity,
                onValueChange = {
                    quantity = it
                    validationError = null
                },
                label = { Text("Jumlah / Satuan") },
                placeholder = { Text("mis. 2 bh, 250 g, 1 gelas") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ext.inputFill,
                    unfocusedContainerColor = ext.inputFill
                ),
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = categoryDropdownExpanded,
                onExpandedChange = { categoryDropdownExpanded = it }
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Kategori") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ext.inputFill,
                        unfocusedContainerColor = ext.inputFill
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = categoryDropdownExpanded,
                    onDismissRequest = { categoryDropdownExpanded = false }
                ) {
                    EDITABLE_CATEGORIES.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                category = cat
                                categoryDropdownExpanded = false
                            }
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ext.inputFill,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Status Stok",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isOutOfStock) "Habis (perlu belanja)" else "Umum (tersedia di dapur)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = !isOutOfStock,
                        onCheckedChange = { available -> isOutOfStock = !available }
                    )
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val cleanName = name.trim()
                    val cleanQty = quantity.trim()
                    when {
                        cleanName.isEmpty() -> validationError = "Nama bahan wajib diisi"
                        cleanQty.isEmpty() -> validationError = "Jumlah/satuan wajib diisi"
                        else -> onSave(cleanName, cleanQty, category, isOutOfStock)
                    }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (existing == null) "Simpan ke Dapur" else "Simpan Perubahan",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            if (existing != null) {
                OutlinedButton(
                    onClick = { onRequestDelete(existing) },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hapus Bahan", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
