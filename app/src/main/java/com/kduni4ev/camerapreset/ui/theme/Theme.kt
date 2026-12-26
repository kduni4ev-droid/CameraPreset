package com.kduni4ev.camerapreset.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Samsung One UI Pro / Expert RAW palette
val ProAmber = Color(0xFFFFC400)
val ProAmberDark = Color(0xFFD9A300)
val ProBackground = Color(0xFF000000)
val ProSurface = Color(0xFF17171A)
val ProSurfaceVariant = Color(0xFF28282C)
val ProCapsule = Color(0xCC242428)
val ProOnSurface = Color(0xFFFFFFFF)
val ProOnSurfaceMuted = Color(0xFF9E9EA6)
val ProDanger = Color(0xFFFF4D4D)

private val ProDarkColorScheme = darkColorScheme(
    primary = ProAmber,
    onPrimary = Color.Black,
    secondary = ProAmber,
    onSecondary = Color.Black,
    background = ProBackground,
    onBackground = ProOnSurface,
    surface = ProSurface,
    onSurface = ProOnSurface,
    surfaceVariant = ProSurfaceVariant,
    onSurfaceVariant = ProOnSurfaceMuted,
    error = ProDanger,
    onError = Color.White
)

@Composable
fun CameraPresetTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ProDarkColorScheme,
        content = content
    )
}
