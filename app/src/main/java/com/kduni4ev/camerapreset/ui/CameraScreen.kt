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
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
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
import com.kduni4ev.camerapreset.ui.components.AiryPresetStrip
import com.kduni4ev.camerapreset.ui.components.CameraSettingsScreen
import com.kduni4ev.camerapreset.ui.components.CameraTopBar
import com.kduni4ev.camerapreset.ui.components.CompositionOverlay
import com.kduni4ev.camerapreset.ui.components.EditPresetDialog
import com.kduni4ev.camerapreset.ui.components.GitHubUpdateDialog
import com.kduni4ev.camerapreset.ui.components.HiddenUiShutterOverlay
import com.kduni4ev.camerapreset.ui.components.LensSelectorRow
import com.kduni4ev.camerapreset.ui.components.LiveHistogramOverlay
import com.kduni4ev.camerapreset.ui.components.PermissionRequestView
import com.kduni4ev.camerapreset.ui.components.PresetArchiveSheet
import com.kduni4ev.camerapreset.ui.components.ProControlsPanel
import com.kduni4ev.camerapreset.ui.components.QuickToolsCapsule
import com.kduni4ev.camerapreset.ui.components.SavePresetDialog
import com.kduni4ev.camerapreset.ui.components.ShutterRow
import com.kduni4ev.camerapreset.ui.theme.ProAmber
import com.kduni4ev.camerapreset.ui.theme.ProBackground
import com.kduni4ev.camerapreset.ui.theme.ProOnSurface
import com.kduni4ev.camerapreset.updater.GitHubUpdater
import com.kduni4ev.camerapreset.updater.ReleaseInfo
import com.kduni4ev.camerapreset.updater.UpdateCheckResult
import com.kduni4ev.camerapreset.viewmodel.CameraViewModel
import com.kduni4ev.camerapreset.viewmodel.ProControlTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

private fun requiredPermissions(): Array<String> = buildList {
    add(Manifest.permission.CAMERA)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.READ_MEDIA_IMAGES)
    } else {
        add(Manifest.permission.READ_EXTERNAL_STORAGE)
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }
}.toTypedArray()

@Composable
fun CameraScreen(
    volumeShutterEvents: SharedFlow<Unit>? = null,
    viewModel: CameraViewModel = viewModel()
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val permissionsToRequest = remember { requiredPermissions() }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPermission = result[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(Unit) {
        val missing = permissionsToRequest.any {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing) permissionsLauncher.launch(permissionsToRequest)
    }

    if (!hasCameraPermission) {
        PermissionRequestView(onRequestPermission = { permissionsLauncher.launch(permissionsToRequest) })
        return
    }

    val uiState by viewModel.uiState.collectAsState()
    val presets by viewModel.presets.collectAsState()

    val cameraController = remember { ProCameraController(context) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    var showArchiveSheet by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }
    var isUiHidden by remember { mutableStateOf(false) }
    var presetBeingEdited by remember { mutableStateOf<CameraPreset?>(null) }

    // Keep latest state references for touch listeners inside AndroidView(factory)
    val latestUiState by rememberUpdatedState(uiState)
    val latestIsUiHidden by rememberUpdatedState(isUiHidden)

    BackHandler(
        enabled = isUiHidden ||
            showSettingsScreen ||
            showArchiveSheet ||
            showSaveDialog ||
            presetBeingEdited != null ||
            uiState.selectedTab != null ||
            uiState.showQuickToolsBar
    ) {
        when {
            presetBeingEdited != null -> presetBeingEdited = null
            showSaveDialog -> showSaveDialog = false
            showArchiveSheet -> showArchiveSheet = false
            showSettingsScreen -> showSettingsScreen = false
            isUiHidden -> isUiHidden = false
            uiState.selectedTab != null -> viewModel.selectTab(null)
            uiState.showQuickToolsBar -> viewModel.toggleQuickToolsBar()
        }
    }

    // GitHub Auto-Update check & old cache cleanup on startup
    var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var settingsUpdateStatus by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { GitHubUpdater.cleanupOldUpdates(context) }
        when (val result = GitHubUpdater.checkForUpdate()) {
            is UpdateCheckResult.UpdateAvailable -> {
                availableRelease = result.release
                settingsUpdateStatus = "Доступна версия v${result.release.versionName}"
            }
            else -> Unit
        }
    }

    // Pause Y-plane histogram analysis when histogram is hidden, UI is hidden, or Settings are open
    LaunchedEffect(uiState.settings.histogramEnabled, isUiHidden, showSettingsScreen) {
        cameraController.isHistogramActive =
            uiState.settings.histogramEnabled && !isUiHidden && !showSettingsScreen
    }

    var lastThumbBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uiState.lastCapturedUri) {
        val uri = uiState.lastCapturedUri ?: return@LaunchedEffect
        lastThumbBitmap = withContext(Dispatchers.IO) { loadThumbnail(context, uri) }
    }

    // Accelerometer horizon tilt angle
    var tiltDegrees by remember { mutableFloatStateOf(0f) }
    DisposableEffect(uiState.settings.levelEnabled, showSettingsScreen) {
        if (!uiState.settings.levelEnabled || showSettingsScreen) {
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

    // Bind camera to active PreviewView + Lens + AspectRatio ViewPort
    LaunchedEffect(previewViewRef, uiState.settings.lensFacing, uiState.settings.aspectRatio) {
        val pv = previewViewRef ?: return@LaunchedEffect
        if (!cameraController.isBoundTo(uiState.settings.lensFacing, pv, uiState.settings.aspectRatio)) {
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
        if (latestUiState.settings.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    fun performCapture() {
        triggerHaptic()
        viewModel.triggerCapture {
            shutterFlashVisible = true
            cameraController.takePhoto(
                presetName = latestUiState.activePresetName,
                onSaved = { uri -> viewModel.onPhotoSaved(uri) },
                onError = { err -> viewModel.onPhotoError(err) }
            )
        }
    }

    // Hardware Volume Up / Down button shutter
    LaunchedEffect(volumeShutterEvents) {
        volumeShutterEvents?.collect {
            if (!showSettingsScreen && !showArchiveSheet && !showSaveDialog && presetBeingEdited == null) {
                performCapture()
            }
        }
    }

    val pillBg = Color.Black.copy(alpha = 0.46f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ProBackground)
    ) {
        // LAYER 1: Static Camera Viewfinder — size depends ONLY on selected aspect ratio (3:4, 9:16, 1:1)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            val (targetW, targetH) = when (uiState.settings.aspectRatio) {
                AspectRatioOption.RATIO_9_16 -> maxWidth to maxHeight
                AspectRatioOption.RATIO_3_4 -> {
                    val ratio = 3f / 4f
                    val hFromW = maxWidth / ratio
                    if (hFromW <= maxHeight) maxWidth to hFromW else (maxHeight * ratio) to maxHeight
                }
                AspectRatioOption.RATIO_1_1 -> {
                    val side = minOf(maxWidth, maxHeight)
                    side to side
                }
            }

            val animatedW by animateDpAsState(targetValue = targetW, label = "staticVfW")
            val animatedH by animateDpAsState(targetValue = targetH, label = "staticVfH")
            val cornerRadius by animateDpAsState(
                targetValue = if (uiState.settings.aspectRatio == AspectRatioOption.RATIO_9_16) 0.dp else 20.dp,
                label = "staticVfCorner"
            )

            Box(
                modifier = Modifier
                    .size(width = animatedW, height = animatedH)
                    .clip(RoundedCornerShape(cornerRadius))
            ) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            scaleType = PreviewView.ScaleType.FILL_CENTER

                            var downX = 0f
                            var downY = 0f
                            var wasScaling = false

                            val scaleDetector = ScaleGestureDetector(
                                ctx,
                                object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                                    override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                                        wasScaling = true
                                        return true
                                    }
                                    override fun onScale(detector: ScaleGestureDetector): Boolean {
                                        viewModel.setZoom(latestUiState.settings.zoomRatio * detector.scaleFactor)
                                        return true
                                    }
                                }
                            )

                            setOnTouchListener { v, event ->
                                scaleDetector.onTouchEvent(event)
                                when (event.actionMasked) {
                                    MotionEvent.ACTION_DOWN -> {
                                        downX = event.x
                                        downY = event.y
                                        wasScaling = false
                                    }
                                    MotionEvent.ACTION_UP -> {
                                        if (!wasScaling && !scaleDetector.isInProgress) {
                                            val dx = event.x - downX
                                            val dy = event.y - downY
                                            if (abs(dy) > 95f && abs(dy) > abs(dx) * 1.3f) {
                                                if (dy > 0f && !latestIsUiHidden) {
                                                    triggerHaptic()
                                                    isUiHidden = true
                                                } else if (dy < 0f && latestIsUiHidden) {
                                                    triggerHaptic()
                                                    isUiHidden = false
                                                }
                                            } else if (abs(dx) < 35f && abs(dy) < 35f) {
                                                focusTapOffset = Offset(event.x, event.y)
                                                if (latestUiState.settings.isManualFocus) {
                                                    viewModel.setAutoFocus()
                                                }
                                                cameraController.focusOnPoint(this, event.x, event.y)
                                                v.performClick()
                                            }
                                        }
                                    }
                                }
                                true
                            }
                        }.also { previewViewRef = it }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (uiState.settings.gridEnabled || uiState.settings.levelEnabled) {
                    CompositionOverlay(
                        showGrid = uiState.settings.gridEnabled,
                        showLevel = uiState.settings.levelEnabled,
                        tiltDegrees = tiltDegrees,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (!isUiHidden && uiState.settings.histogramEnabled) {
                    LiveHistogramOverlay(
                        binsFlow = viewModel.histogramBins,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(
                                top = if (uiState.settings.aspectRatio == AspectRatioOption.RATIO_9_16) 52.dp else 12.dp,
                                end = 12.dp
                            )
                            .size(width = 88.dp, height = 38.dp)
                    )
                }

                focusTapOffset?.let { pos ->
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((pos.x - 36).roundToInt(), (pos.y - 36).roundToInt()) }
                            .size(72.dp)
                            .border(1.5.dp, ProAmber, CircleShape)
                    )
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
                            Text("${uiState.countdownSeconds}", fontSize = 88.sp, fontWeight = FontWeight.Bold, color = ProAmber)
                            Text("Нажмите для отмены", fontSize = 13.sp, color = ProOnSurface)
                        }
                    }
                }
            }
        }

        // Status toast pill
        AnimatedVisibility(
            visible = uiState.statusMessage != null && !isUiHidden,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 52.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(uiState.statusMessage.orEmpty(), color = ProOnSurface, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }

        // LAYER 2A: Overlaid Top Bar
        AnimatedVisibility(
            visible = !isUiHidden,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            CameraTopBar(
                settings = uiState.settings,
                capabilities = uiState.capabilities,
                activePresetName = uiState.activePresetName,
                isModifiedFromPreset = uiState.isModifiedFromPreset,
                selectedTab = uiState.selectedTab,
                pillBg = pillBg,
                onOpenArchive = { showArchiveSheet = true },
                onCycleFlash = { viewModel.cycleFlashMode() },
                onCycleTimer = { viewModel.cycleTimer() },
                onCycleRatio = { viewModel.cycleAspectRatio() },
                onCycleMetering = { viewModel.cycleMeteringMode() },
                onSelectToneTab = { viewModel.selectTab(ProControlTab.TONE) }
            )
        }

        // LAYER 2B: Overlaid Bottom Controls Deck (swipe down to hide)
        AnimatedVisibility(
            visible = !isUiHidden,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            var deckDragSum by remember { mutableFloatStateOf(0f) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { deckDragSum = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                deckDragSum += dragAmount
                                if (deckDragSum > 80f) {
                                    deckDragSum = 0f
                                    triggerHaptic()
                                    isUiHidden = true
                                }
                            }
                        )
                    }
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.50f), Color.Black.copy(alpha = 0.72f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(top = 6.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.35f))
                        .clickable {
                            triggerHaptic()
                            isUiHidden = true
                        }
                )

                AiryPresetStrip(
                    presets = presets,
                    activePresetId = uiState.activePresetId,
                    pillBg = pillBg,
                    onSaveClick = { triggerHaptic(); showSaveDialog = true },
                    onSelectPreset = { triggerHaptic(); viewModel.applyPreset(it) },
                    onOpenArchiveClick = { triggerHaptic(); showArchiveSheet = true }
                )

                Spacer(Modifier.height(8.dp))

                if (uiState.showQuickToolsBar) {
                    QuickToolsCapsule(
                        settings = uiState.settings,
                        pillBg = pillBg,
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
                        telemetryFlow = viewModel.telemetry,
                        selectedTab = uiState.selectedTab,
                        isTranslucent = true,
                        onSelectTab = { triggerHaptic(); viewModel.selectTab(it) },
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

                    LensSelectorRow(
                        settings = uiState.settings,
                        capabilities = uiState.capabilities,
                        pillBg = pillBg,
                        onFocusClick = { triggerHaptic(); viewModel.selectTab(ProControlTab.FOCUS) },
                        onSelectZoom = { zoom -> triggerHaptic(); viewModel.setZoom(zoom) },
                        onToggleQuickTools = { triggerHaptic(); viewModel.toggleQuickToolsBar() }
                    )
                }

                Spacer(Modifier.height(14.dp))

                ShutterRow(
                    lastThumbBitmap = lastThumbBitmap,
                    isCapturing = uiState.isCapturing,
                    pillBg = pillBg,
                    onOpenGallery = { openInGallery(context, uiState.lastCapturedUri) },
                    onCapture = { performCapture() },
                    onSwitchCamera = { triggerHaptic(); viewModel.toggleLensFacing() }
                )
            }
        }

        // Hidden-UI minimal shutter + restore handle
        AnimatedVisibility(
            visible = isUiHidden,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            HiddenUiShutterOverlay(
                isCapturing = uiState.isCapturing,
                onCapture = { performCapture() },
                onRestoreUi = { triggerHaptic(); isUiHidden = false }
            )
        }

        // One UI Settings overlay
        AnimatedVisibility(
            visible = showSettingsScreen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            CameraSettingsScreen(
                settings = uiState.settings,
                keepLastSettings = uiState.keepLastSettings,
                presetCount = presets.size,
                updateStatusText = settingsUpdateStatus,
                onBack = { showSettingsScreen = false },
                onSelectAspectRatio = { viewModel.setAspectRatio(it) },
                onToggleHistogram = { viewModel.toggleHistogram() },
                onToggleGrid = { viewModel.toggleGrid() },
                onToggleLevel = { viewModel.toggleLevel() },
                onToggleHaptics = { viewModel.toggleHaptics() },
                onToggleKeepLastSettings = { viewModel.toggleKeepLastSettings() },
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
        }
    }

    if (showArchiveSheet) {
        PresetArchiveSheet(
            presets = presets,
            activePresetId = uiState.activePresetId,
            onDismiss = { showArchiveSheet = false },
            onApplyPreset = { viewModel.applyPreset(it) },
            onOpenSaveDialog = { showSaveDialog = true },
            onToggleFavorite = { viewModel.toggleFavoritePreset(it) },
            onEditPreset = { presetBeingEdited = it },
            onDuplicatePreset = { viewModel.duplicatePreset(it) },
            onDeletePreset = { viewModel.deletePreset(it) }
        )
    }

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

    presetBeingEdited?.let { editing ->
        EditPresetDialog(
            preset = editing,
            currentLiveSettings = uiState.settings,
            capabilities = uiState.capabilities,
            onDismiss = { presetBeingEdited = null },
            onSave = { newName, newDesc, newFav, newSettings ->
                viewModel.updateFullPreset(editing.id, newName, newDesc, newFav, newSettings)
            }
        )
    }

    availableRelease?.let { release ->
        GitHubUpdateDialog(
            context = context,
            release = release,
            onDismiss = { availableRelease = null }
        )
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
