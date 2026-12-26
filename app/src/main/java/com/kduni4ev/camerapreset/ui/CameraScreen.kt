package com.kduni4ev.camerapreset.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kduni4ev.camerapreset.camera.ProCameraController
import com.kduni4ev.camerapreset.data.CameraPreset
import com.kduni4ev.camerapreset.data.FlashMode
import com.kduni4ev.camerapreset.ui.components.EditPresetDialog
import com.kduni4ev.camerapreset.ui.components.PresetArchiveSheet
import com.kduni4ev.camerapreset.ui.components.ProControlsPanel
import com.kduni4ev.camerapreset.ui.components.SavePresetDialog
import com.kduni4ev.camerapreset.ui.theme.ProAmber
import com.kduni4ev.camerapreset.ui.theme.ProBackground
import com.kduni4ev.camerapreset.ui.theme.ProOnSurface
import com.kduni4ev.camerapreset.ui.theme.ProOnSurfaceMuted
import com.kduni4ev.camerapreset.ui.theme.ProSurface
import com.kduni4ev.camerapreset.viewmodel.CameraViewModel
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun CameraScreen(
    viewModel: CameraViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (!hasCameraPermission) {
        PermissionRequestView(
            onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) }
        )
        return
    }

    val uiState by viewModel.uiState.collectAsState()
    val presets by viewModel.presets.collectAsState()

    val cameraController = remember { ProCameraController(context) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    var showArchiveSheet by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetBeingEdited by remember { mutableStateOf<CameraPreset?>(null) }

    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var shutterFlashVisible by remember { mutableStateOf(false) }

    // Clear focus reticle after 1.5s
    LaunchedEffect(focusTapOffset) {
        if (focusTapOffset != null) {
            delay(1400L)
            focusTapOffset = null
        }
    }

    // Bind camera when PreviewView is ready or lens facing changes
    LaunchedEffect(previewViewRef, uiState.settings.lensFacing) {
        val pv = previewViewRef ?: return@LaunchedEffect
        if (!cameraController.isBoundTo(uiState.settings.lensFacing)) {
            cameraController.bindCamera(
                lifecycleOwner = lifecycleOwner,
                previewView = pv,
                settings = uiState.settings,
                onCapabilitiesReady = { caps -> viewModel.onCapabilitiesUpdated(caps) },
                onError = { err -> viewModel.showStatus(err) }
            )
        }
    }

    // Apply pro settings in real time whenever settings change
    LaunchedEffect(uiState.settings) {
        cameraController.applySettings(uiState.settings)
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraController.unbind()
        }
    }

    val flashAlpha by animateFloatAsState(
        targetValue = if (shutterFlashVisible) 0.75f else 0f,
        label = "shutterFlash"
    )
    LaunchedEffect(shutterFlashVisible) {
        if (shutterFlashVisible) {
            delay(130L)
            shutterFlashVisible = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ProBackground)
    ) {
        // 1. Live Camera Preview
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    setOnTouchListener { v, event ->
                        if (event.action == MotionEvent.ACTION_UP) {
                            focusTapOffset = Offset(event.x, event.y)
                            if (uiState.settings.isManualFocus) {
                                viewModel.setAutoFocus()
                            }
                            cameraController.focusOnPoint(this, event.x, event.y)
                            v.performClick()
                        }
                        true
                    }
                }.also { previewViewRef = it }
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Rule-of-thirds Grid Overlay
        if (uiState.settings.gridEnabled) {
            GridOverlay(modifier = Modifier.fillMaxSize())
        }

        // 3. Tap-to-focus Reticle
        focusTapOffset?.let { pos ->
            Box(
                modifier = Modifier
                    .offset { IntOffset((pos.x - 36).roundToInt(), (pos.y - 36).roundToInt()) }
                    .size(72.dp)
                    .border(1.5.dp, ProAmber, RoundedCornerShape(8.dp))
            )
        }

        // 4. Shutter Flash Feedback
        if (flashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(flashAlpha)
                    .background(Color.White)
            )
        }

        // 5. Top Gradient & HUD Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Active Preset Badge (tap to open archive)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(ProSurface.copy(alpha = 0.85f))
                        .border(
                            1.dp,
                            if (uiState.activePresetName != null) ProAmber.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.15f),
                            RoundedCornerShape(20.dp)
                        )
                        .clickable { showArchiveSheet = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkBorder,
                        contentDescription = "Архив пресетов",
                        tint = ProAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    val title = buildString {
                        append(uiState.activePresetName ?: "Без пресета")
                        if (uiState.isModifiedFromPreset) append("*")
                    }
                    Text(
                        text = title,
                        color = ProOnSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Quick Top Controls
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (uiState.capabilities.hasFlash) {
                        IconButton(onClick = { viewModel.cycleFlashMode() }, modifier = Modifier.size(38.dp)) {
                            val icon = when (uiState.settings.flashMode) {
                                FlashMode.OFF -> Icons.Default.FlashOff
                                FlashMode.AUTO -> Icons.Default.FlashAuto
                                FlashMode.ON -> Icons.Default.FlashOn
                                FlashMode.TORCH -> Icons.Default.Highlight
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = "Вспышка",
                                tint = if (uiState.settings.flashMode == FlashMode.OFF) ProOnSurface else ProAmber
                            )
                        }
                    }

                    IconButton(onClick = { viewModel.cycleTimer() }, modifier = Modifier.size(38.dp)) {
                        if (uiState.settings.timerSeconds == 0) {
                            Icon(Icons.Default.TimerOff, contentDescription = "Таймер", tint = ProOnSurface)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Timer, contentDescription = "Таймер", tint = ProAmber, modifier = Modifier.size(18.dp))
                                Text("${uiState.settings.timerSeconds}", color = ProAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    IconButton(onClick = { viewModel.toggleGrid() }, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = if (uiState.settings.gridEnabled) Icons.Default.GridOn else Icons.Default.GridOff,
                            contentDescription = "Сетка",
                            tint = if (uiState.settings.gridEnabled) ProAmber else ProOnSurface
                        )
                    }

                    IconButton(onClick = { viewModel.resetToAuto() }, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Сброс на Авто",
                            tint = ProOnSurface
                        )
                    }
                }
            }

            // Status Toast Pill
            AnimatedVisibility(
                visible = uiState.statusMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .border(1.dp, ProAmber.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = uiState.statusMessage.orEmpty(),
                        color = ProOnSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // 6. Countdown Overlay (if timer active)
        if (uiState.countdownSeconds > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable { viewModel.cancelCountdown() },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${uiState.countdownSeconds}",
                        fontSize = 96.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProAmber
                    )
                    Text(
                        text = "Нажмите для отмены",
                        fontSize = 13.sp,
                        color = ProOnSurface
                    )
                }
            }
        }

        // 7. Bottom Control Deck: Quick Preset Strip + Pro Controls + Shutter Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f), Color.Black.copy(alpha = 0.96f))
                    )
                )
                .navigationBarsPadding()
                .padding(top = 12.dp, bottom = 14.dp)
        ) {
            // Quick Preset Strip for 1-tap switching!
            QuickPresetStrip(
                presets = presets,
                activePresetId = uiState.activePresetId,
                onSelectPreset = { viewModel.applyPreset(it) },
                onSaveClick = { showSaveDialog = true },
                onOpenArchiveClick = { showArchiveSheet = true }
            )

            Spacer(Modifier.height(4.dp))

            // Pro Manual Controls
            ProControlsPanel(
                settings = uiState.settings,
                capabilities = uiState.capabilities,
                selectedTab = uiState.selectedTab,
                onSelectTab = { viewModel.selectTab(it) },
                onSetAutoExposure = { viewModel.setAutoExposure() },
                onSetIso = { viewModel.setManualIso(it) },
                onSetShutter = { viewModel.setManualShutter(it) },
                onSetEv = { viewModel.setExposureCompensation(it) },
                onSetAutoFocus = { viewModel.setAutoFocus() },
                onSetManualFocus = { viewModel.setManualFocus(it) },
                onSetWbMode = { viewModel.setWhiteBalanceMode(it) },
                onSetWbKelvin = { viewModel.setWhiteBalanceKelvin(it) },
                onSetZoom = { viewModel.setZoom(it) }
            )

            Spacer(Modifier.height(10.dp))

            // Shutter Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Gallery / Last Photo button
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(ProSurface.copy(alpha = 0.85f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable {
                            openInGallery(context, uiState.lastCapturedUri)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = "Галерея",
                        tint = if (uiState.lastCapturedUri != null) ProAmber else ProOnSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Shutter Button
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(if (uiState.isCapturing) ProAmber else Color.White)
                        .clickable(enabled = !uiState.isCapturing) {
                            viewModel.triggerCapture {
                                shutterFlashVisible = true
                                cameraController.takePhoto(
                                    presetName = uiState.activePresetName,
                                    onSaved = { uri -> viewModel.onPhotoSaved(uri) },
                                    onError = { err -> viewModel.onPhotoError(err) }
                                )
                            }
                        }
                )

                // Switch Camera Button
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(ProSurface.copy(alpha = 0.85f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable { viewModel.toggleLensFacing() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Cameraswitch,
                        contentDescription = "Переключить камеру",
                        tint = ProOnSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }

    // Archive Bottom Sheet
    if (showArchiveSheet) {
        PresetArchiveSheet(
            presets = presets,
            activePresetId = uiState.activePresetId,
            onDismiss = { showArchiveSheet = false },
            onApplyPreset = { viewModel.applyPreset(it) },
            onOpenSaveDialog = { showSaveDialog = true },
            onToggleFavorite = { viewModel.toggleFavoritePreset(it) },
            onRenamePreset = { presetBeingEdited = it },
            onDuplicatePreset = { viewModel.duplicatePreset(it) },
            onDeletePreset = { viewModel.deletePreset(it) }
        )
    }

    // Save Preset Dialog
    if (showSaveDialog) {
        SavePresetDialog(
            currentSettings = uiState.settings,
            activePresetName = uiState.activePresetName,
            canOverwriteActive = uiState.activePresetId != null && uiState.isModifiedFromPreset,
            onDismiss = { showSaveDialog = false },
            onSaveNew = { name, desc, fav ->
                viewModel.saveCurrentAsNewPreset(name, desc, fav)
            },
            onOverwriteActive = { viewModel.overwriteActivePreset() }
        )
    }

    // Rename Preset Dialog
    presetBeingEdited?.let { editing ->
        EditPresetDialog(
            preset = editing,
            onDismiss = { presetBeingEdited = null },
            onSave = { newName, newDesc ->
                viewModel.renamePreset(editing.id, newName, newDesc)
            }
        )
    }
}

@Composable
private fun QuickPresetStrip(
    presets: List<CameraPreset>,
    activePresetId: String?,
    onSelectPreset: (CameraPreset) -> Unit,
    onSaveClick: () -> Unit,
    onOpenArchiveClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Save current settings button
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(ProAmber)
                .clickable(onClick = onSaveClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(3.dp))
            Text(
                text = "Сохранить",
                color = Color.Black,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // One-tap preset chips from the user's archive
        presets.forEach { preset ->
            val selected = preset.id == activePresetId
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (selected) ProAmber.copy(alpha = 0.25f) else ProSurface.copy(alpha = 0.80f))
                    .border(
                        1.dp,
                        if (selected) ProAmber else Color.White.copy(alpha = 0.14f),
                        RoundedCornerShape(18.dp)
                    )
                    .clickable { onSelectPreset(preset) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (preset.isFavorite) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = ProAmber,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = preset.name,
                    color = if (selected) ProAmber else ProOnSurface,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }

        // Open full archive chip
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(ProSurface.copy(alpha = 0.80f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                .clickable(onClick = onOpenArchiveClick)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = "Архив →",
                color = ProOnSurfaceMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun GridOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val lineColor = Color.White.copy(alpha = 0.22f)
        val stroke = 1.dp.toPx()
        val thirdW = size.width / 3f
        val thirdH = size.height / 3f
        drawLine(lineColor, Offset(thirdW, 0f), Offset(thirdW, size.height), stroke)
        drawLine(lineColor, Offset(thirdW * 2, 0f), Offset(thirdW * 2, size.height), stroke)
        drawLine(lineColor, Offset(0f, thirdH), Offset(size.width, thirdH), stroke)
        drawLine(lineColor, Offset(0f, thirdH * 2), Offset(size.width, thirdH * 2), stroke)
    }
}

@Composable
private fun PermissionRequestView(onRequestPermission: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ProBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Доступ к камере",
                color = ProOnSurface,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Чтобы настраивать фокус, экспозицию, ISO и сохранять пресеты съёмки, разрешите доступ к камере.",
                color = ProOnSurfaceMuted,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(containerColor = ProAmber, contentColor = Color.Black)
            ) {
                Text("Разрешить камеру", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun openInGallery(context: android.content.Context, uri: Uri?) {
    val intent = if (uri != null) {
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_VIEW).apply {
            type = "image/*"
        }
    }
    runCatching { context.startActivity(intent) }
}
