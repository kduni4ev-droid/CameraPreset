package com.kduni4ev.camerapreset.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kduni4ev.camerapreset.data.CameraCapabilities
import com.kduni4ev.camerapreset.data.CameraPreset
import com.kduni4ev.camerapreset.data.CameraSettings
import com.kduni4ev.camerapreset.data.ColorTonePreset
import com.kduni4ev.camerapreset.data.FlashMode
import com.kduni4ev.camerapreset.ui.theme.ProAmber
import com.kduni4ev.camerapreset.ui.theme.ProOnSurface
import com.kduni4ev.camerapreset.viewmodel.ProControlTab
import kotlin.math.abs

private data class LensOption(val label: String, val zoom: Float)

@Composable
fun CameraTopBar(
    settings: CameraSettings,
    capabilities: CameraCapabilities,
    activePresetName: String?,
    isModifiedFromPreset: Boolean,
    selectedTab: ProControlTab?,
    pillBg: Color,
    onOpenArchive: () -> Unit,
    onCycleFlash: () -> Unit,
    onCycleTimer: () -> Unit,
    onCycleRatio: () -> Unit,
    onCycleMetering: () -> Unit,
    onSelectToneTab: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent)
                )
            )
            .statusBarsPadding()
            .height(48.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(pillBg)
                .clickable(onClick = onOpenArchive)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = "Архив пресетов",
                tint = ProAmber,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = buildString {
                    append(activePresetName ?: "Пресеты")
                    if (isModifiedFromPreset) append("*")
                },
                color = ProOnSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (capabilities.hasFlash) {
                IconButton(onClick = onCycleFlash, modifier = Modifier.size(34.dp)) {
                    val icon = when (settings.flashMode) {
                        FlashMode.OFF -> Icons.Default.FlashOff
                        FlashMode.AUTO -> Icons.Default.FlashAuto
                        FlashMode.ON -> Icons.Default.FlashOn
                        FlashMode.TORCH -> Icons.Default.Highlight
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = "Вспышка",
                        tint = if (settings.flashMode == FlashMode.OFF) ProOnSurface else ProAmber,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            IconButton(onClick = onCycleTimer, modifier = Modifier.size(34.dp)) {
                if (settings.timerSeconds == 0) {
                    Icon(Icons.Default.TimerOff, contentDescription = "Таймер", tint = ProOnSurface, modifier = Modifier.size(19.dp))
                } else {
                    Text("${settings.timerSeconds}с", color = ProAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onCycleRatio)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Text(settings.aspectRatio.label, color = ProOnSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            IconButton(onClick = onCycleMetering, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Default.CenterFocusWeak,
                    contentDescription = "Замер экспозиции",
                    tint = ProOnSurface,
                    modifier = Modifier.size(19.dp)
                )
            }

            IconButton(onClick = onSelectToneTab, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Default.ColorLens,
                    contentDescription = "Цветовой тон",
                    tint = if (settings.colorTone != ColorTonePreset.ORIGINAL || selectedTab == ProControlTab.TONE) ProAmber else ProOnSurface,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
fun AiryPresetStrip(
    presets: List<CameraPreset>,
    activePresetId: String?,
    pillBg: Color,
    onSaveClick: () -> Unit,
    onSelectPreset: (CameraPreset) -> Unit,
    onOpenArchiveClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(pillBg)
                .clickable(onClick = onSaveClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Save,
                contentDescription = "Сохранить пресет",
                tint = ProAmber,
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(Modifier.width(8.dp))

        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            presets.forEach { preset ->
                val selected = preset.id == activePresetId
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) ProAmber.copy(alpha = 0.22f) else pillBg.copy(alpha = 0.6f))
                        .border(
                            0.6.dp,
                            if (selected) ProAmber.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.16f),
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectPreset(preset) }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = preset.name,
                        color = if (selected) ProAmber else ProOnSurface,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(pillBg)
                .clickable(onClick = onOpenArchiveClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.FolderOpen,
                contentDescription = "Открыть архив",
                tint = ProOnSurface,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun QuickToolsCapsule(
    settings: CameraSettings,
    pillBg: Color,
    onOpenSettings: () -> Unit,
    onCycleTimer: () -> Unit,
    onCycleRatio: () -> Unit,
    onCycleMetering: () -> Unit,
    onOpenTone: () -> Unit,
    onToggleGrid: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(pillBg)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onOpenSettings, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.Settings, contentDescription = "Настройки", tint = ProOnSurface)
        }
        IconButton(onClick = onCycleTimer, modifier = Modifier.size(36.dp)) {
            if (settings.timerSeconds == 0) {
                Icon(Icons.Default.Timer, contentDescription = "Таймер", tint = ProOnSurface)
            } else {
                Text("${settings.timerSeconds}с", color = ProAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onCycleRatio)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            Text(settings.aspectRatio.label, color = ProOnSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        IconButton(onClick = onCycleMetering, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Default.CenterFocusWeak, contentDescription = "Замер", tint = ProOnSurface)
        }
        IconButton(onClick = onOpenTone, modifier = Modifier.size(36.dp)) {
            Icon(
                Icons.Default.ColorLens,
                contentDescription = "Тон",
                tint = if (settings.colorTone != ColorTonePreset.ORIGINAL) ProAmber else ProOnSurface
            )
        }
        IconButton(onClick = onToggleGrid, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = if (settings.gridEnabled) Icons.Default.GridOn else Icons.Default.GridOff,
                contentDescription = "Сетка",
                tint = if (settings.gridEnabled) ProAmber else ProOnSurface
            )
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = ProOnSurface, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun LensSelectorRow(
    settings: CameraSettings,
    capabilities: CameraCapabilities,
    pillBg: Color,
    onFocusClick: () -> Unit,
    onSelectZoom: (Float) -> Unit,
    onToggleQuickTools: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(pillBg)
                .clickable(onClick = onFocusClick)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (settings.isManualFocus) "MF" else "AF",
                color = if (settings.isManualFocus) ProAmber else ProOnSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(ProAmber)
            )
        }

        val lenses = remember(capabilities.minZoomRatio, capabilities.maxZoomRatio) {
            buildList {
                val minZ = capabilities.minZoomRatio
                val maxZ = capabilities.maxZoomRatio
                if (minZ < 0.92f) add(LensOption("UW", minZ))
                add(LensOption("W", 1.0f))
                if (maxZ >= 2.8f) add(LensOption("T", 3.0f))
                if (maxZ >= 5.0f) add(LensOption("ST", if (maxZ >= 10f) 10.0f else 5.0f))
            }
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(pillBg)
                .padding(horizontal = 4.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val activeLens = lenses.minByOrNull { abs(it.zoom - settings.zoomRatio) }
            lenses.forEach { lens ->
                val isSelected = activeLens?.label == lens.label
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) ProAmber else Color.Transparent)
                        .clickable { onSelectZoom(lens.zoom) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = lens.label,
                        color = if (isSelected) Color.Black else ProOnSurface,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(pillBg)
                .clickable(onClick = onToggleQuickTools),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Apps,
                contentDescription = "Инструменты",
                tint = ProOnSurface,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun ShutterRow(
    lastThumbBitmap: Bitmap?,
    isCapturing: Boolean,
    pillBg: Color,
    onOpenGallery: () -> Unit,
    onCapture: () -> Unit,
    onSwitchCamera: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 34.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(pillBg)
                .clickable(onClick = onOpenGallery),
            contentAlignment = Alignment.Center
        ) {
            if (lastThumbBitmap != null) {
                Image(
                    bitmap = lastThumbBitmap.asImageBitmap(),
                    contentDescription = "Галерея",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Default.PhotoLibrary, contentDescription = "Галерея", tint = ProOnSurface, modifier = Modifier.size(21.dp))
            }
        }

        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .border(3.5.dp, Color.White, CircleShape)
                .padding(6.dp)
                .clip(CircleShape)
                .background(
                    if (isCapturing) {
                        Brush.radialGradient(listOf(ProAmber, ProAmber.copy(alpha = 0.7f)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xCC26262C), Color(0xCC0A0A0D)))
                    }
                )
                .border(0.75.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                .clickable(enabled = !isCapturing, onClick = onCapture)
        )

        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(pillBg)
                .clickable(onClick = onSwitchCamera),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Cameraswitch, contentDescription = "Переключить камеру", tint = ProOnSurface, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
fun HiddenUiShutterOverlay(
    isCapturing: Boolean,
    onCapture: () -> Unit,
    onRestoreUi: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .border(3.dp, Color.White.copy(alpha = 0.88f), CircleShape)
                .padding(6.dp)
                .clip(CircleShape)
                .background(
                    if (isCapturing) ProAmber.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.32f)
                )
                .clickable(enabled = !isCapturing, onClick = onCapture)
        )

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(onClick = onRestoreUi)
                .padding(horizontal = 22.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.65f))
            )
        }
    }
}
