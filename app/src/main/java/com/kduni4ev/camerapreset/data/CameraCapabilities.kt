package com.kduni4ev.camerapreset.data

data class CameraCapabilities(
    val isoRange: IntRange = 100..3200,
    val shutterSpeedRangeNs: LongRange = 250_000L..1_000_000_000L, // 1/4000s .. 1s
    val supportsManualSensor: Boolean = true,
    val supportsManualFocus: Boolean = true,
    val minFocusDistanceDiopters: Float = 10f,
    val evIndexRange: IntRange = -6..6,
    val evStep: Float = 0.5f,
    val minZoomRatio: Float = 1f,
    val maxZoomRatio: Float = 8f,
    val hasFlash: Boolean = true,
    val availableAwbModes: Set<Int> = emptySet()
) {
    val minEvStops: Float get() = evIndexRange.first * evStep
    val maxEvStops: Float get() = evIndexRange.last * evStep
}
