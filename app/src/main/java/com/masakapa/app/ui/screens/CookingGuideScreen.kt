package com.masakapa.app.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.masakapa.app.data.model.IngredientMatcher
import com.masakapa.app.data.model.YouTubeUtils
import com.masakapa.app.ui.components.CulinaryImage
import com.masakapa.app.ui.theme.MasakApaThemeTokens
import com.masakapa.app.ui.viewmodel.RecipeDetailViewModel
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookingGuideScreen(
    viewModel: RecipeDetailViewModel,
    onBack: () -> Unit,
    onFinishToHome: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val ext = MasakApaThemeTokens.colors
    val recipe = uiState.recipe
    val steps = uiState.steps

    var currentStepIndex by rememberSaveable { mutableIntStateOf(0) }
    var isTimerRunning by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableIntStateOf(0) }
    var showCompletionDialog by remember { mutableStateOf(false) }
    var showStepJumpSheet by remember { mutableStateOf(false) }
    val doneStepIngredients = remember { mutableStateMapOf<String, Boolean>() }

    val safeIndex = currentStepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
    val activeStep = steps.getOrNull(safeIndex)

    LaunchedEffect(safeIndex, steps.size) {
        isTimerRunning = false
        remainingSeconds = activeStep?.durationSeconds ?: 0
    }

    LaunchedEffect(isTimerRunning) {
        if (isTimerRunning) {
            while (remainingSeconds > 0 && isTimerRunning) {
                delay(1_000L)
                remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
            }
            if (remainingSeconds == 0) {
                isTimerRunning = false
            }
        }
    }

    val targetProgress = if (steps.isNotEmpty()) {
        (safeIndex + 1).toFloat() / steps.size.toFloat()
    } else 0f
    val animatedProgress by animateFloatAsState(targetValue = targetProgress, label = "stepProgress")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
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
                                contentDescription = "Keluar dari panduan masak",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Panduan Masak",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = recipe?.title ?: "Memuat...",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Tappable step badge opens "Semua Langkah" sheet
                    Surface(
                        onClick = { if (steps.isNotEmpty()) showStepJumpSheet = true },
                        shape = RoundedCornerShape(50),
                        color = ext.blushContainer,
                        contentColor = ext.onBlushContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (steps.isNotEmpty()) "${safeIndex + 1} / ${steps.size}" else "0 / 0",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Icon(
                                imageVector = Icons.Outlined.ExpandMore,
                                contentDescription = "Pilih langkah",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Thin linear progress bar
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = ext.inputFill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                )

                // Direct non-sequential step jump pills (1, 2, 3, ..., N)
                if (steps.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(steps) { idx, _ ->
                            val isCurrent = idx == safeIndex
                            val isPast = idx < safeIndex
                            Surface(
                                onClick = { currentStepIndex = idx },
                                shape = RoundedCornerShape(50),
                                color = when {
                                    isCurrent -> MaterialTheme.colorScheme.primary
                                    isPast -> ext.blushContainer
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                contentColor = when {
                                    isCurrent -> MaterialTheme.colorScheme.onPrimary
                                    isPast -> ext.onBlushContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                border = if (!isCurrent && !isPast) {
                                    BorderStroke(1.dp, ext.cardBorder)
                                } else null,
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        },
        bottomBar = {
            if (steps.isNotEmpty()) {
                val isFirst = safeIndex == 0
                val isLast = safeIndex == steps.lastIndex
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (!isFirst) currentStepIndex = safeIndex - 1
                            },
                            enabled = !isFirst,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, ext.cardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text("Sebelumnya", style = MaterialTheme.typography.labelLarge)
                        }

                        Button(
                            onClick = {
                                if (isLast) {
                                    isTimerRunning = false
                                    showCompletionDialog = true
                                } else {
                                    currentStepIndex = safeIndex + 1
                                }
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Text(
                                text = if (isLast) "Selesai Memasak" else "Langkah berikutnya",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (recipe == null || activeStep == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Langkah memasak belum tersedia", style = MaterialTheme.typography.titleMedium)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                val hasLocalMedia = activeStep.mediaUri.isNotBlank()
                val isLocalVideo = hasLocalMedia && activeStep.mediaType == "video"
                val youtubeVideoId = if (!hasLocalMedia) {
                    YouTubeUtils.extractVideoId(activeStep.youtubeUrl)
                } else {
                    null
                }
                val isVideoMode = isLocalVideo || youtubeVideoId != null

                // Step Visual (Local Video > Local Photo > Embedded YouTube > Recipe Hero Image)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(ext.inputFill)
                ) {
                    when {
                        isLocalVideo -> {
                            key(activeStep.mediaUri) {
                                AndroidView(
                                    factory = { ctx ->
                                        VideoView(ctx).apply {
                                            val mediaController = MediaController(ctx)
                                            mediaController.setAnchorView(this)
                                            setMediaController(mediaController)
                                            setVideoURI(Uri.parse(activeStep.mediaUri))
                                            setOnPreparedListener { mp ->
                                                mp.isLooping = true
                                                start()
                                            }
                                        }
                                    },
                                    update = { videoView ->
                                        val targetUri = Uri.parse(activeStep.mediaUri)
                                        if (videoView.tag != activeStep.mediaUri) {
                                            videoView.tag = activeStep.mediaUri
                                            videoView.setVideoURI(targetUri)
                                            videoView.start()
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        hasLocalMedia -> {
                            CulinaryImage(
                                imageKeyOrUrl = activeStep.mediaUri,
                                contentDescription = activeStep.title,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        youtubeVideoId != null -> {
                            key(youtubeVideoId) {
                                EmbeddedYouTubePlayer(
                                    videoId = youtubeVideoId,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        else -> {
                            CulinaryImage(
                                imageKeyOrUrl = recipe.imageUrl,
                                contentDescription = activeStep.title,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    if (!isVideoMode) {
                        StepCountdownControls(
                            remainingSeconds = remainingSeconds,
                            defaultDurationSeconds = activeStep.durationSeconds,
                            isTimerRunning = isTimerRunning,
                            onReset = {
                                isTimerRunning = false
                                remainingSeconds = activeStep.durationSeconds
                            },
                            onTogglePlayPause = {
                                if (remainingSeconds == 0) {
                                    remainingSeconds = activeStep.durationSeconds
                                }
                                isTimerRunning = !isTimerRunning
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                        )
                    }
                }

                if (isVideoMode) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Timer Langkah",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            StepCountdownControls(
                                remainingSeconds = remainingSeconds,
                                defaultDurationSeconds = activeStep.durationSeconds,
                                isTimerRunning = isTimerRunning,
                                onReset = {
                                    isTimerRunning = false
                                    remainingSeconds = activeStep.durationSeconds
                                },
                                onTogglePlayPause = {
                                    if (remainingSeconds == 0) {
                                        remainingSeconds = activeStep.durationSeconds
                                    }
                                    isTimerRunning = !isTimerRunning
                                }
                            )
                        }
                    }
                }

                // Step Instruction Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Langkah ${safeIndex + 1} dari ${steps.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = activeStep.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = activeStep.instruction,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Separate "Untuk langkah ini" Ingredients Card (matching langkah_langkah.html)
                if (activeStep.stepIngredients.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Untuk langkah ini",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                activeStep.stepIngredients.forEachIndexed { idx, rawItem ->
                                    val parts = rawItem.split("·").map { it.trim() }
                                    val ingName = parts.getOrNull(0).orEmpty().ifBlank { rawItem }
                                    val ingQty = parts.getOrNull(1).orEmpty()
                                    val key = "${safeIndex}_$rawItem"
                                    val isDone = doneStepIngredients[key] == true
                                    val normalizedName = IngredientMatcher.normalize(ingName)
                                    val inPantry = uiState.pantryNamesLower.any { pName ->
                                        pName == normalizedName ||
                                            (pName.length >= 3 && normalizedName.contains(pName)) ||
                                            (normalizedName.length >= 3 && pName.contains(normalizedName))
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { doneStepIngredients[key] = !isDone }
                                            .alpha(if (isDone) 0.5f else 1f)
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (ingQty.isNotEmpty()) {
                                            Text(
                                                text = ingQty,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.width(62.dp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        CulinaryImage(
                                            imageKeyOrUrl = ingName,
                                            contentDescription = ingName,
                                            isIngredient = true,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(ext.inputFill)
                                        )

                                        Text(
                                            text = ingName,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )

                                        if (inPantry) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = ext.blushContainer,
                                                contentColor = ext.onBlushContainer
                                            ) {
                                                Text(
                                                    text = "Di kulkas",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (idx < activeStep.stepIngredients.lastIndex) {
                                        HorizontalDivider(
                                            color = ext.cardBorder,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // "Semua Langkah" Bottom Sheet for non-sequential step jumping
    if (showStepJumpSheet && steps.isNotEmpty()) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showStepJumpSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Semua Langkah",
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(
                        onClick = { showStepJumpSheet = false },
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

                steps.forEachIndexed { idx, step ->
                    val isCurrent = idx == safeIndex
                    val isPast = idx < safeIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                currentStepIndex = idx
                                showStepJumpSheet = false
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isCurrent -> MaterialTheme.colorScheme.primary
                                        isPast -> ext.blushContainer
                                        else -> ext.inputFill
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    isCurrent -> MaterialTheme.colorScheme.onPrimary
                                    isPast -> ext.onBlushContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val stepHasLocal = step.mediaUri.isNotBlank()
                            val stepHasYt = !stepHasLocal && YouTubeUtils.extractVideoId(step.youtubeUrl) != null
                            if (stepHasLocal || stepHasYt) {
                                val mediaLabel = when {
                                    stepHasLocal && step.mediaType == "video" -> "Video lokal"
                                    stepHasLocal -> "Foto lokal"
                                    else -> "Video YouTube"
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayCircleOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = mediaLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Text(
                            text = formatSeconds(step.durationSeconds),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (idx < steps.lastIndex) {
                        HorizontalDivider(color = ext.cardBorder)
                    }
                }
            }
        }
    }

    if (showCompletionDialog) {
        AlertDialog(
            onDismissRequest = { showCompletionDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(ext.blushContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Celebration,
                        contentDescription = null,
                        tint = ext.onBlushContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Masakan Siap Disajikan!",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "Semua langkah ${recipe?.title ?: ""} selesai. Selamat menikmati hidangan buatanmu!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCompletionDialog = false
                        onFinishToHome()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Kembali ke Beranda", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCompletionDialog = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tinjau Langkah", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }
}

@Composable
private fun StepCountdownControls(
    remainingSeconds: Int,
    defaultDurationSeconds: Int,
    isTimerRunning: Boolean,
    onReset: () -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (remainingSeconds != defaultDurationSeconds) {
            Surface(
                onClick = onReset,
                shape = CircleShape,
                color = Color(0xFF1C1B1B).copy(alpha = 0.84f),
                contentColor = Color.White,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Reset timer",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Surface(
            onClick = onTogglePlayPause,
            shape = RoundedCornerShape(50),
            color = Color(0xFF1C1B1B).copy(alpha = 0.88f),
            contentColor = Color.White
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isTimerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isTimerRunning) "Jeda timer" else "Mulai timer",
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = formatSeconds(remainingSeconds),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }
}

/**
 * Renders an inline YouTube IFrame inside a lifecycle-aware WebView using an HTTPS app-origin
 * baseUrl so YouTube's embed Origin/Referer validation passes without triggering Error 153.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbeddedYouTubePlayer(
    videoId: String,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val webViewRef = remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(lifecycleOwner, videoId) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> webViewRef.value?.onPause()
                Lifecycle.Event.ON_RESUME -> webViewRef.value?.onResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            webViewRef.value?.apply {
                onPause()
                stopLoading()
                loadUrl("about:blank")
                destroy()
            }
            webViewRef.value = null
        }
    }

    AndroidView(
        factory = { ctx ->
            val origin = "https://${ctx.packageName}"
            val embedSrc = YouTubeUtils.embedUrl(videoId, origin)
            val html = """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
                    <style>
                        html, body {
                            margin: 0;
                            padding: 0;
                            width: 100%;
                            height: 100%;
                            background-color: #000000;
                            overflow: hidden;
                        }
                        iframe {
                            border: 0;
                            width: 100%;
                            height: 100%;
                            display: block;
                        }
                    </style>
                </head>
                <body>
                    <iframe
                        src="$embedSrc"
                        referrerpolicy="strict-origin-when-cross-origin"
                        allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                        frameborder="0">
                    </iframe>
                </body>
                </html>
            """.trimIndent()

            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(android.graphics.Color.BLACK)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val target = request?.url?.toString().orEmpty()
                        return request?.isForMainFrame == true && !target.startsWith(origin)
                    }
                }
                loadDataWithBaseURL("$origin/", html, "text/html", "utf-8", null)
                webViewRef.value = this
            }
        },
        modifier = modifier
    )
}

private fun formatSeconds(totalSeconds: Int): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
