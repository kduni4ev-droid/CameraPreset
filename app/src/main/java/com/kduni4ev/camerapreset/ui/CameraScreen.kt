package com.kduni4ev.camerapreset.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kduni4ev.camerapreset.BuildConfig
import com.kduni4ev.camerapreset.camera.ProCameraController
import com.kduni4ev.camerapreset.data.AspectRatioOption
import com.kduni4ev.camerapreset.data.CameraPreset
import com.kduni4ev.camerapreset.data.ColorTonePreset
import com.kduni4ev.camerapreset.data.FlashMode
import com.kduni4ev.camerapreset.data.ProUiStyle
import com.kduni4ev.camerapreset.ui.components.CameraSettingsScreen
import com.kduni4ev.camerapreset.ui.components.EditPresetDialog
import com.kduni4ev.camerapreset.ui.components.PresetArchiveSheet
import com.kduni4ev.camerapreset.ui.components.ProControlsPanel
import com.kduni4ev.camerapreset.ui.components.SavePresetDialog
import com.kduni4ev.camerapreset.ui.theme.ProAmber
import com.kduni4ev.camerapreset.ui.theme.ProBackground
import com.kduni4ev.camerapreset.ui.theme.ProCapsule
import com.kduni4ev.camerapreset.ui.theme.ProOnSurface
import com.kduni4ev.camerapreset.ui.theme.ProOnSurfaceMuted
import com.kduni4ev.camerapreset.ui.theme.ProSurface
import com.kduni4ev.camerapreset.updater.GitHubUpdater
import com.kduni4ev.camerapreset.updater.ReleaseInfo
import com.kduni4ev.camerapreset.updater.UpdateCheckResult
import com.kduni4ev.camerapreset.viewmodel.CameraViewModel
import com.kduni4ev.camerapreset.viewmodel.ProControlTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class LensOption(val label: String, val zoom: Float)

@Composable
fun CameraScreen(
    viewModel: CameraViewModel = viewModel()
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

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

    var showPresetStrip by remember { mutableStateOf(true) }
    var showArchiveSheet by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var presetBeingEdited by remember { mutableStateOf<CameraPreset?>(null) }

    // GitHub Auto-Update state
    var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var downloadedApkFile by remember { mutableStateOf<File?>(null) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var updateError by remember { mutableStateOf<String?>(null) }
    var settingsUpdateStatus by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        when (val result = GitHubUpdater.checkForUpdate()) {
            is UpdateCheckResult.UpdateAvailable -> {
                availableRelease = result.release
                settingsUpdateStatus = "Доступна версия v${result.release.versionName}"
            }
            else -> Unit
        }
    }

    var lastThumbBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uiState.lastCapturedUri) {
        val uri = uiState.lastCapturedUri ?: return@LaunchedEffect
        lastThumbBitmap = withContext(Dispatchers.IO) { loadThumbnail(context, uri) }
    }

    // Accelerometer horizon tilt angle
    var tiltDegrees by remember { mutableFloatStateOf(0f) }
    DisposableEffect(uiState.settings.levelEnabled) {
        if (!uiState.settings.levelEnabled) {
            onDispose { }
        } else {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val angle = Math.toDegrees(atan2(event.values[0].toDouble(), event.values[1].toDouble())).toFloat()
                    tiltDegrees = tiltDegrees * 0.80f + angle * 0.20f
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            if (accel != null) sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm?.unregisterListener(listener) }
        }
    }

    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var shutterFlashVisible by remember { mutableStateOf(false) }

    LaunchedEffect(focusTapOffset) {
        if (focusTapOffset != null) {
            delay(1400L)
            focusTapOffset = null
        }
    }

    LaunchedEffect(previewViewRef, uiState.settings.lensFacing) {
        val pv = previewViewRef ?: return@LaunchedEffect
        if (!cameraController.isBoundTo(uiState.settings.lensFacing)) {
            cameraController.bindCamera(
                lifecycleOwner = lifecycleOwner,
                previewView = pv,
                settings = uiState.settings,
                onCapabilitiesReady = { caps -> viewModel.onCapabilitiesUpdated(caps) },
                onTelemetryUpdate = { aperture, iso, shutter ->
                    viewModel.onTelemetryUpdated(aperture, iso, shutter)
                },
                onHistogramUpdate = { bins -> viewModel.onHistogramUpdated(bins) },
                onError = { err -> viewModel.showStatus(err) }
            )
        }
    }

    LaunchedEffect(uiState.settings) {
        cameraController.applySettings(uiState.settings)
    }

    DisposableEffect(Unit) {
        onDispose { cameraController.shutdown() }
    }

    val flashAlpha by animateFloatAsState(
        targetValue = if (shutterFlashVisible) 0.7f else 0f,
        label = "shutterFlash"
    )
    LaunchedEffect(shutterFlashVisible) {
        if (shutterFlashVisible) {
            delay(110L)
            shutterFlashVisible = false
        }
    }

    fun triggerHaptic() {
        if (uiState.settings.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    // One UI Settings Screen
    if (showSettingsScreen) {
        CameraSettingsScreen(
            settings = uiState.settings,
            presetCount = presets.size,
            updateStatusText = settingsUpdateStatus,
            onBack = { showSettingsScreen = false },
            onSelectAspectRatio = { viewModel.setAspectRatio(it) },
            onToggleHistogram = { viewModel.toggleHistogram() },
            onToggleGrid = { viewModel.toggleGrid() },
            onToggleLevel = { viewModel.toggleLevel() },
            onToggleHaptics = { viewModel.toggleHaptics() },
            onOpenArchive = { showArchiveSheet = true },
            onCheckUpdates = {
                settingsUpdateStatus = "Проверка обновлений..."
                scope.launch {
                    when (val res = GitHubUpdater.checkForUpdate()) {
                        is UpdateCheckResult.UpdateAvailable -> {
                            settingsUpdateStatus = "Доступна v${res.release.versionName}"
                            availableRelease = res.release
                            showSettingsScreen = false
                        }
                        is UpdateCheckResult.UpToDate -> {
                            settingsUpdateStatus = "Установлена последняя версия (v${BuildConfig.VERSION_NAME})"
                        }
                        is UpdateCheckResult.Error -> {
                            settingsUpdateStatus = res.message
                        }
                    }
                }
            },
            onResetSettings = { viewModel.resetToAuto() }
        )
        return
    }

    val isSamsungProMode = uiState.settings.uiStyle == ProUiStyle.SAMSUNG_PRO

    // Shared Viewfinder composable lambda
    val viewfinderContent: @Composable (Modifier) -> Unit = { boxModifier ->
        Box(modifier = boxModifier) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FILL_CENTER

                        val scaleDetector = ScaleGestureDetector(
                            ctx,
                            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                                override fun onScale(detector: ScaleGestureDetector): Boolean {
                                    viewModel.setZoom(uiState.settings.zoomRatio * detector.scaleFactor)
                                    return true
                                }
                            }
                        )

                        setOnTouchListener { v, event ->
                            scaleDetector.onTouchEvent(event)
                            if (!scaleDetector.isInProgress && event.action == MotionEvent.ACTION_UP) {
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

            // 3x3 Grid & Electronic Horizon Level
            if (uiState.settings.gridEnabled || uiState.settings.levelEnabled) {
                CompositionOverlay(
                    showGrid = uiState.settings.gridEnabled,
                    showLevel = uiState.settings.levelEnabled,
                    tiltDegrees = tiltDegrees,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Live Luminance Histogram (top-right inside viewfinder, Expert RAW / Pro style)
            if (uiState.settings.histogramEnabled && uiState.telemetry.histogramBins.isNotEmpty()) {
                LiveHistogramOverlay(
                    bins = uiState.telemetry.histogramBins,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 12.dp)
                        .size(width = 96.dp, height = 42.dp)
                )
            }

            // Tap-to-focus yellow reticle
            focusTapOffset?.let { pos ->
                Box(
                    modifier = Modifier
                        .offset { IntOffset((pos.x - 36).roundToInt(), (pos.y - 36).roundToInt()) }
                        .size(72.dp)
                        .border(1.5.dp, ProAmber, CircleShape)
                )
            }

            // Status toast pill
            androidx.compose.animation.AnimatedVisibility(
                visible = uiState.statusMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(uiState.statusMessage.orEmpty(), color = ProOnSurface, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            // Expert RAW style corner floating buttons inside viewfinder (bottom-left: Presets toggle, bottom-right: Archive)
            if (!isSamsungProMode) {
                // Bottom-left: Toggle Preset quick strip (like Expert RAW's sliders button)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = 12.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (showPresetStrip) ProAmber.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.50f))
                        .clickable {
                            triggerHaptic()
                            showPresetStrip = !showPresetStrip
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Панель пресетов",
                        tint = if (showPresetStrip) Color.Black else ProOnSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Bottom-right: Open Preset Archive (like Expert RAW's Labs flask button)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 12.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.56f))
                        .clickable {
                            triggerHaptic()
                            showArchiveSheet = true
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Архив пресетов",
                        tint = ProAmber,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = buildString {
                            append(uiState.activePresetName ?: "Архив")
                            if (uiState.isModifiedFromPreset) append("*")
                        },
                        color = ProOnSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (flashAlpha > 0.01f) {
                Box(modifier = Modifier.fillMaxSize().alpha(flashAlpha).background(Color.White))
            }

            if (uiState.countdownSeconds > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                        .clickable { viewModel.cancelCountdown() },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${uiState.countdownSeconds}", fontSize = 92.sp, fontWeight = FontWeight.Bold, color = ProAmber)
                        Text("Нажмите для отмены", fontSize = 13.sp, color = ProOnSurface)
                    }
                }
            }
        }
    }

    // Top minimal Samsung icons bar (Flash, Timer, Ratio, Metering ◎, Color Tone ◐, Settings ⚙)
    val topBarContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Subtle version / active preset indicator on left in ПРО mode
            if (isSamsungProMode) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.50f))
                        .clickable { showArchiveSheet = true }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = ProAmber, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = buildString {
                            append(uiState.activePresetName ?: "Пресеты")
                            if (uiState.isModifiedFromPreset) append("*")
                        },
                        color = ProOnSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            } else {
                Spacer(Modifier.width(4.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (uiState.capabilities.hasFlash) {
                    IconButton(onClick = { viewModel.cycleFlashMode() }, modifier = Modifier.size(34.dp)) {
                        val icon = when (uiState.settings.flashMode) {
                            FlashMode.OFF -> Icons.Default.FlashOff
                            FlashMode.AUTO -> Icons.Default.FlashAuto
                            FlashMode.ON -> Icons.Default.FlashOn
                            FlashMode.TORCH -> Icons.Default.Highlight
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = "Вспышка",
                            tint = if (uiState.settings.flashMode == FlashMode.OFF) ProOnSurface else ProAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(onClick = { viewModel.cycleTimer() }, modifier = Modifier.size(34.dp)) {
                    if (uiState.settings.timerSeconds == 0) {
                        Icon(Icons.Default.TimerOff, contentDescription = "Таймер", tint = ProOnSurface, modifier = Modifier.size(20.dp))
                    } else {
                        Text("${uiState.settings.timerSeconds}с", color = ProAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { viewModel.cycleAspectRatio() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(uiState.settings.aspectRatio.label, color = ProOnSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { viewModel.cycleMeteringMode() }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.CenterFocusWeak,
                        contentDescription = "Замер экспозиции",
                        tint = ProOnSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = { viewModel.selectTab(ProControlTab.TONE) }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Default.ColorLens,
                        contentDescription = "Цветовой тон",
                        tint = if (uiState.settings.colorTone != ColorTonePreset.ORIGINAL || uiState.selectedTab == ProControlTab.TONE) ProAmber else ProOnSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    // Bottom Controls Deck (shared between Expert RAW docked and ПРО floating)
    val controlsDeck: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 6.dp)
        ) {
            if (showPresetStrip) {
                QuickPresetStrip(
                    presets = presets,
                    activePresetId = uiState.activePresetId,
                    onSelectPreset = {
                        triggerHaptic()
                        viewModel.applyPreset(it)
                    },
                    onSaveClick = { showSaveDialog = true },
                    onOpenArchiveClick = { showArchiveSheet = true }
                )
                Spacer(Modifier.height(6.dp))
            }

            if (uiState.showQuickToolsBar) {
                QuickToolsCapsule(
                    settings = uiState.settings,
                    onOpenSettings = { showSettingsScreen = true },
                    onCycleTimer = { viewModel.cycleTimer() },
                    onCycleRatio = { viewModel.cycleAspectRatio() },
                    onCycleMetering = { viewModel.cycleMeteringMode() },
                    onOpenTone = {
                        viewModel.toggleQuickToolsBar()
                        viewModel.selectTab(ProControlTab.TONE)
                    },
                    onToggleGrid = { viewModel.toggleGrid() },
                    onClose = { viewModel.toggleQuickToolsBar() }
                )
            } else {
                ProControlsPanel(
                    settings = uiState.settings,
                    capabilities = uiState.capabilities,
                    telemetry = uiState.telemetry,
                    selectedTab = uiState.selectedTab,
                    onSelectTab = {
                        triggerHaptic()
                        viewModel.selectTab(it)
                    },
                    onSetAutoExposure = { viewModel.setAutoExposure() },
                    onSetIso = { viewModel.setManualIso(it) },
                    onSetShutter = { viewModel.setManualShutter(it) },
                    onSetEv = { viewModel.setExposureCompensation(it) },
                    onSetAutoFocus = { viewModel.setAutoFocus() },
                    onSetManualFocus = { viewModel.setManualFocus(it) },
                    onSetWbMode = { viewModel.setWhiteBalanceMode(it) },
                    onSetWbKelvin = { viewModel.setWhiteBalanceKelvin(it) },
                    onSetColorTone = { viewModel.setColorTone(it) },
                    onHapticTick = { triggerHaptic() }
                )

                Spacer(Modifier.height(10.dp))

                // Lens Selector Row: [ AF • ]  [ UW | W | T | ST ]  [ :::: ]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val leftPillBg = if (isSamsungProMode) Color.Black.copy(alpha = 0.45f) else Color(0xFF28282C)
                    if (isSamsungProMode) {
                        // In ПРО mode: quick Preset strip toggle on left
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (showPresetStrip) ProAmber else leftPillBg)
                                .clickable {
                                    triggerHaptic()
                                    showPresetStrip = !showPresetStrip
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Пресеты",
                                tint = if (showPresetStrip) Color.Black else ProOnSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    } else {
                        // In Expert RAW mode: [ AF • ] pill on left
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(leftPillBg)
                                .clickable {
                                    triggerHaptic()
                                    viewModel.selectTab(ProControlTab.FOCUS)
                                }
                                .padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (uiState.settings.isManualFocus) "MF" else "AF",
                                color = if (uiState.settings.isManualFocus) ProAmber else ProOnSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(7.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(ProAmber)
                            )
                        }
                    }

                    // Lens Selector: UW | W | T | ST
                    val lenses = remember(uiState.capabilities.minZoomRatio, uiState.capabilities.maxZoomRatio) {
                        buildList {
                            val minZ = uiState.capabilities.minZoomRatio
                            val maxZ = uiState.capabilities.maxZoomRatio
                            if (minZ < 0.92f) add(LensOption("UW", minZ))
                            add(LensOption("W", 1.0f))
                            if (maxZ >= 2.8f) add(LensOption("T", 3.0f))
                            if (maxZ >= 5.0f) add(LensOption("ST", if (maxZ >= 10f) 10.0f else 5.0f))
                        }
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(leftPillBg)
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val activeLens = lenses.minByOrNull { abs(it.zoom - uiState.settings.zoomRatio) }
                        lenses.forEach { lens ->
                            val isSelected = activeLens?.label == lens.label
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected && !isSamsungProMode -> ProAmber
                                            isSelected && isSamsungProMode -> Color.White.copy(alpha = 0.25f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable {
                                        triggerHaptic()
                                        viewModel.setZoom(lens.zoom)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lens.label,
                                    color = if (isSelected && !isSamsungProMode) Color.Black else ProOnSurface,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // 4-dots Quick Tools button (::::)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(leftPillBg)
                            .clickable {
                                triggerHaptic()
                                viewModel.toggleQuickToolsBar()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = "Инструменты",
                            tint = ProOnSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Shutter Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Gallery Thumbnail
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF28282C))
                        .clickable { openInGallery(context, uiState.lastCapturedUri) },
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = lastThumbBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Галерея",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Галерея", tint = ProOnSurface, modifier = Modifier.size(22.dp))
                    }
                }

                // Shutter Button: Expert RAW ringed vs Samsung ПРО solid white
                if (isSamsungProMode) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(if (uiState.isCapturing) ProAmber else Color.White)
                            .clickable(enabled = !uiState.isCapturing) {
                                triggerHaptic()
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
                } else {
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .border(4.dp, Color.White, CircleShape)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (uiState.isCapturing) {
                                    Brush.radialGradient(listOf(ProAmber, ProAmber.copy(alpha = 0.7f)))
                                } else {
                                    Brush.verticalGradient(listOf(Color(0xFF28282E), Color(0xFF0A0A0D)))
                                }
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .clickable(enabled = !uiState.isCapturing) {
                                triggerHaptic()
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
                }

                // Switch Camera
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF28282C))
                        .clickable {
                            triggerHaptic()
                            viewModel.toggleLensFacing()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Cameraswitch, contentDescription = "Переключить камеру", tint = ProOnSurface, modifier = Modifier.size(23.dp))
                }
            }

            Spacer(Modifier.height(10.dp))

            // Mode Switcher Bar at very bottom: EXPERT RAW | ПРО (like Samsung's "< ПРО" bottom bar)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProUiStyle.entries.forEach { style ->
                    val selected = uiState.settings.uiStyle == style
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                triggerHaptic()
                                viewModel.setUiStyle(style)
                            }
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = style.label,
                            color = if (selected) ProAmber else ProOnSurfaceMuted,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
            }
        }
    }

    // Root Layout: Samsung ПРО (full-bleed viewfinder + floating controls) vs Expert RAW (framed viewfinder + black deck)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ProBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (isSamsungProMode) {
            Column(modifier = Modifier.fillMaxSize()) {
                topBarContent()
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    viewfinderContent(Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                                )
                            )
                    ) {
                        controlsDeck()
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                topBarContent()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val vfMod = if (uiState.settings.aspectRatio == AspectRatioOption.RATIO_9_16) {
                        Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp))
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(uiState.settings.aspectRatio.ratioValue)
                            .clip(RoundedCornerShape(22.dp))
                    }
                    viewfinderContent(vfMod)
                }
                controlsDeck()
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
            onSaveNew = { name, desc, fav -> viewModel.saveCurrentAsNewPreset(name, desc, fav) },
            onOverwriteActive = { viewModel.overwriteActivePreset() }
        )
    }

    // Rename Preset Dialog
    presetBeingEdited?.let { editing ->
        EditPresetDialog(
            preset = editing,
            onDismiss = { presetBeingEdited = null },
            onSave = { newName, newDesc -> viewModel.renamePreset(editing.id, newName, newDesc) }
        )
    }

    // GitHub Auto-Update Dialog
    availableRelease?.let { release ->
        AlertDialog(
            onDismissRequest = {
                if (!isDownloadingUpdate) {
                    availableRelease = null
                    updateError = null
                }
            },
            containerColor = ProSurface,
            title = {
                Text("Доступно обновление v${release.versionName}", color = ProOnSurface, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Текущая версия: v${BuildConfig.VERSION_NAME}", color = ProOnSurfaceMuted, fontSize = 12.sp)
                    if (release.notes.isNotBlank()) {
                        Text(release.notes.take(400), color = ProOnSurface, fontSize = 13.sp)
                    }
                    if (isDownloadingUpdate) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { downloadProgress },
                                color = ProAmber,
                                trackColor = Color.White.copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Загрузка: ${(downloadProgress * 100).roundToInt()}%", color = ProAmber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    updateError?.let { err -> Text(err, color = Color(0xFFFF6B6B), fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isDownloadingUpdate,
                    colors = ButtonDefaults.buttonColors(containerColor = ProAmber, contentColor = Color.Black),
                    onClick = {
                        if (!GitHubUpdater.canInstallPackages(context)) {
                            updateError = "Разрешите установку обновлений для CameraPreset и нажмите «Обновить» ещё раз."
                            GitHubUpdater.openInstallPermissionSettings(context)
                            return@Button
                        }
                        val existing = downloadedApkFile
                        if (existing != null && existing.exists()) {
                            GitHubUpdater.installApk(context, existing)
                            return@Button
                        }
                        updateError = null
                        isDownloadingUpdate = true
                        downloadProgress = 0f
                        scope.launch {
                            val result = GitHubUpdater.downloadApk(context, release) { p -> downloadProgress = p }
                            isDownloadingUpdate = false
                            result.onSuccess { apkFile ->
                                downloadedApkFile = apkFile
                                GitHubUpdater.installApk(context, apkFile)
                            }.onFailure { ex ->
                                updateError = ex.localizedMessage ?: "Не удалось скачать обновление"
                            }
                        }
                    }
                ) {
                    Text(if (downloadedApkFile != null) "Установить" else "Обновить", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(enabled = !isDownloadingUpdate, onClick = { availableRelease = null; updateError = null }) {
                    Text("Позже", color = ProOnSurfaceMuted)
                }
            }
        )
    }
}

@Composable
private fun QuickToolsCapsule(
    settings: com.kduni4ev.camerapreset.data.CameraSettings,
    onOpenSettings: () -> Unit,
    onCycleTimer: () -> Unit,
    onCycleRatio: () -> Unit,
    onCycleMetering: () -> Unit,
    onOpenTone: () -> Unit,
    onToggleGrid: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .height(50.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(Color(0xFF28282C))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onOpenSettings, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.Settings, contentDescription = "Настройки", tint = ProOnSurface)
        }
        IconButton(onClick = onCycleTimer, modifier = Modifier.size(36.dp)) {
            if (settings.timerSeconds == 0) {
                Icon(Icons.Default.Timer, contentDescription = "Таймер", tint = ProOnSurface)
            } else {
                Text("${settings.timerSeconds}с", color = ProAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onCycleRatio)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            Text(settings.aspectRatio.label, color = ProOnSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        IconButton(onClick = onCycleMetering, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.CenterFocusWeak, contentDescription = "Замер", tint = ProOnSurface)
        }
        IconButton(onClick = onOpenTone, modifier = Modifier.size(36.dp)) {
            Icon(
                Icons.Default.ColorLens,
                contentDescription = "Тон",
                tint = if (settings.colorTone != ColorTonePreset.ORIGINAL) ProAmber else ProOnSurface
            )
        }
        IconButton(onClick = onToggleGrid, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = if (settings.gridEnabled) Icons.Default.GridOn else Icons.Default.GridOff,
                contentDescription = "Сетка",
                tint = if (settings.gridEnabled) ProAmber else ProOnSurface
            )
        }
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = ProOnSurface, modifier = Modifier.size(17.dp))
        }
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
            .padding(horizontal = 14.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(ProAmber)
                .clickable(onClick = onSaveClick)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(3.dp))
            Text("Сохранить", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        presets.forEach { preset ->
            val selected = preset.id == activePresetId
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) ProAmber.copy(alpha = 0.24f) else Color(0xCC242428))
                    .border(
                        0.75.dp,
                        if (selected) ProAmber else Color.White.copy(alpha = 0.12f),
                        RoundedCornerShape(16.dp)
                    )
                    .clickable { onSelectPreset(preset) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (preset.isFavorite) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = ProAmber, modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = preset.name,
                    color = if (selected) ProAmber else ProOnSurface,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xCC242428))
                .clickable(onClick = onOpenArchiveClick)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text("Архив →", color = ProOnSurfaceMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun LiveHistogramOverlay(
    bins: FloatArray,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.42f))
            .padding(horizontal = 3.dp, vertical = 3.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (bins.size < 2) return@Canvas
            val w = size.width
            val h = size.height
            val stepX = w / (bins.size - 1).toFloat()

            val path = Path().apply {
                moveTo(0f, h)
                bins.forEachIndexed { i, v ->
                    val x = i * stepX
                    val y = h - (v.coerceIn(0f, 1f) * h * 0.92f)
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(path = path, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun CompositionOverlay(
    showGrid: Boolean,
    showLevel: Boolean,
    tiltDegrees: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (showGrid) {
            val lineColor = Color.White.copy(alpha = 0.32f)
            val stroke = 0.75.dp.toPx()
            val thirdW = size.width / 3f
            val thirdH = size.height / 3f
            drawLine(lineColor, Offset(thirdW, 0f), Offset(thirdW, size.height), stroke)
            drawLine(lineColor, Offset(thirdW * 2, 0f), Offset(thirdW * 2, size.height), stroke)
            drawLine(lineColor, Offset(0f, thirdH), Offset(size.width, thirdH), stroke)
            drawLine(lineColor, Offset(0f, thirdH * 2), Offset(size.width, thirdH * 2), stroke)
        }

        if (showLevel) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val isLevel = abs(tiltDegrees) < 1.6f
            val levelColor = if (isLevel) ProAmber else Color.White.copy(alpha = 0.78f)
            val stroke = 1.5.dp.toPx()
            val outerSpan = 42.dp.toPx()
            val innerGap = 24.dp.toPx()

            drawLine(Color.White.copy(alpha = 0.45f), Offset(cx - outerSpan, cy), Offset(cx - innerGap, cy), stroke)
            drawLine(Color.White.copy(alpha = 0.45f), Offset(cx + innerGap, cy), Offset(cx + outerSpan, cy), stroke)

            val rad = Math.toRadians((-tiltDegrees).coerceIn(-45f, 45f).toDouble())
            val halfLen = 20.dp.toPx()
            val dx = (cos(rad) * halfLen).toFloat()
            val dy = (sin(rad) * halfLen).toFloat()
            drawLine(levelColor, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), stroke * 1.2f)
        }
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
            Text("Доступ к камере", color = ProOnSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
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

private fun loadThumbnail(context: Context, uri: Uri): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
            decoder.setTargetSampleSize(8)
        }
    } else {
        @Suppress("DEPRECATION")
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    }
}.getOrNull()

private fun openInGallery(context: Context, uri: Uri?) {
    val intent = if (uri != null) {
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_VIEW).apply { type = "image/*" }
    }
    runCatching { context.startActivity(intent) }
}
