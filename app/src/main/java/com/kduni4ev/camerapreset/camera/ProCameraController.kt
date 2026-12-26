package com.kduni4ev.camerapreset.camera

import android.content.ContentValues
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.RggbChannelVector
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.kduni4ev.camerapreset.data.CameraCapabilities
import com.kduni4ev.camerapreset.data.CameraSettings
import com.kduni4ev.camerapreset.data.FlashMode
import com.kduni4ev.camerapreset.data.LensFacing
import com.kduni4ev.camerapreset.data.WhiteBalanceMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

class ProCameraController(private val context: Context) {

    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var boundLensFacing: LensFacing? = null

    var capabilities: CameraCapabilities = CameraCapabilities()
        private set

    fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        settings: CameraSettings,
        onCapabilitiesReady: (CameraCapabilities) -> Unit,
        onError: (String) -> Unit
    ) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                cameraProvider = provider

                val selector = when (settings.lensFacing) {
                    LensFacing.BACK -> CameraSelector.DEFAULT_BACK_CAMERA
                    LensFacing.FRONT -> CameraSelector.DEFAULT_FRONT_CAMERA
                }

                val preview = Preview.Builder()
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }

                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .build()

                provider.unbindAll()
                val boundCamera = provider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    capture
                )

                camera = boundCamera
                imageCapture = capture
                boundLensFacing = settings.lensFacing

                capabilities = extractCapabilities(boundCamera)
                onCapabilitiesReady(capabilities)
                applySettings(settings)
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Не удалось запустить камеру")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun isBoundTo(lensFacing: LensFacing): Boolean = boundLensFacing == lensFacing && camera != null

    @OptIn(ExperimentalCamera2Interop::class)
    private fun extractCapabilities(cam: Camera): CameraCapabilities {
        val c2Info = Camera2CameraInfo.from(cam.cameraInfo)

        val capsArray = c2Info.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
        val supportsManualSensor = capsArray?.contains(
            CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR
        ) == true

        val isoRangeRaw = c2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
        val isoRange = if (isoRangeRaw != null) {
            isoRangeRaw.lower..isoRangeRaw.upper
        } else {
            100..3200
        }

        val exposureRangeRaw = c2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
        val shutterRange = if (exposureRangeRaw != null) {
            val minNs = exposureRangeRaw.lower.coerceAtLeast(100_000L)
            val maxNs = exposureRangeRaw.upper.coerceAtMost(4_000_000_000L) // Cap UI at 4s for usability
            minNs..maxNs.coerceAtLeast(minNs)
        } else {
            250_000L..1_000_000_000L
        }

        val minFocusDist = c2Info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f
        val afModes = c2Info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES)
        val supportsAfOff = afModes?.contains(CameraMetadata.CONTROL_AF_MODE_OFF) == true
        val supportsManualFocus = minFocusDist > 0f && supportsAfOff

        val evRangeRaw = c2Info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE)
        val evStepRational = c2Info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP)
        val evIndexRange = if (evRangeRaw != null) evRangeRaw.lower..evRangeRaw.upper else -6..6
        val evStep = evStepRational?.toFloat()?.takeIf { it > 0f } ?: 0.5f

        val awbModes = c2Info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES)
            ?.toSet() ?: emptySet()

        val zoomState = cam.cameraInfo.zoomState.value
        val minZoom = zoomState?.minZoomRatio ?: 1f
        val maxZoom = (zoomState?.maxZoomRatio ?: 8f).coerceAtMost(15f)

        return CameraCapabilities(
            isoRange = isoRange,
            shutterSpeedRangeNs = shutterRange,
            supportsManualSensor = supportsManualSensor,
            supportsManualFocus = supportsManualFocus,
            minFocusDistanceDiopters = minFocusDist,
            evIndexRange = evIndexRange,
            evStep = evStep,
            minZoomRatio = minZoom,
            maxZoomRatio = maxZoom,
            hasFlash = cam.cameraInfo.hasFlashUnit(),
            availableAwbModes = awbModes
        )
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun applySettings(settings: CameraSettings) {
        val cam = camera ?: return
        val capture = imageCapture
        val caps = capabilities

        // 1. Zoom
        val clampedZoom = settings.zoomRatio.coerceIn(caps.minZoomRatio, caps.maxZoomRatio)
        cam.cameraControl.setZoomRatio(clampedZoom)

        // 2. Flash & Torch
        if (caps.hasFlash) {
            when (settings.flashMode) {
                FlashMode.TORCH -> {
                    cam.cameraControl.enableTorch(true)
                    capture?.flashMode = ImageCapture.FLASH_MODE_OFF
                }
                FlashMode.ON -> {
                    cam.cameraControl.enableTorch(false)
                    capture?.flashMode = ImageCapture.FLASH_MODE_ON
                }
                FlashMode.AUTO -> {
                    cam.cameraControl.enableTorch(false)
                    capture?.flashMode = ImageCapture.FLASH_MODE_AUTO
                }
                FlashMode.OFF -> {
                    cam.cameraControl.enableTorch(false)
                    capture?.flashMode = ImageCapture.FLASH_MODE_OFF
                }
            }
        }

        // 3. Camera2 Interop for Pro Manual Controls
        val optionsBuilder = CaptureRequestOptions.Builder()

        // Exposure: Manual ISO + Shutter vs Auto AE + EV compensation
        if (settings.isManualExposure && caps.supportsManualSensor) {
            val iso = settings.iso.coerceIn(caps.isoRange)
            val shutter = settings.shutterSpeedNs.coerceIn(caps.shutterSpeedRangeNs)
            optionsBuilder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AE_MODE,
                CameraMetadata.CONTROL_AE_MODE_OFF
            )
            optionsBuilder.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, iso)
            optionsBuilder.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, shutter)
        } else {
            optionsBuilder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AE_MODE,
                CameraMetadata.CONTROL_AE_MODE_ON
            )
            val targetEvIndex = (settings.exposureCompensationStops / caps.evStep)
                .roundToInt()
                .coerceIn(caps.evIndexRange)
            cam.cameraControl.setExposureCompensationIndex(targetEvIndex)
        }

        // Focus: Manual Focus vs Continuous Auto Focus
        if (settings.isManualFocus && caps.supportsManualFocus) {
            val focusDiopters = settings.focusNormalized.coerceIn(0f, 1f) * caps.minFocusDistanceDiopters
            optionsBuilder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_MODE,
                CameraMetadata.CONTROL_AF_MODE_OFF
            )
            optionsBuilder.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, focusDiopters)
        } else {
            optionsBuilder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_MODE,
                CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_PICTURE
            )
        }

        // White Balance: Manual Kelvin RGGB Gains vs AWB Modes
        if (settings.whiteBalanceMode == WhiteBalanceMode.MANUAL_KELVIN) {
            optionsBuilder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AWB_MODE,
                CameraMetadata.CONTROL_AWB_MODE_OFF
            )
            optionsBuilder.setCaptureRequestOption(
                CaptureRequest.COLOR_CORRECTION_MODE,
                CameraMetadata.COLOR_CORRECTION_MODE_TRANSFORM_MATRIX
            )
            optionsBuilder.setCaptureRequestOption(
                CaptureRequest.COLOR_CORRECTION_GAINS,
                kelvinToRggbGains(settings.whiteBalanceKelvin)
            )
        } else {
            val requestedMode = settings.whiteBalanceMode.camera2Mode
            val awbMode = if (caps.availableAwbModes.isEmpty() || caps.availableAwbModes.contains(requestedMode)) {
                requestedMode
            } else {
                CameraMetadata.CONTROL_AWB_MODE_AUTO
            }
            optionsBuilder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, awbMode)
        }

        val c2Control = Camera2CameraControl.from(cam.cameraControl)
        c2Control.setCaptureRequestOptions(optionsBuilder.build())
    }

    fun focusOnPoint(previewView: PreviewView, x: Float, y: Float) {
        val cam = camera ?: return
        val point = previewView.meteringPointFactory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()
        cam.cameraControl.startFocusAndMetering(action)
    }

    fun takePhoto(
        presetName: String?,
        onSaved: (Uri) -> Unit,
        onError: (String) -> Unit
    ) {
        val capture = imageCapture ?: run {
            onError("Камера ещё не готова")
            return
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val suffix = presetName
            ?.trim()
            ?.replace(Regex("[^\\p{L}\\p{N}_-]"), "_")
            ?.take(24)
            ?.takeIf { it.isNotBlank() }
            ?.let { "_$it" }
            ?: ""
        val displayName = "IMG_${timestamp}${suffix}.jpg"

        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/CameraPreset")
            }
        }

        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            context.contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ).build()

        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    val uri = outputFileResults.savedUri
                    if (uri != null) {
                        onSaved(uri)
                    } else {
                        onError("Фото сохранено, но URI не получен")
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    onError(exception.localizedMessage ?: "Ошибка съёмки")
                }
            }
        )
    }

    fun unbind() {
        cameraProvider?.unbindAll()
        camera = null
        imageCapture = null
        boundLensFacing = null
    }

    companion object {
        /**
         * Converts color temperature in Kelvin (2000K..10000K) to approximate Camera2 RGGB gains.
         */
        fun kelvinToRggbGains(kelvin: Int): RggbChannelVector {
            val temp = kelvin.coerceIn(2000, 10000) / 100.0
            val red: Double
            val green: Double
            val blue: Double

            if (temp <= 66.0) {
                red = 255.0
                green = (99.4708025861 * ln(temp) - 161.1195681661).coerceIn(0.0, 255.0)
                blue = if (temp <= 19.0) {
                    0.0
                } else {
                    (138.5177312231 * ln(temp - 10.0) - 305.0447927307).coerceIn(0.0, 255.0)
                }
            } else {
                red = (329.698727446 * (temp - 60.0).pow(-0.1332047592)).coerceIn(0.0, 255.0)
                green = (288.1221695283 * (temp - 60.0).pow(-0.0755148492)).coerceIn(0.0, 255.0)
                blue = 255.0
            }

            // Normalize relative to green so overall brightness stays balanced
            val gNorm = (green / 255.0).coerceAtLeast(0.25)
            val rGain = ((red / 255.0) / gNorm).toFloat().coerceIn(0.5f, 3.0f)
            val bGain = ((blue / 255.0) / gNorm).toFloat().coerceIn(0.5f, 3.0f)

            return RggbChannelVector(rGain, 1.0f, 1.0f, bGain)
        }
    }
}
