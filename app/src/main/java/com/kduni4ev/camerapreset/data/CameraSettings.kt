package com.kduni4ev.camerapreset.data

import android.hardware.camera2.CameraMetadata
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ProUiStyle(val label: String) {
    EXPERT_RAW("EXPERT RAW"),
    SAMSUNG_PRO("ПРО");

    companion object {
        fun fromName(value: String?): ProUiStyle =
            entries.firstOrNull { it.name == value } ?: EXPERT_RAW
    }
}

enum class MeteringMode(val label: String, val shortLabel: String) {
    CENTER("Центрально-взвеш.", "Центр"),
    MATRIX("Матричный", "Матрица"),
    SPOT("Точечный", "Точка");

    companion object {
        fun fromName(value: String?): MeteringMode =
            entries.firstOrNull { it.name == value } ?: CENTER
    }
}

enum class ColorTonePreset(
    val label: String,
    val camera2Effect: Int
) {
    ORIGINAL("Оригинал", CameraMetadata.CONTROL_EFFECT_MODE_OFF),
    MONO("Ч/Б Моно", CameraMetadata.CONTROL_EFFECT_MODE_MONO),
    SEPIA("Сепия", CameraMetadata.CONTROL_EFFECT_MODE_SEPIA),
    NEGATIVE("Негатив", CameraMetadata.CONTROL_EFFECT_MODE_NEGATIVE),
    POSTERIZE("Постер", CameraMetadata.CONTROL_EFFECT_MODE_POSTERIZE),
    AQUA("Аква", CameraMetadata.CONTROL_EFFECT_MODE_AQUA);

    companion object {
        fun fromName(value: String?): ColorTonePreset =
            entries.firstOrNull { it.name == value } ?: ORIGINAL
    }
}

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

enum class AspectRatioOption(val label: String, val ratioValue: Float) {
    RATIO_3_4("3:4", 3f / 4f),
    RATIO_9_16("9:16", 9f / 16f),
    RATIO_1_1("1:1", 1f);

    companion object {
        fun fromName(value: String?): AspectRatioOption =
            entries.firstOrNull { it.name == value } ?: RATIO_3_4
    }
}

enum class WhiteBalanceMode(
    val label: String,
    val shortLabel: String,
    val camera2Mode: Int
) {
    AUTO("Авто", "AWB", CameraMetadata.CONTROL_AWB_MODE_AUTO),
    DAYLIGHT("Солнце", "5500K", CameraMetadata.CONTROL_AWB_MODE_DAYLIGHT),
    CLOUDY("Облачно", "6500K", CameraMetadata.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT),
    SHADE("Тень", "7500K", CameraMetadata.CONTROL_AWB_MODE_SHADE),
    INCANDESCENT("Лампа", "2800K", CameraMetadata.CONTROL_AWB_MODE_INCANDESCENT),
    FLUORESCENT("Флуор.", "4200K", CameraMetadata.CONTROL_AWB_MODE_FLUORESCENT),
    TWILIGHT("Сумерки", "3500K", CameraMetadata.CONTROL_AWB_MODE_TWILIGHT),
    MANUAL_KELVIN("Кельвины", "K", CameraMetadata.CONTROL_AWB_MODE_OFF);

    companion object {
        fun fromName(value: String?): WhiteBalanceMode =
            entries.firstOrNull { it.name == value } ?: AUTO
    }
}

data class LiveCameraTelemetry(
    val aperture: Float? = null,
    val measuredIso: Int? = null,
    val measuredShutterNs: Long? = null,
    val histogramBins: FloatArray = FloatArray(0)
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LiveCameraTelemetry) return false
        return aperture == other.aperture &&
            measuredIso == other.measuredIso &&
            measuredShutterNs == other.measuredShutterNs &&
            histogramBins.contentEquals(other.histogramBins)
    }

    override fun hashCode(): Int {
        var result = aperture?.hashCode() ?: 0
        result = 31 * result + (measuredIso ?: 0)
        result = 31 * result + (measuredShutterNs?.hashCode() ?: 0)
        result = 31 * result + histogramBins.contentHashCode()
        return result
    }
}

data class CameraSettings(
    val uiStyle: ProUiStyle = ProUiStyle.EXPERT_RAW,
    val lensFacing: LensFacing = LensFacing.BACK,
    val isManualExposure: Boolean = false,
    val exposureCompensationStops: Float = 0f,
    val iso: Int = 200,
    val shutterSpeedNs: Long = 16_666_667L, // 1/60s
    val isManualFocus: Boolean = false,
    val focusNormalized: Float = 0f, // 0f = infinity, 1f = macro closest
    val whiteBalanceMode: WhiteBalanceMode = WhiteBalanceMode.AUTO,
    val whiteBalanceKelvin: Int = 5500,
    val meteringMode: MeteringMode = MeteringMode.CENTER,
    val colorTone: ColorTonePreset = ColorTonePreset.ORIGINAL,
    val zoomRatio: Float = 1.0f,
    val flashMode: FlashMode = FlashMode.OFF,
    val timerSeconds: Int = 0,
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_3_4,
    val gridEnabled: Boolean = true,
    val levelEnabled: Boolean = true,
    val histogramEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
) {
    fun formatIso(liveMeasuredIso: Int? = null): String = when {
        isManualExposure -> "$iso"
        liveMeasuredIso != null -> "$liveMeasuredIso"
        else -> "200"
    }

    fun formatShutter(liveMeasuredNs: Long? = null): String = when {
        isManualExposure -> formatShutterSpeedNs(shutterSpeedNs)
        liveMeasuredNs != null -> formatShutterSpeedNs(liveMeasuredNs)
        else -> "1/60"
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
        WhiteBalanceMode.AUTO -> "${whiteBalanceKelvin}K"
        else -> whiteBalanceMode.shortLabel
    }

    fun formatZoom(): String = String.format(Locale.US, "%.1fx", zoomRatio)

    fun summaryBadges(): List<String> {
        val list = mutableListOf<String>()
        if (isManualExposure) {
            list += "ISO $iso"
            list += "S ${formatShutterSpeedNs(shutterSpeedNs)}"
        } else {
            val ev = formatEv()
            if (ev != "0.0") list += "EV $ev" else list += "AE Авто"
        }
        if (isManualFocus) list += "MF ${formatFocus()}" else list += "AF"
        if (whiteBalanceMode != WhiteBalanceMode.AUTO) list += "WB ${formatWhiteBalance()}"
        if (colorTone != ColorTonePreset.ORIGINAL) list += colorTone.label
        if (meteringMode != MeteringMode.CENTER) list += "Замер: ${meteringMode.shortLabel}"
        if (abs(zoomRatio - 1.0f) > 0.08f) list += formatZoom()
        if (aspectRatio != AspectRatioOption.RATIO_3_4) list += aspectRatio.label
        if (flashMode != FlashMode.OFF) list += "Вспышка: ${flashMode.label}"
        if (timerSeconds > 0) list += "${timerSeconds}с"
        return list
    }

    companion object {
        fun formatShutterSpeedNs(ns: Long): String {
            if (ns <= 0L) return "1/60"
            val seconds = ns / 1_000_000_000.0
            return if (seconds >= 0.45) {
                if (seconds >= 10.0) {
                    "${seconds.roundToInt()}s"
                } else {
                    String.format(Locale.US, "%.1fs", seconds)
                }
            } else {
                val denom = (1.0 / seconds).roundToInt().coerceAtLeast(1)
                "1/$denom"
            }
        }
    }
}
