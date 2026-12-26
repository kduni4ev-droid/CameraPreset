package com.kduni4ev.camerapreset.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class CameraPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val settings: CameraSettings = CameraSettings()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("description", description)
        put("isFavorite", isFavorite)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
        put("settings", settingsToJson(settings))
    }

    companion object {
        fun settingsToJson(settings: CameraSettings): JSONObject = JSONObject().apply {
            put("uiStyle", settings.uiStyle.name)
            put("lensFacing", settings.lensFacing.name)
            put("isManualExposure", settings.isManualExposure)
            put("exposureCompensationStops", settings.exposureCompensationStops.toDouble())
            put("iso", settings.iso)
            put("shutterSpeedNs", settings.shutterSpeedNs)
            put("isManualFocus", settings.isManualFocus)
            put("focusNormalized", settings.focusNormalized.toDouble())
            put("whiteBalanceMode", settings.whiteBalanceMode.name)
            put("whiteBalanceKelvin", settings.whiteBalanceKelvin)
            put("meteringMode", settings.meteringMode.name)
            put("colorTone", settings.colorTone.name)
            put("zoomRatio", settings.zoomRatio.toDouble())
            put("flashMode", settings.flashMode.name)
            put("timerSeconds", settings.timerSeconds)
            put("aspectRatio", settings.aspectRatio.name)
            put("gridEnabled", settings.gridEnabled)
            put("levelEnabled", settings.levelEnabled)
            put("histogramEnabled", settings.histogramEnabled)
            put("hapticsEnabled", settings.hapticsEnabled)
        }

        fun settingsFromJson(s: JSONObject): CameraSettings = CameraSettings(
            uiStyle = ProUiStyle.fromName(s.optString("uiStyle")),
            lensFacing = LensFacing.fromName(s.optString("lensFacing")),
            isManualExposure = s.optBoolean("isManualExposure", false),
            exposureCompensationStops = s.optDouble("exposureCompensationStops", 0.0).toFloat(),
            iso = s.optInt("iso", 200),
            shutterSpeedNs = s.optLong("shutterSpeedNs", 16_666_667L),
            isManualFocus = s.optBoolean("isManualFocus", false),
            focusNormalized = s.optDouble("focusNormalized", 0.0).toFloat().coerceIn(0f, 1f),
            whiteBalanceMode = WhiteBalanceMode.fromName(s.optString("whiteBalanceMode")),
            whiteBalanceKelvin = s.optInt("whiteBalanceKelvin", 5500).coerceIn(2000, 10000),
            meteringMode = MeteringMode.fromName(s.optString("meteringMode")),
            colorTone = ColorTonePreset.fromName(s.optString("colorTone")),
            zoomRatio = s.optDouble("zoomRatio", 1.0).toFloat().coerceAtLeast(0.5f),
            flashMode = FlashMode.fromName(s.optString("flashMode")),
            timerSeconds = s.optInt("timerSeconds", 0).coerceIn(0, 10),
            aspectRatio = AspectRatioOption.fromName(s.optString("aspectRatio")),
            gridEnabled = s.optBoolean("gridEnabled", true),
            levelEnabled = s.optBoolean("levelEnabled", true),
            histogramEnabled = s.optBoolean("histogramEnabled", true),
            hapticsEnabled = s.optBoolean("hapticsEnabled", true)
        )

        fun fromJson(obj: JSONObject): CameraPreset {
            val s = obj.optJSONObject("settings") ?: JSONObject()
            val settings = settingsFromJson(s)
            return CameraPreset(
                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                name = obj.optString("name", "Пресет"),
                description = obj.optString("description", ""),
                isFavorite = obj.optBoolean("isFavorite", false),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                settings = settings
            )
        }

        fun listToJsonString(presets: List<CameraPreset>): String {
            val array = JSONArray()
            presets.forEach { array.put(it.toJson()) }
            return array.toString(2)
        }

        fun listFromJsonString(json: String): List<CameraPreset> {
            val array = JSONArray(json)
            return buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(fromJson(obj))
                }
            }
        }
    }
}
