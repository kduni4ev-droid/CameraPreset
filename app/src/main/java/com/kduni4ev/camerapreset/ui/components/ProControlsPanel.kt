package com.kduni4ev.camerapreset.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kduni4ev.camerapreset.data.CameraCapabilities
import com.kduni4ev.camerapreset.data.CameraSettings
import com.kduni4ev.camerapreset.data.WhiteBalanceMode
import com.kduni4ev.camerapreset.ui.theme.ProAmber
import com.kduni4ev.camerapreset.ui.theme.ProOnSurface
import com.kduni4ev.camerapreset.ui.theme.ProOnSurfaceMuted
import com.kduni4ev.camerapreset.ui.theme.ProSurface
import com.kduni4ev.camerapreset.ui.theme.ProSurfaceVariant
import com.kduni4ev.camerapreset.viewmodel.ProControlTab
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun ProControlsPanel(
    settings: CameraSettings,
    capabilities: CameraCapabilities,
    selectedTab: ProControlTab?,
    onSelectTab: (ProControlTab) -> Unit,
    onSetAutoExposure: () -> Unit,
    onSetIso: (Int) -> Unit,
    onSetShutter: (Long) -> Unit,
    onSetEv: (Float) -> Unit,
    onSetAutoFocus: () -> Unit,
    onSetManualFocus: (Float) -> Unit,
    onSetWbMode: (WhiteBalanceMode) -> Unit,
    onSetWbKelvin: (Int) -> Unit,
    onSetZoom: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Expandable slider area for active Pro tab
        AnimatedVisibility(
            visible = selectedTab != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            if (selectedTab != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ProSurface.copy(alpha = 0.90f))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    when (selectedTab) {
                        ProControlTab.ISO -> IsoControlContent(
                            settings = settings,
                            capabilities = capabilities,
                            onAuto = onSetAutoExposure,
                            onChange = onSetIso
                        )
                        ProControlTab.SHUTTER -> ShutterControlContent(
                            settings = settings,
                            capabilities = capabilities,
                            onAuto = onSetAutoExposure,
                            onChange = onSetShutter
                        )
                        ProControlTab.EV -> EvControlContent(
                            settings = settings,
                            capabilities = capabilities,
                            onChange = onSetEv
                        )
                        ProControlTab.FOCUS -> FocusControlContent(
                            settings = settings,
                            capabilities = capabilities,
                            onAuto = onSetAutoFocus,
                            onChange = onSetManualFocus
                        )
                        ProControlTab.WB -> WhiteBalanceControlContent(
                            settings = settings,
                            onSelectMode = onSetWbMode,
                            onChangeKelvin = onSetWbKelvin
                        )
                        ProControlTab.ZOOM -> ZoomControlContent(
                            settings = settings,
                            capabilities = capabilities,
                            onChange = onSetZoom
                        )
                    }
                }
            }
        }

        // Row of 6 Pro parameter tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ProControlTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val isManuallyActive = when (tab) {
                    ProControlTab.ISO, ProControlTab.SHUTTER -> settings.isManualExposure
                    ProControlTab.EV -> !settings.isManualExposure && settings.formatEv() != "0.0"
                    ProControlTab.FOCUS -> settings.isManualFocus
                    ProControlTab.WB -> settings.whiteBalanceMode != WhiteBalanceMode.AUTO
                    ProControlTab.ZOOM -> settings.zoomRatio > 1.05f
                }
                val valueText = when (tab) {
                    ProControlTab.ISO -> settings.formatIso()
                    ProControlTab.SHUTTER -> settings.formatShutter()
                    ProControlTab.EV -> settings.formatEv()
                    ProControlTab.FOCUS -> settings.formatFocus()
                    ProControlTab.WB -> settings.formatWhiteBalance()
                    ProControlTab.ZOOM -> settings.formatZoom()
                }

                ProTabButton(
                    title = tab.label,
                    value = valueText,
                    isSelected = isSelected,
                    isActive = isManuallyActive,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ProTabButton(
    title: String,
    value: String,
    isSelected: Boolean,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isSelected -> ProAmber.copy(alpha = 0.22f)
        else -> ProSurface.copy(alpha = 0.78f)
    }
    val borderColor = when {
        isSelected -> ProAmber
        isActive -> ProAmber.copy(alpha = 0.45f)
        else -> Color.White.copy(alpha = 0.10f)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isSelected || isActive) ProAmber else ProOnSurfaceMuted,
            maxLines = 1
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = ProOnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun IsoControlContent(
    settings: CameraSettings,
    capabilities: CameraCapabilities,
    onAuto: () -> Unit,
    onChange: (Int) -> Unit
) {
    val minIso = capabilities.isoRange.first.coerceAtLeast(1)
    val maxIso = capabilities.isoRange.last.coerceAtLeast(minIso + 1)

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Светочувствительность ISO: ${settings.formatIso()}",
                color = ProOnSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            MiniActionChip(
                text = "Авто",
                selected = !settings.isManualExposure,
                onClick = onAuto
            )
        }

        if (!capabilities.supportsManualSensor) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Эта камера не поддерживает ручной ISO. Используйте EV.",
                color = ProOnSurfaceMuted,
                fontSize = 12.sp
            )
            return
        }

        // Logarithmic slider for ISO
        val logMin = ln(minIso.toFloat())
        val logMax = ln(maxIso.toFloat())
        val currentLog = ln(settings.iso.coerceIn(minIso, maxIso).toFloat())
        val sliderPos = ((currentLog - logMin) / (logMax - logMin)).coerceIn(0f, 1f)

        Slider(
            value = sliderPos,
            onValueChange = { fraction ->
                val rawIso = exp(logMin + fraction * (logMax - logMin)).roundToInt()
                val stepped = ((rawIso + 25) / 50) * 50
                onChange(stepped.coerceIn(minIso, maxIso))
            },
            colors = proSliderColors()
        )

        val quickValues = listOf(100, 200, 400, 800, 1600, 3200).filter { it in minIso..maxIso }
        if (quickValues.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickValues.forEach { iso ->
                    MiniActionChip(
                        text = "$iso",
                        selected = settings.isManualExposure && settings.iso == iso,
                        onClick = { onChange(iso) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ShutterControlContent(
    settings: CameraSettings,
    capabilities: CameraCapabilities,
    onAuto: () -> Unit,
    onChange: (Long) -> Unit
) {
    val minNs = capabilities.shutterSpeedRangeNs.first.coerceAtLeast(10_000L)
    val maxNs = capabilities.shutterSpeedRangeNs.last.coerceAtLeast(minNs + 10_000L)

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Выдержка: ${settings.formatShutter()}",
                color = ProOnSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            MiniActionChip(
                text = "Авто",
                selected = !settings.isManualExposure,
                onClick = onAuto
            )
        }

        if (!capabilities.supportsManualSensor) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Эта камера не поддерживает ручную выдержку. Используйте EV.",
                color = ProOnSurfaceMuted,
                fontSize = 12.sp
            )
            return
        }

        val logMin = ln(minNs.toDouble())
        val logMax = ln(maxNs.toDouble())
        val currentLog = ln(settings.shutterSpeedNs.coerceIn(minNs, maxNs).toDouble())
        val sliderPos = ((currentLog - logMin) / (logMax - logMin)).toFloat().coerceIn(0f, 1f)

        Slider(
            value = sliderPos,
            onValueChange = { fraction ->
                val ns = exp(logMin + fraction * (logMax - logMin)).roundToLong()
                onChange(ns.coerceIn(minNs, maxNs))
            },
            colors = proSliderColors()
        )

        val quickShutters = listOf(
            "1/2000" to 500_000L,
            "1/500" to 2_000_000L,
            "1/125" to 8_000_000L,
            "1/30" to 33_333_333L,
            "1/8" to 125_000_000L,
            "1с" to 1_000_000_000L
        ).filter { it.second in minNs..maxNs }

        if (quickShutters.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickShutters.forEach { (label, ns) ->
                    MiniActionChip(
                        text = label,
                        selected = settings.isManualExposure && settings.formatShutter() == label,
                        onClick = { onChange(ns) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EvControlContent(
    settings: CameraSettings,
    capabilities: CameraCapabilities,
    onChange: (Float) -> Unit
) {
    val minEv = capabilities.minEvStops
    val maxEv = capabilities.maxEvStops.coerceAtLeast(minEv + 0.5f)

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Экспокоррекция (EV): ${settings.formatEv()}",
                color = ProOnSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            MiniActionChip(
                text = "0.0",
                selected = !settings.isManualExposure && settings.formatEv() == "0.0",
                onClick = { onChange(0f) }
            )
        }

        if (settings.isManualExposure) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "При изменении EV экспозиция переключится в Авто-режим.",
                color = ProOnSurfaceMuted,
                fontSize = 11.sp
            )
        }

        Slider(
            value = settings.exposureCompensationStops.coerceIn(minEv, maxEv),
            onValueChange = { value ->
                val snapped = (value / capabilities.evStep).roundToInt() * capabilities.evStep
                onChange(snapped.coerceIn(minEv, maxEv))
            },
            valueRange = minEv..maxEv,
            colors = proSliderColors()
        )
    }
}

@Composable
private fun FocusControlContent(
    settings: CameraSettings,
    capabilities: CameraCapabilities,
    onAuto: () -> Unit,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Фокус: ${settings.formatFocus()}",
                color = ProOnSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            MiniActionChip(
                text = "Авто (AF)",
                selected = !settings.isManualFocus,
                onClick = onAuto
            )
        }

        if (!capabilities.supportsManualFocus) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Ручной фокус не поддерживается на этом объективе.",
                color = ProOnSurfaceMuted,
                fontSize = 12.sp
            )
            return
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("∞", color = ProOnSurfaceMuted, fontSize = 14.sp, modifier = Modifier.padding(end = 6.dp))
            Slider(
                value = settings.focusNormalized,
                onValueChange = onChange,
                valueRange = 0f..1f,
                colors = proSliderColors(),
                modifier = Modifier.weight(1f)
            )
            Text("Макро", color = ProOnSurfaceMuted, fontSize = 11.sp, modifier = Modifier.padding(start = 6.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MiniActionChip(
                text = "Бесконечность ∞",
                selected = settings.isManualFocus && settings.focusNormalized <= 0.03f,
                onClick = { onChange(0f) }
            )
            MiniActionChip(
                text = "Средний",
                selected = settings.isManualFocus && settings.focusNormalized in 0.45f..0.55f,
                onClick = { onChange(0.5f) }
            )
            MiniActionChip(
                text = "Макро",
                selected = settings.isManualFocus && settings.focusNormalized >= 0.90f,
                onClick = { onChange(0.95f) }
            )
        }
    }
}

@Composable
private fun WhiteBalanceControlContent(
    settings: CameraSettings,
    onSelectMode: (WhiteBalanceMode) -> Unit,
    onChangeKelvin: (Int) -> Unit
) {
    Column {
        Text(
            text = "Баланс белого: ${settings.formatWhiteBalance()}",
            color = ProOnSurface,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WhiteBalanceMode.entries.forEach { mode ->
                MiniActionChip(
                    text = mode.label,
                    selected = settings.whiteBalanceMode == mode,
                    onClick = { onSelectMode(mode) }
                )
            }
        }

        if (settings.whiteBalanceMode == WhiteBalanceMode.MANUAL_KELVIN) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("2300K", color = ProOnSurfaceMuted, fontSize = 11.sp)
                Slider(
                    value = settings.whiteBalanceKelvin.toFloat(),
                    onValueChange = { k ->
                        val stepped = ((k + 50f) / 100f).toInt() * 100
                        onChangeKelvin(stepped.coerceIn(2300, 9000))
                    },
                    valueRange = 2300f..9000f,
                    colors = proSliderColors(),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                )
                Text("9000K", color = ProOnSurfaceMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ZoomControlContent(
    settings: CameraSettings,
    capabilities: CameraCapabilities,
    onChange: (Float) -> Unit
) {
    val minZ = capabilities.minZoomRatio
    val maxZ = capabilities.maxZoomRatio.coerceAtLeast(minZ + 0.5f)

    Column {
        Text(
            text = "Приближение: ${settings.formatZoom()}",
            color = ProOnSurface,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
        Slider(
            value = settings.zoomRatio.coerceIn(minZ, maxZ),
            onValueChange = onChange,
            valueRange = minZ..maxZ,
            colors = proSliderColors()
        )
        val quickZooms = listOf(1.0f, 2.0f, 3.0f, 5.0f).filter { it in minZ..maxZ }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            quickZooms.forEach { z ->
                MiniActionChip(
                    text = "${z.toInt()}x",
                    selected = kotlin.math.abs(settings.zoomRatio - z) < 0.08f,
                    onClick = { onChange(z) }
                )
            }
        }
    }
}

@Composable
private fun MiniActionChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) ProAmber else ProSurfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = if (selected) Color.Black else ProOnSurface,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun proSliderColors() = SliderDefaults.colors(
    thumbColor = ProAmber,
    activeTrackColor = ProAmber,
    inactiveTrackColor = Color.White.copy(alpha = 0.22f)
)
