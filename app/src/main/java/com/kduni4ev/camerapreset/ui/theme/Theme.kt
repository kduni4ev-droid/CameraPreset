package com.kduni4ev.camerapreset.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ProAmber = Color(0xFFF5A623)
val ProAmberDark = Color(0xFFC47F0E)
val ProBackground = Color(0xFF0A0C10)
val ProSurface = Color(0xFF151820)
val ProSurfaceVariant = Color(0xFF212632)
val ProOnSurface = Color(0xFFF3F5F8)
val ProOnSurfaceMuted = Color(0xFF9AA1B0)
val ProDanger = Color(0xFFE5534B)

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
