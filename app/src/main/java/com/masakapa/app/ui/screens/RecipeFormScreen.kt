package com.masakapa.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masakapa.app.data.local.LocalMediaStorage
import com.masakapa.app.data.local.entity.PantryIngredientEntity
import com.masakapa.app.data.model.YouTubeUtils
import com.masakapa.app.ui.components.CulinaryImage
import com.masakapa.app.ui.components.EmptyStateCard
import com.masakapa.app.ui.components.MasakApaSearchBar
import com.masakapa.app.ui.theme.MasakApaThemeTokens
import com.masakapa.app.ui.viewmodel.IngredientDraft
import com.masakapa.app.ui.viewmodel.RecipeFormViewModel

private val RECIPE_CATEGORIES = listOf(
    "Menu Harian",
    "Makan Malam",
    "Cepat & Sehat",
    "Sarapan",
    "Camilan"
)

private val RECIPE_TAGS = listOf(
    "Vegetarian",
    "Daging",
    "Bebas Gluten",
    "Sayuran",
    "Mudah",
    "Sulit"
)

private val COVER_PRESETS = listOf(
    "local:salmon",
    "local:rigatoni",
    "local:pad_thai",
    "local:ayam_teriyaki"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecipeFormScreen(
    viewModel: RecipeFormViewModel,
    onBack: () -> Unit,
    onSaved: (Int) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pantryItems by viewModel.pantryItems.collectAsStateWithLifecycle()
    val ext = MasakApaThemeTokens.colors
    val context = LocalContext.current

    var categoryExpanded by remember { mutableStateOf(false) }
    var showIngredientPickerModal by remember { mutableStateOf(false) }
    var activeIngredientPickerIndex by remember { mutableIntStateOf(-1) }
    var activeStepMediaIndex by remember { mutableIntStateOf(-1) }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            LocalMediaStorage.copyUriToInternalStorage(context, uri, "cover")?.let { saved ->
                viewModel.onCoverImageSelected(saved.filePath)
            }
        }
    }

    val ingredientImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val targetIdx = activeIngredientPickerIndex
        if (uri != null && targetIdx in uiState.ingredients.indices) {
            LocalMediaStorage.copyUriToInternalStorage(context, uri, "ing")?.let { saved ->
                val current = uiState.ingredients[targetIdx]
                viewModel.updateIngredient(targetIdx, current.copy(imageUri = saved.filePath))
            }
        }
    }

    val stepMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val targetIdx = activeStepMediaIndex
        if (uri != null && targetIdx in uiState.steps.indices) {
            LocalMediaStorage.copyUriToInternalStorage(context, uri, "step")?.let { saved ->
                val current = uiState.steps[targetIdx]
                viewModel.updateStep(
                    targetIdx,
                    current.copy(
                        mediaUri = saved.filePath,
                        mediaType = saved.mediaType,
                        youtubeUrl = ""
                    )
                )
            }
        }
    }

    val availableStepIngredients = remember(uiState.ingredients) {
        viewModel.availableStepIngredientLabels()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Kembali",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = if (uiState.isEditMode) "Edit Resep" else "Tambah Resep Baru",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.size(44.dp))
            }
        },
        bottomBar = {
            if (!uiState.unauthorizedEdit && uiState.isLoaded) {
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { viewModel.saveRecipe(onSaved) },
                        enabled = !uiState.isSaving,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .height(54.dp)
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (uiState.isEditMode) "Perbarui Resep" else "Simpan Resep",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (!uiState.isLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (uiState.unauthorizedEdit) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Outlined.Lock,
                    title = "Akses Ditolak",
                    subtitle = "Kamu tidak dapat mengedit resep milik pengguna lain.",
                    actionLabel = "Kembali",
                    onAction = onBack
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (uiState.errorMessage != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = uiState.errorMessage!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                // Basic Info + Cover Picker Card (matching tambah_resep.html)
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text("Foto Sampul", style = MaterialTheme.typography.labelLarge)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(168.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(ext.inputFill)
                                    .border(1.dp, ext.cardBorder, RoundedCornerShape(16.dp))
                            ) {
                                CulinaryImage(
                                    imageKeyOrUrl = uiState.coverImageUri,
                                    contentDescription = "Pratinjau foto sampul resep",
                                    modifier = Modifier.fillMaxSize()
                                )

                                Surface(
                                    onClick = { coverPickerLauncher.launch("image/*") },
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF1C1B1B).copy(alpha = 0.85f),
                                    contentColor = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PhotoCamera,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text("Pilih Foto", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }

                            // 4 Quick Cover Presets
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                COVER_PRESETS.forEach { preset ->
                                    val isSelected = uiState.coverImageUri == preset
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    ext.cardBorder
                                                },
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable { viewModel.onCoverImageSelected(preset) }
                                    ) {
                                        CulinaryImage(
                                            imageKeyOrUrl = preset,
                                            contentDescription = preset,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = uiState.title,
                                onValueChange = viewModel::onTitleChange,
                                label = { Text("Nama Resep") },
                                placeholder = { Text("mis. Nasi Goreng Kampung") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = ext.inputFill,
                                    unfocusedContainerColor = ext.inputFill
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            ExposedDropdownMenuBox(
                                expanded = categoryExpanded,
                                onExpandedChange = { categoryExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = uiState.category,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Kategori") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded)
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
                                    expanded = categoryExpanded,
                                    onDismissRequest = { categoryExpanded = false }
                                ) {
                                    RECIPE_CATEGORIES.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(cat) },
                                            onClick = {
                                                viewModel.onCategoryChange(cat)
                                                categoryExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = uiState.cookingTimeText,
                                    onValueChange = viewModel::onCookingTimeChange,
                                    label = { Text("Waktu (mnt)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = ext.inputFill,
                                        unfocusedContainerColor = ext.inputFill
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = uiState.servingsText,
                                    onValueChange = viewModel::onServingsChange,
                                    label = { Text("Porsi") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = ext.inputFill,
                                        unfocusedContainerColor = ext.inputFill
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedTextField(
                                value = uiState.description,
                                onValueChange = viewModel::onDescriptionChange,
                                label = { Text("Deskripsi Singkat") },
                                placeholder = { Text("mis. Tumisan hangat dengan bumbu sederhana dari kulkas") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = ext.inputFill,
                                    unfocusedContainerColor = ext.inputFill
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Tag Resep", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RECIPE_TAGS.forEach { tag ->
                                        val selected = tag in uiState.selectedTags
                                        Surface(
                                            onClick = { viewModel.toggleTag(tag) },
                                            shape = RoundedCornerShape(50),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                ext.inputFill
                                            },
                                            contentColor = if (selected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            border = if (selected) null else BorderStroke(1.dp, ext.cardBorder)
                                        ) {
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bahan-bahan Container
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Bahan-bahan", style = MaterialTheme.typography.titleLarge)
                                Button(
                                    onClick = { showIngredientPickerModal = true },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Bahan", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            uiState.ingredients.forEachIndexed { index, ing ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ext.inputFill,
                                    border = BorderStroke(1.dp, ext.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = ing.name,
                                                onValueChange = {
                                                    viewModel.updateIngredient(index, ing.copy(name = it))
                                                },
                                                placeholder = { Text("Nama bahan") },
                                                singleLine = true,
                                                shape = RoundedCornerShape(10.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = ing.amount,
                                                onValueChange = {
                                                    viewModel.updateIngredient(index, ing.copy(amount = it))
                                                },
                                                placeholder = { Text("Takaran") },
                                                singleLine = true,
                                                shape = RoundedCornerShape(10.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                                ),
                                                modifier = Modifier.width(105.dp)
                                            )
                                            if (uiState.ingredients.size > 1) {
                                                IconButton(
                                                    onClick = { viewModel.removeIngredientRow(index) },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Close,
                                                        contentDescription = "Hapus bahan",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                onClick = {
                                                    activeIngredientPickerIndex = index
                                                    ingredientImageLauncher.launch("image/*")
                                                },
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, ext.cardBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Image,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = if (ing.imageUri.isNotBlank()) {
                                                            "Ganti Gambar"
                                                        } else {
                                                            "Gambar (Opsional)"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            }

                                            if (ing.imageUri.isNotBlank()) {
                                                CulinaryImage(
                                                    imageKeyOrUrl = ing.imageUri,
                                                    contentDescription = ing.name,
                                                    isIngredient = true,
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .border(1.dp, ext.cardBorder, CircleShape)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Langkah Memasak Container (with local photo/video picker + YouTube link)
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Langkah Memasak", style = MaterialTheme.typography.titleLarge)
                                Button(
                                    onClick = viewModel::addStepRow,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Langkah", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            uiState.steps.forEachIndexed { index, step ->
                                val hasLocalMedia = step.mediaUri.isNotBlank()
                                val isYtValid = hasLocalMedia || YouTubeUtils.isValidYouTubeUrl(step.youtubeUrl)

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ext.inputFill,
                                    border = BorderStroke(1.dp, ext.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = ext.blushContainer,
                                                contentColor = ext.onBlushContainer
                                            ) {
                                                Text(
                                                    text = "Langkah ${index + 1}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                            if (uiState.steps.size > 1) {
                                                IconButton(
                                                    onClick = { viewModel.removeStepRow(index) },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Close,
                                                        contentDescription = "Hapus langkah",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = step.title,
                                                onValueChange = {
                                                    viewModel.updateStep(index, step.copy(title = it))
                                                },
                                                placeholder = { Text("Judul langkah") },
                                                singleLine = true,
                                                shape = RoundedCornerShape(10.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = step.durationMinutesText,
                                                onValueChange = {
                                                    viewModel.updateStep(
                                                        index,
                                                        step.copy(durationMinutesText = it.filter { ch -> ch.isDigit() })
                                                    )
                                                },
                                                label = { Text("Mnt") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                                ),
                                                modifier = Modifier.width(76.dp)
                                            )
                                        }

                                        OutlinedTextField(
                                            value = step.instruction,
                                            onValueChange = {
                                                viewModel.updateStep(index, step.copy(instruction = it))
                                            },
                                            placeholder = { Text("Instruksi detail langkah ini...") },
                                            minLines = 2,
                                            maxLines = 4,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        // Dynamic "Bahan yang dipakai:" chips
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "Bahan yang dipakai:",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (availableStepIngredients.isEmpty()) {
                                                Text(
                                                    text = "Tambahkan bahan di atas terlebih dahulu",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    availableStepIngredients.forEach { label ->
                                                        val checked = label in step.selectedIngredients
                                                        Surface(
                                                            onClick = { viewModel.toggleStepIngredient(index, label) },
                                                            shape = RoundedCornerShape(50),
                                                            color = if (checked) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.surface
                                                            },
                                                            contentColor = if (checked) {
                                                                MaterialTheme.colorScheme.onPrimary
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface
                                                            },
                                                            border = if (checked) null else BorderStroke(1.dp, ext.cardBorder)
                                                        ) {
                                                            Text(
                                                                text = label,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Local Photo/Video Attachment Row
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                onClick = {
                                                    activeStepMediaIndex = index
                                                    stepMediaLauncher.launch(arrayOf("image/*", "video/*"))
                                                },
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, ext.cardBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.PermMedia,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = if (step.mediaUri.isNotBlank()) {
                                                            if (step.mediaType == "video") "Ganti Video Lokal" else "Ganti Foto Lokal"
                                                        } else {
                                                            "Foto / Video Lokal"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            }

                                            if (step.mediaUri.isNotBlank()) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = if (step.mediaType == "video") "Video terlampir" else "Foto terlampir",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ext.successGreen
                                                    )
                                                    IconButton(
                                                        onClick = {
                                                            viewModel.updateStep(
                                                                index,
                                                                step.copy(mediaUri = "", mediaType = "")
                                                            )
                                                        },
                                                        modifier = Modifier.size(22.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Close,
                                                            contentDescription = "Hapus lampiran",
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // YouTube Reference Video URL input (disabled when local photo/video is attached)
                                        OutlinedTextField(
                                            value = if (hasLocalMedia) "" else step.youtubeUrl,
                                            onValueChange = {
                                                if (!hasLocalMedia) {
                                                    viewModel.updateStep(index, step.copy(youtubeUrl = it))
                                                }
                                            },
                                            enabled = !hasLocalMedia,
                                            label = { Text("Video Referensi YouTube (Opsional)") },
                                            placeholder = { Text("https://www.youtube.com/watch?v=...") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.PlayCircleOutline,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            isError = !hasLocalMedia && !isYtValid,
                                            supportingText = when {
                                                hasLocalMedia -> {
                                                    {
                                                        Text(
                                                            "Link YouTube tidak berlaku karena foto/video lokal sudah diunggah. Hapus lampiran lokal untuk memakai YouTube."
                                                        )
                                                    }
                                                }
                                                !isYtValid -> {
                                                    {
                                                        Text(
                                                            "Masukkan URL video YouTube yang valid (youtube.com/watch?v=... atau youtu.be/...)"
                                                        )
                                                    }
                                                }
                                                step.youtubeUrl.isNotBlank() -> {
                                                    {
                                                        Text(
                                                            text = "Video YouTube akan tampil langsung di kotak media panduan masak.",
                                                            color = ext.successGreen
                                                        )
                                                    }
                                                }
                                                else -> null
                                            },
                                            singleLine = true,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                                disabledContainerColor = ext.inputFill.copy(alpha = 0.6f)
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showIngredientPickerModal) {
        RecipeIngredientPickerDialog(
            pantryItems = pantryItems,
            onPickFromPantry = { item ->
                viewModel.addIngredientDraft(
                    IngredientDraft(name = item.name, amount = item.quantity, imageUri = "")
                )
                showIngredientPickerModal = false
            },
            onAddNewIngredient = { draft ->
                viewModel.addIngredientDraft(draft)
                showIngredientPickerModal = false
            },
            onDismiss = { showIngredientPickerModal = false }
        )
    }
}

@Composable
private fun RecipeIngredientPickerDialog(
    pantryItems: List<PantryIngredientEntity>,
    onPickFromPantry: (PantryIngredientEntity) -> Unit,
    onAddNewIngredient: (IngredientDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = MasakApaThemeTokens.colors
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Dari Kulkas, 1 = Bahan Baru
    var search by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf("Semua") }

    var newName by remember { mutableStateOf("") }
    var newAmount by remember { mutableStateOf("") }
    var newImageUri by remember { mutableStateOf("") }
    var newIngError by remember { mutableStateOf<String?>(null) }

    val newIngImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            LocalMediaStorage.copyUriToInternalStorage(context, uri, "ing_new")?.let { saved ->
                newImageUri = saved.filePath
            }
        }
    }

    val filteredPantry = remember(pantryItems, search, selectedTag) {
        val q = search.trim().lowercase()
        pantryItems.filter { item ->
            val matchCat = selectedTag == "Semua" || item.category.equals(selectedTag, ignoreCase = true)
            val matchQ = q.isEmpty() || item.name.lowercase().contains(q)
            matchCat && matchQ
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tambah Bahan", style = MaterialTheme.typography.titleLarge)
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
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

                // Modal Tabs: Dari Kulkas | Bahan Baru
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ext.inputFill,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Dari Kulkas", "Bahan Baru").forEachIndexed { idx, label ->
                            val active = selectedTab == idx
                            Surface(
                                onClick = { selectedTab = idx },
                                shape = RoundedCornerShape(50),
                                color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                if (selectedTab == 0) {
                    MasakApaSearchBar(
                        query = search,
                        placeholder = "Cari bahan di kulkas...",
                        onQueryChange = { search = it }
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Semua", "Protein", "Sayur & Rempah", "Bahan Pokok", "Bumbu & Saus")) { tag ->
                            val active = selectedTag == tag
                            Surface(
                                onClick = { selectedTag = tag },
                                shape = RoundedCornerShape(50),
                                color = if (active) MaterialTheme.colorScheme.primary else ext.inputFill,
                                contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    if (filteredPantry.isEmpty()) {
                        Text(
                            text = "Tidak ada bahan yang cocok di kulkas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val rows = filteredPantry.chunked(2)
                            items(rows) { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        Surface(
                                            onClick = { onPickFromPantry(item) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = ext.inputFill,
                                            border = BorderStroke(1.dp, ext.cardBorder),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                CulinaryImage(
                                                    imageKeyOrUrl = item.iconType.ifEmpty { item.name },
                                                    contentDescription = item.name,
                                                    isIngredient = true,
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(CircleShape)
                                                )
                                                Text(
                                                    text = item.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = item.quantity,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = {
                            newName = it
                            newIngError = null
                        },
                        label = { Text("Nama Bahan") },
                        placeholder = { Text("mis. Bawang Putih") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ext.inputFill,
                            unfocusedContainerColor = ext.inputFill
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newAmount,
                        onValueChange = { newAmount = it },
                        label = { Text("Takaran / Jumlah") },
                        placeholder = { Text("mis. 3 siung") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ext.inputFill,
                            unfocusedContainerColor = ext.inputFill
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { newIngImageLauncher.launch("image/*") },
                            shape = RoundedCornerShape(50),
                            color = ext.inputFill,
                            border = BorderStroke(1.dp, ext.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (newImageUri.isNotBlank()) "Ganti Gambar" else "Gambar (Opsional)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        if (newImageUri.isNotBlank()) {
                            CulinaryImage(
                                imageKeyOrUrl = newImageUri,
                                contentDescription = "Pratinjau",
                                isIngredient = true,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }

                    if (newIngError != null) {
                        Text(
                            text = newIngError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            if (newName.trim().isEmpty()) {
                                newIngError = "Nama bahan wajib diisi"
                            } else {
                                onAddNewIngredient(
                                    IngredientDraft(
                                        name = newName.trim(),
                                        amount = newAmount.trim().ifEmpty { "Secukupnya" },
                                        imageUri = newImageUri
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Tambahkan ke Resep", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
