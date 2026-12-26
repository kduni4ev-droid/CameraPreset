package com.kduni4ev.camerapreset.data

import android.hardware.camera2.CameraMetadata
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class LensFacing(val label: String) {
    BACK("Основная"),
    FRONT("Фронтальная");

    companion object {
        fun fromName(value: String?): LensFacing =
            entries.firstOrNull { it.name == value } ?: BACK
    }
}

enum class FlashMode(val label: String) {
    OFF("Выкл"),
    AUTO("Авто"),
    ON("Вкл"),
    TORCH("Фонарь");

    companion object {
        fun fromName(value: String?): FlashMode =
            entries.firstOrNull { it.name == value } ?: OFF
    }
}

enum class WhiteBalanceMode(
    val label: String,
    val shortLabel: String,
    val camera2Mode: Int
) {
    AUTO("Авто", "AWB", CameraMetadata.CONTROL_AWB_MODE_AUTO),
    DAYLIGHT("Солнечно", "Солнце", CameraMetadata.CONTROL_AWB_MODE_DAYLIGHT),
    CLOUDY("Облачно", "Облака", CameraMetadata.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT),
    SHADE("Тень", "Тень", CameraMetadata.CONTROL_AWB_MODE_SHADE),
    INCANDESCENT("Лампа накал.", "Лампа", CameraMetadata.CONTROL_AWB_MODE_INCANDESCENT),
    FLUORESCENT("Флуоресцент", "Флуор.", CameraMetadata.CONTROL_AWB_MODE_FLUORESCENT),
    TWILIGHT("Сумерки", "Сумерки", CameraMetadata.CONTROL_AWB_MODE_TWILIGHT),
    MANUAL_KELVIN("Вручную (K)", "K", CameraMetadata.CONTROL_AWB_MODE_OFF);

    companion object {
        fun fromName(value: String?): WhiteBalanceMode =
            entries.firstOrNull { it.name == value } ?: AUTO
    }
}

data class CameraSettings(
    val lensFacing: LensFacing = LensFacing.BACK,
    val isManualExposure: Boolean = false,
    val exposureCompensationStops: Float = 0f,
    val iso: Int = 200,
    val shutterSpeedNs: Long = 16_666_667L, // 1/60s
    val isManualFocus: Boolean = false,
    val focusNormalized: Float = 0f, // 0f = infinity, 1f = macro closest
    val whiteBalanceMode: WhiteBalanceMode = WhiteBalanceMode.AUTO,
    val whiteBalanceKelvin: Int = 5500,
    val zoomRatio: Float = 1.0f,
    val flashMode: FlashMode = FlashMode.OFF,
    val timerSeconds: Int = 0,
    val gridEnabled: Boolean = true
) {
    fun formatIso(): String = if (isManualExposure) "$iso" else "Авто"

    fun formatShutter(): String = if (isManualExposure) {
        formatShutterSpeedNs(shutterSpeedNs)
    } else {
        "Авто"
    }

    fun formatEv(): String {
        val rounded = (exposureCompensationStops * 10f).roundToInt() / 10f
        return when {
            abs(rounded) < 0.05f -> "0.0"
            rounded > 0f -> String.format(Locale.US, "+%.1f", rounded)
            else -> String.format(Locale.US, "%.1f", rounded)
        }
    }

    fun formatFocus(): String {
        if (!isManualFocus) return "AF"
        return when {
            focusNormalized <= 0.03f -> "∞"
            focusNormalized >= 0.95f -> "Макро"
            else -> "${(focusNormalized * 100).roundToInt()}%"
        }
    }

    fun formatWhiteBalance(): String = when (whiteBalanceMode) {
        WhiteBalanceMode.MANUAL_KELVIN -> "${whiteBalanceKelvin}K"
        else -> whiteBalanceMode.shortLabel
    }

    fun formatZoom(): String = String.format(Locale.US, "%.1fx", zoomRatio)

    /**
     * Compact tags displayed on preset archive cards and save dialog.
     */
    fun summaryBadges(): List<String> {
        val list = mutableListOf<String>()
        if (isManualExposure) {
            list += "ISO $iso"
            list += formatShutterSpeedNs(shutterSpeedNs)
        } else {
            val ev = formatEv()
            if (ev != "0.0") list += "EV $ev" else list += "AE Авто"
        }
        if (isManualFocus) {
            list += "MF ${formatFocus()}"
        } else {
            list += "AF"
        }
        if (whiteBalanceMode != WhiteBalanceMode.AUTO) {
            list += "WB ${formatWhiteBalance()}"
        }
        if (zoomRatio > 1.05f) {
            list += formatZoom()
        }
        if (flashMode != FlashMode.OFF) {
            list += "Вспышка: ${flashMode.label}"
        }
        if (timerSeconds > 0) {
            list += "${timerSeconds}с"
        }
        return list
    }

    companion object {
        fun formatShutterSpeedNs(ns: Long): String {
            if (ns <= 0L) return "Авто"
            val seconds = ns / 1_000_000_000.0
            return if (seconds >= 0.45) {
                if (seconds >= 10.0) {
                    "${seconds.roundToInt()}с"
                } else {
                    String.format(Locale.US, "%.1fс", seconds)
                }
            } else {
                val denom = (1.0 / seconds).roundToInt().coerceAtLeast(1)
                "1/$denom"
            }
        }
    }
}
