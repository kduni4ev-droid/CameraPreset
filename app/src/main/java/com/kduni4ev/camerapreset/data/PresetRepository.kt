package com.kduni4ev.camerapreset.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class PresetRepository(context: Context) {

    private val storageFile = File(context.applicationContext.filesDir, "camera_presets.json")
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _presets = MutableStateFlow<List<CameraPreset>>(emptyList())
    val presets: StateFlow<List<CameraPreset>> = _presets.asStateFlow()

    init {
        loadOrInitialize()
    }

    private fun loadOrInitialize() {
        val loaded = if (storageFile.exists()) {
            runCatching {
                CameraPreset.listFromJsonString(storageFile.readText(Charsets.UTF_8))
            }.getOrNull()
        } else {
            null
        }

        val initial = if (loaded != null) {
            sortPresets(loaded)
        } else {
            val defaults = defaultStarterPresets()
            persist(defaults)
            sortPresets(defaults)
        }
        _presets.value = initial
    }

    fun saveNewPreset(
        name: String,
        description: String,
        settings: CameraSettings,
        isFavorite: Boolean = false
    ): CameraPreset {
        val now = System.currentTimeMillis()
        val preset = CameraPreset(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            description = description.trim(),
            isFavorite = isFavorite,
            createdAt = now,
            updatedAt = now,
            settings = settings
        )
        val updated = sortPresets(_presets.value + preset)
        _presets.value = updated
        persist(updated)
        return preset
    }

    fun updatePreset(
        id: String,
        name: String? = null,
        description: String? = null,
        settings: CameraSettings? = null,
        isFavorite: Boolean? = null
    ): CameraPreset? {
        var result: CameraPreset? = null
        val updated = _presets.value.map { item ->
            if (item.id == id) {
                val modified = item.copy(
                    name = name?.trim() ?: item.name,
                    description = description?.trim() ?: item.description,
                    settings = settings ?: item.settings,
                    isFavorite = isFavorite ?: item.isFavorite,
                    updatedAt = System.currentTimeMillis()
                )
                result = modified
                modified
            } else {
                item
            }
        }
        val sorted = sortPresets(updated)
        _presets.value = sorted
        persist(sorted)
        return result
    }

    fun toggleFavorite(id: String) {
        val current = _presets.value.firstOrNull { it.id == id } ?: return
        updatePreset(id = id, isFavorite = !current.isFavorite)
    }

    fun duplicatePreset(id: String): CameraPreset? {
        val original = _presets.value.firstOrNull { it.id == id } ?: return null
        return saveNewPreset(
            name = "${original.name} (копия)",
            description = original.description,
            settings = original.settings,
            isFavorite = false
        )
    }

    fun deletePreset(id: String) {
        val updated = _presets.value.filterNot { it.id == id }
        _presets.value = updated
        persist(updated)
    }

    private fun sortPresets(list: List<CameraPreset>): List<CameraPreset> =
        list.sortedWith(
            compareByDescending<CameraPreset> { it.isFavorite }
                .thenByDescending { it.updatedAt }
        )

    private fun persist(list: List<CameraPreset>) {
        val serialized = CameraPreset.listToJsonString(list)
        ioScope.launch {
            synchronized(storageFile) {
                runCatching {
                    val tmp = File(storageFile.parentFile, "${storageFile.name}.tmp")
                    tmp.writeText(serialized, Charsets.UTF_8)
                    if (!tmp.renameTo(storageFile)) {
                        storageFile.writeText(serialized, Charsets.UTF_8)
                        tmp.delete()
                    }
                }
            }
        }
    }

    companion object {
        private fun defaultStarterPresets(): List<CameraPreset> {
            val now = System.currentTimeMillis()
            return listOf(
                CameraPreset(
                    id = "starter-auto",
                    name = "Авто",
                    description = "Стандартные автоматические настройки",
                    isFavorite = true,
                    createdAt = now,
                    updatedAt = now,
                    settings = CameraSettings()
                ),
                CameraPreset(
                    id = "starter-night",
                    name = "Ночной город",
                    description = "Высокое ISO и длинная выдержка для ночных сцен",
                    isFavorite = true,
                    createdAt = now - 1000,
                    updatedAt = now - 1000,
                    settings = CameraSettings(
                        isManualExposure = true,
                        iso = 800,
                        shutterSpeedNs = 66_666_667L, // 1/15s
                        isManualFocus = true,
                        focusNormalized = 0f, // infinity
                        whiteBalanceMode = WhiteBalanceMode.MANUAL_KELVIN,
                        whiteBalanceKelvin = 4200
                    )
                ),
                CameraPreset(
                    id = "starter-macro",
                    name = "Макро",
                    description = "Ручной ближний фокус для мелких деталей",
                    isFavorite = true,
                    createdAt = now - 2000,
                    updatedAt = now - 2000,
                    settings = CameraSettings(
                        isManualExposure = false,
                        exposureCompensationStops = 0f,
                        isManualFocus = true,
                        focusNormalized = 0.90f,
                        whiteBalanceMode = WhiteBalanceMode.DAYLIGHT,
                        zoomRatio = 1.5f
                    )
                ),
                CameraPreset(
                    id = "starter-action",
                    name = "Динамика",
                    description = "Короткая выдержка 1/1000 для заморозки движения",
                    isFavorite = false,
                    createdAt = now - 3000,
                    updatedAt = now - 3000,
                    settings = CameraSettings(
                        isManualExposure = true,
                        iso = 400,
                        shutterSpeedNs = 1_000_000L, // 1/1000s
                        isManualFocus = false,
                        whiteBalanceMode = WhiteBalanceMode.AUTO
                    )
                ),
                CameraPreset(
                    id = "starter-sunset",
                    name = "Тёплый закат",
                    description = "Слегка затемнённая экспозиция и тёплый баланс белого",
                    isFavorite = false,
                    createdAt = now - 4000,
                    updatedAt = now - 4000,
                    settings = CameraSettings(
                        isManualExposure = false,
                        exposureCompensationStops = -0.5f,
                        isManualFocus = false,
                        whiteBalanceMode = WhiteBalanceMode.SHADE
                    )
                )
            )
        }
    }
}
