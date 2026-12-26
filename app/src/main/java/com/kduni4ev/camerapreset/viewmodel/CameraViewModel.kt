package com.kduni4ev.camerapreset.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import org.json.JSONObject
import com.kduni4ev.camerapreset.data.AspectRatioOption
import com.kduni4ev.camerapreset.data.CameraCapabilities
import com.kduni4ev.camerapreset.data.CameraPreset
import com.kduni4ev.camerapreset.data.CameraSettings
import com.kduni4ev.camerapreset.data.ColorTonePreset
import com.kduni4ev.camerapreset.data.FlashMode
import com.kduni4ev.camerapreset.data.LensFacing
import com.kduni4ev.camerapreset.data.LiveCameraTelemetry
import com.kduni4ev.camerapreset.data.MeteringMode
import com.kduni4ev.camerapreset.data.PresetRepository
import com.kduni4ev.camerapreset.data.ProUiStyle
import com.kduni4ev.camerapreset.data.WhiteBalanceMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ProControlTab(val label: String) {
    SHUTTER("S"),
    ISO("ISO"),
    EV("EV"),
    FOCUS("MF"),
    WB("WB"),
    TONE("Тон")
}

data class CameraUiState(
    val settings: CameraSettings = CameraSettings(),
    val capabilities: CameraCapabilities = CameraCapabilities(),
    val telemetry: LiveCameraTelemetry = LiveCameraTelemetry(),
    val activePresetId: String? = null,
    val activePresetName: String? = null,
    val isModifiedFromPreset: Boolean = false,
    val keepLastSettings: Boolean = true,
    val selectedTab: ProControlTab? = null,
    val showQuickToolsBar: Boolean = false,
    val lastCapturedUri: Uri? = null,
    val isCapturing: Boolean = false,
    val countdownSeconds: Int = 0,
    val statusMessage: String? = null
)

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PresetRepository(application)
    private val sessionPrefs = application.getSharedPreferences("camera_preset_session", Context.MODE_PRIVATE)

    val presets: StateFlow<List<CameraPreset>> = repository.presets
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var messageJob: Job? = null

    init {
        val keepEnabled = sessionPrefs.getBoolean(KEY_KEEP_LAST_SETTINGS, true)
        val savedJson = if (keepEnabled) sessionPrefs.getString(KEY_LAST_SETTINGS_JSON, null) else null
        val restoredSettings = savedJson?.let {
            runCatching { CameraPreset.settingsFromJson(JSONObject(it)) }.getOrNull()
        }

        if (keepEnabled && restoredSettings != null) {
            val savedPresetId = sessionPrefs.getString(KEY_LAST_PRESET_ID, null)
            val existingPreset = presets.value.firstOrNull { it.id == savedPresetId }
            _uiState.update {
                it.copy(
                    settings = restoredSettings,
                    activePresetId = existingPreset?.id,
                    activePresetName = existingPreset?.name,
                    isModifiedFromPreset = existingPreset != null && existingPreset.settings != restoredSettings,
                    keepLastSettings = true
                )
            }
        } else {
            val first = presets.value.firstOrNull()
            _uiState.update {
                it.copy(
                    settings = first?.settings ?: CameraSettings(),
                    activePresetId = first?.id,
                    activePresetName = first?.name,
                    isModifiedFromPreset = false,
                    keepLastSettings = keepEnabled
                )
            }
        }
    }

    private fun persistSessionIfEnabled() {
        val state = _uiState.value
        if (!state.keepLastSettings) return
        sessionPrefs.edit()
            .putString(KEY_LAST_SETTINGS_JSON, CameraPreset.settingsToJson(state.settings).toString())
            .putString(KEY_LAST_PRESET_ID, state.activePresetId)
            .apply()
    }

    fun toggleKeepLastSettings() {
        val next = !_uiState.value.keepLastSettings
        _uiState.update { it.copy(keepLastSettings = next) }
        val editor = sessionPrefs.edit().putBoolean(KEY_KEEP_LAST_SETTINGS, next)
        if (next) {
            val state = _uiState.value
            editor
                .putString(KEY_LAST_SETTINGS_JSON, CameraPreset.settingsToJson(state.settings).toString())
                .putString(KEY_LAST_PRESET_ID, state.activePresetId)
        } else {
            editor
                .remove(KEY_LAST_SETTINGS_JSON)
                .remove(KEY_LAST_PRESET_ID)
        }
        editor.apply()
    }

    fun onCapabilitiesUpdated(capabilities: CameraCapabilities) {
        _uiState.update { state ->
            val s = state.settings
            val adjusted = s.copy(
                iso = s.iso.coerceIn(capabilities.isoRange),
                shutterSpeedNs = s.shutterSpeedNs.coerceIn(capabilities.shutterSpeedRangeNs),
                exposureCompensationStops = s.exposureCompensationStops.coerceIn(
                    capabilities.minEvStops,
                    capabilities.maxEvStops
                ),
                zoomRatio = s.zoomRatio.coerceIn(capabilities.minZoomRatio, capabilities.maxZoomRatio)
            )
            state.copy(capabilities = capabilities, settings = adjusted)
        }
    }

    fun onTelemetryUpdated(aperture: Float?, iso: Int?, shutterNs: Long?) {
        _uiState.update { state ->
            state.copy(
                telemetry = state.telemetry.copy(
                    aperture = aperture ?: state.telemetry.aperture,
                    measuredIso = iso ?: state.telemetry.measuredIso,
                    measuredShutterNs = shutterNs ?: state.telemetry.measuredShutterNs
                )
            )
        }
    }

    fun onHistogramUpdated(bins: FloatArray) {
        _uiState.update { state ->
            state.copy(telemetry = state.telemetry.copy(histogramBins = bins))
        }
    }

    fun selectTab(tab: ProControlTab?) {
        _uiState.update { state ->
            state.copy(
                selectedTab = if (state.selectedTab == tab) null else tab,
                showQuickToolsBar = false
            )
        }
    }

    fun toggleQuickToolsBar() {
        _uiState.update { state ->
            state.copy(
                showQuickToolsBar = !state.showQuickToolsBar,
                selectedTab = if (!state.showQuickToolsBar) null else state.selectedTab
            )
        }
    }

    fun applyPreset(preset: CameraPreset) {
        val caps = _uiState.value.capabilities
        val adjusted = preset.settings.copy(
            iso = preset.settings.iso.coerceIn(caps.isoRange),
            shutterSpeedNs = preset.settings.shutterSpeedNs.coerceIn(caps.shutterSpeedRangeNs),
            exposureCompensationStops = preset.settings.exposureCompensationStops.coerceIn(
                caps.minEvStops,
                caps.maxEvStops
            ),
            zoomRatio = preset.settings.zoomRatio.coerceIn(caps.minZoomRatio, caps.maxZoomRatio)
        )
        _uiState.update {
            it.copy(
                settings = adjusted,
                activePresetId = preset.id,
                activePresetName = preset.name,
                isModifiedFromPreset = false
            )
        }
        persistSessionIfEnabled()
        showStatus("Пресет «${preset.name}»")
    }

    fun updateSettings(transform: (CameraSettings) -> CameraSettings) {
        _uiState.update { state ->
            val newSettings = transform(state.settings)
            val activePreset = presets.value.firstOrNull { it.id == state.activePresetId }
            val modified = activePreset != null && activePreset.settings != newSettings
            state.copy(
                settings = newSettings,
                isModifiedFromPreset = modified
            )
        }
        persistSessionIfEnabled()
    }

    fun toggleLensFacing() {
        updateSettings { s ->
            s.copy(
                lensFacing = if (s.lensFacing == LensFacing.BACK) LensFacing.FRONT else LensFacing.BACK,
                zoomRatio = 1.0f
            )
        }
    }

    fun cycleFlashMode() {
        updateSettings { s ->
            val next = when (s.flashMode) {
                FlashMode.OFF -> FlashMode.AUTO
                FlashMode.AUTO -> FlashMode.ON
                FlashMode.ON -> FlashMode.TORCH
                FlashMode.TORCH -> FlashMode.OFF
            }
            s.copy(flashMode = next)
        }
    }

    fun cycleTimer() {
        updateSettings { s ->
            val next = when (s.timerSeconds) {
                0 -> 3
                3 -> 5
                5 -> 10
                else -> 0
            }
            s.copy(timerSeconds = next)
        }
    }

    fun cycleAspectRatio() {
        updateSettings { s ->
            val next = when (s.aspectRatio) {
                AspectRatioOption.RATIO_3_4 -> AspectRatioOption.RATIO_9_16
                AspectRatioOption.RATIO_9_16 -> AspectRatioOption.RATIO_1_1
                AspectRatioOption.RATIO_1_1 -> AspectRatioOption.RATIO_3_4
            }
            s.copy(aspectRatio = next)
        }
    }

    fun setAspectRatio(ratio: AspectRatioOption) {
        updateSettings { it.copy(aspectRatio = ratio) }
    }

    fun toggleGrid() {
        updateSettings { it.copy(gridEnabled = !it.gridEnabled) }
    }

    fun toggleLevel() {
        updateSettings { it.copy(levelEnabled = !it.levelEnabled) }
    }

    fun toggleHistogram() {
        updateSettings { it.copy(histogramEnabled = !it.histogramEnabled) }
    }

    fun toggleHaptics() {
        updateSettings { it.copy(hapticsEnabled = !it.hapticsEnabled) }
    }

    fun setAutoExposure() {
        updateSettings { it.copy(isManualExposure = false) }
    }

    fun setManualIso(iso: Int) {
        updateSettings { it.copy(isManualExposure = true, iso = iso) }
    }

    fun setManualShutter(shutterNs: Long) {
        updateSettings { it.copy(isManualExposure = true, shutterSpeedNs = shutterNs) }
    }

    fun setExposureCompensation(evStops: Float) {
        updateSettings { it.copy(isManualExposure = false, exposureCompensationStops = evStops) }
    }

    fun setAutoFocus() {
        updateSettings { it.copy(isManualFocus = false) }
    }

    fun setManualFocus(normalized: Float) {
        updateSettings { it.copy(isManualFocus = true, focusNormalized = normalized.coerceIn(0f, 1f)) }
    }

    fun toggleFocusMode() {
        val current = _uiState.value.settings
        if (current.isManualFocus) {
            setAutoFocus()
        } else {
            setManualFocus(current.focusNormalized)
            selectTab(ProControlTab.FOCUS)
        }
    }

    fun setWhiteBalanceMode(mode: WhiteBalanceMode) {
        updateSettings { it.copy(whiteBalanceMode = mode) }
    }

    fun setWhiteBalanceKelvin(kelvin: Int) {
        updateSettings {
            it.copy(
                whiteBalanceMode = WhiteBalanceMode.MANUAL_KELVIN,
                whiteBalanceKelvin = kelvin.coerceIn(2000, 10000)
            )
        }
    }

    fun setZoom(zoom: Float) {
        val caps = _uiState.value.capabilities
        updateSettings { it.copy(zoomRatio = zoom.coerceIn(caps.minZoomRatio, caps.maxZoomRatio)) }
    }

    fun toggleUiStyle() {
        updateSettings { s ->
            val next = if (s.uiStyle == ProUiStyle.EXPERT_RAW) ProUiStyle.SAMSUNG_PRO else ProUiStyle.EXPERT_RAW
            s.copy(uiStyle = next)
        }
    }

    fun setUiStyle(style: ProUiStyle) {
        updateSettings { it.copy(uiStyle = style) }
    }

    fun cycleMeteringMode() {
        updateSettings { s ->
            val next = when (s.meteringMode) {
                MeteringMode.CENTER -> MeteringMode.MATRIX
                MeteringMode.MATRIX -> MeteringMode.SPOT
                MeteringMode.SPOT -> MeteringMode.CENTER
            }
            s.copy(meteringMode = next)
        }
        val mode = _uiState.value.settings.meteringMode
        showStatus("Замер: ${mode.label}")
    }

    fun setColorTone(tone: ColorTonePreset) {
        updateSettings { it.copy(colorTone = tone) }
    }

    fun resetToAuto() {
        updateSettings { s ->
            CameraSettings(
                lensFacing = s.lensFacing,
                aspectRatio = s.aspectRatio,
                gridEnabled = s.gridEnabled,
                levelEnabled = s.levelEnabled,
                histogramEnabled = s.histogramEnabled,
                hapticsEnabled = s.hapticsEnabled
            )
        }
        showStatus("Сброшено на Авто")
    }

    // --- Archive CRUD ---

    fun saveCurrentAsNewPreset(name: String, description: String, isFavorite: Boolean) {
        val saved = repository.saveNewPreset(
            name = name,
            description = description,
            settings = _uiState.value.settings,
            isFavorite = isFavorite
        )
        _uiState.update {
            it.copy(
                activePresetId = saved.id,
                activePresetName = saved.name,
                isModifiedFromPreset = false
            )
        }
        persistSessionIfEnabled()
        showStatus("Пресет «${saved.name}» сохранён")
    }

    fun overwriteActivePreset() {
        val activeId = _uiState.value.activePresetId ?: return
        val updated = repository.updatePreset(
            id = activeId,
            settings = _uiState.value.settings
        ) ?: return
        _uiState.update {
            it.copy(
                activePresetName = updated.name,
                isModifiedFromPreset = false
            )
        }
        showStatus("Пресет «${updated.name}» обновлён")
    }

    fun renamePreset(id: String, newName: String, newDescription: String) {
        val updated = repository.updatePreset(id = id, name = newName, description = newDescription)
        if (updated != null && _uiState.value.activePresetId == id) {
            _uiState.update { it.copy(activePresetName = updated.name) }
        }
        showStatus("Пресет обновлён")
    }

    fun updateFullPreset(
        id: String,
        name: String,
        description: String,
        isFavorite: Boolean,
        settings: CameraSettings
    ) {
        val updated = repository.updatePreset(
            id = id,
            name = name,
            description = description,
            settings = settings,
            isFavorite = isFavorite
        ) ?: return
        if (_uiState.value.activePresetId == id) {
            applyPreset(updated)
        } else {
            showStatus("Пресет «${updated.name}» обновлён")
        }
    }

    fun toggleFavoritePreset(id: String) {
        repository.toggleFavorite(id)
    }

    fun duplicatePreset(id: String) {
        val copy = repository.duplicatePreset(id)
        if (copy != null) {
            showStatus("Создана копия «${copy.name}»")
        }
    }

    fun deletePreset(id: String) {
        repository.deletePreset(id)
        if (_uiState.value.activePresetId == id) {
            _uiState.update {
                it.copy(
                    activePresetId = null,
                    activePresetName = null,
                    isModifiedFromPreset = false
                )
            }
        }
        showStatus("Пресет удалён")
    }

    // --- Capture & Timer ---

    fun triggerCapture(onExecuteCapture: () -> Unit) {
        if (_uiState.value.isCapturing) return
        val timerSec = _uiState.value.settings.timerSeconds
        if (timerSec <= 0) {
            _uiState.update { it.copy(isCapturing = true) }
            onExecuteCapture()
        } else {
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                _uiState.update { it.copy(isCapturing = true, countdownSeconds = timerSec) }
                for (remaining in timerSec downTo 1) {
                    _uiState.update { it.copy(countdownSeconds = remaining) }
                    delay(1000L)
                }
                _uiState.update { it.copy(countdownSeconds = 0) }
                onExecuteCapture()
            }
        }
    }

    fun cancelCountdown() {
        timerJob?.cancel()
        _uiState.update { it.copy(isCapturing = false, countdownSeconds = 0) }
    }

    fun onPhotoSaved(uri: Uri) {
        _uiState.update { it.copy(isCapturing = false, lastCapturedUri = uri) }
        showStatus("Фото сохранено")
    }

    fun onPhotoError(error: String) {
        _uiState.update { it.copy(isCapturing = false) }
        showStatus(error)
    }

    fun showStatus(message: String) {
        messageJob?.cancel()
        _uiState.update { it.copy(statusMessage = message) }
        messageJob = viewModelScope.launch {
            delay(2200L)
            _uiState.update { it.copy(statusMessage = null) }
        }
    }

    companion object {
        private const val KEY_KEEP_LAST_SETTINGS = "keep_last_settings"
        private const val KEY_LAST_SETTINGS_JSON = "last_settings_json"
        private const val KEY_LAST_PRESET_ID = "last_preset_id"
    }
}
