package com.masakapa.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.masakapa.app.R
import com.masakapa.app.data.local.LocalMediaStorage
import com.masakapa.app.ui.navigation.Screen
import com.masakapa.app.ui.theme.MasakApaThemeTokens
import kotlin.math.roundToInt

/**
 * Maps local image keys or ingredient icon types to bundled vector drawables so
 * visuals always render offline without broken images.
 */
@DrawableRes
fun resolveCulinaryDrawable(keyOrUrl: String, isIngredient: Boolean = false): Int {
    val normalized = keyOrUrl.trim().lowercase()
    return when {
        normalized == "local:pad_thai" || normalized.contains("pad thai") || normalized.contains("kwetiau wajan") ->
            R.drawable.img_pad_thai
        normalized == "local:salmon" || normalized.contains("salmon") -> R.drawable.img_salmon
        normalized == "local:rigatoni" || normalized.contains("rigatoni") -> R.drawable.img_rigatoni
        normalized == "local:ayam_teriyaki" || normalized.contains("teriyaki") || normalized.contains("ayam") || normalized.contains("mint segar") ->
            R.drawable.img_ayam_teriyaki
        normalized == "soba" || normalized.contains("soba") -> R.drawable.ing_soba
        normalized == "mint" || normalized.contains("mint") -> R.drawable.ing_mint
        normalized == "paprika" || normalized.contains("paprika") -> R.drawable.ing_paprika
        normalized == "tomato_sauce" || normalized.contains("saus") || normalized.contains("tomat") ->
            R.drawable.ing_saus_tomat
        normalized == "noodles" || normalized.contains("kwetiau") || normalized.contains("pasta") ->
            R.drawable.ing_kwetiau
        normalized == "shrimp" || normalized.contains("udang") -> R.drawable.ing_udang
        isIngredient -> R.drawable.ing_default
        else -> R.drawable.img_default_recipe
    }
}

@Composable
private fun rememberDataUriBitmap(uriOrKey: String): ImageBitmap? {
    return remember(uriOrKey) {
        if (uriOrKey.startsWith("data:image/", ignoreCase = true)) {
            LocalMediaStorage.decodeBase64DataUri(uriOrKey)?.asImageBitmap()
        } else {
            null
        }
    }
}

@Composable
fun CulinaryImage(
    imageKeyOrUrl: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    isIngredient: Boolean = false,
    contentScale: ContentScale = ContentScale.Crop
) {
    val dataBitmap = rememberDataUriBitmap(imageKeyOrUrl)
    val fallbackRes = resolveCulinaryDrawable(imageKeyOrUrl, isIngredient)
    val isUriOrUrl = imageKeyOrUrl.startsWith("http://", ignoreCase = true) ||
        imageKeyOrUrl.startsWith("https://", ignoreCase = true) ||
        imageKeyOrUrl.startsWith("file://", ignoreCase = true) ||
        imageKeyOrUrl.startsWith("content://", ignoreCase = true)

    when {
        dataBitmap != null -> {
            Image(
                bitmap = dataBitmap,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
        isUriOrUrl -> {
            AsyncImage(
                model = imageKeyOrUrl,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale,
                placeholder = painterResource(id = fallbackRes),
                error = painterResource(id = fallbackRes)
            )
        }
        else -> {
            Image(
                painter = painterResource(id = fallbackRes),
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale
            )
        }
    }
}

@Composable
fun BrandPill(modifier: Modifier = Modifier) {
    val ext = MasakApaThemeTokens.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = ext.blushContainer,
        contentColor = ext.onBlushContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.RestaurantMenu,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "MasakApa",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
fun UserAvatarBadge(
    userName: String,
    avatarUri: String = "",
    sizeDp: Int = 44,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = MasakApaThemeTokens.colors
    val initial = userName.trim().firstOrNull()?.uppercase() ?: "K"
    val baseModifier = modifier
        .size(sizeDp.dp)
        .clip(CircleShape)
        .background(ext.blushContainer)
        .border(1.dp, ext.cardBorder, CircleShape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    val dataBitmap = rememberDataUriBitmap(avatarUri)
    Box(
        modifier = baseModifier,
        contentAlignment = Alignment.Center
    ) {
        when {
            dataBitmap != null -> {
                Image(
                    bitmap = dataBitmap,
                    contentDescription = userName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            avatarUri.isNotBlank() -> {
                AsyncImage(
                    model = avatarUri,
                    contentDescription = userName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Text(
                    text = initial,
                    style = if (sizeDp <= 24) {
                        MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    } else {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    },
                    color = ext.onBlushContainer
                )
            }
        }
    }
}

@Composable
fun MasakApaTopBar(
    userName: String,
    avatarUri: String = "",
    pantryCount: Int,
    onAvatarClick: () -> Unit,
    onPantryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = MasakApaThemeTokens.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatarBadge(
            userName = userName,
            avatarUri = avatarUri,
            sizeDp = 44,
            onClick = onAvatarClick
        )

        Surface(
            onClick = onPantryClick,
            shape = RoundedCornerShape(50),
            color = ext.blushContainer,
            contentColor = ext.onBlushContainer
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Kitchen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "$pantryCount bahan",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun MasakApaSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = MasakApaThemeTokens.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Hapus pencarian",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MasakApaFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = MasakApaThemeTokens.colors
    Surface(
        modifier = modifier,
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        border = if (selected) null else BorderStroke(1.dp, ext.cardBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            maxLines = 1
        )
    }
}

@Composable
fun StarRatingRow(
    rating: Float,
    modifier: Modifier = Modifier
) {
    val ext = MasakApaThemeTokens.colors
    val filledStars = rating.roundToInt().coerceIn(0, 5)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..5) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = if (i <= filledStars) ext.starAmber else ext.cardBorder,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun MasakApaBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    val ext = MasakApaThemeTokens.colors
    Column {
        HorizontalDivider(thickness = 1.dp, color = ext.cardBorder)
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            val items = listOf(
                Triple(Screen.Home.route, "Beranda", Icons.Filled.Home to Icons.Outlined.Home),
                Triple(Screen.Pantry.route, "Bahan", Icons.Filled.Kitchen to Icons.Outlined.Kitchen),
                Triple(
                    Screen.Saved.route,
                    "Resep",
                    Icons.AutoMirrored.Filled.MenuBook to Icons.AutoMirrored.Outlined.MenuBook
                )
            )
            items.forEach { (route, label, icons) ->
                val selected = currentRoute == route
                NavigationBarItem(
                    selected = selected,
                    onClick = { onNavigate(route) },
                    icon = {
                        Icon(
                            imageVector = if (selected) icons.first else icons.second,
                            contentDescription = label
                        )
                    },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        indicatorColor = ext.blushContainer
                    )
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val ext = MasakApaThemeTokens.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(ext.blushContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ext.onBlushContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun DeleteConfirmationDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Hapus", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}
