package com.kduni4ev.camerapreset.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kduni4ev.camerapreset.data.CameraCapabilities
import com.kduni4ev.camerapreset.data.CameraSettings
import com.kduni4ev.camerapreset.data.ColorTonePreset
import com.kduni4ev.camerapreset.data.LiveCameraTelemetry
import com.kduni4ev.camerapreset.data.ProUiStyle
import com.kduni4ev.camerapreset.data.WhiteBalanceMode
import com.kduni4ev.camerapreset.ui.theme.ProAmber
import com.kduni4ev.camerapreset.ui.theme.ProOnSurface
import com.kduni4ev.camerapreset.ui.theme.ProOnSurfaceMuted
import com.kduni4ev.camerapreset.ui.theme.ProSurfaceVariant
import com.kduni4ev.camerapreset.viewmodel.ProControlTab
import java.util.Locale
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun ProControlsPanel(
    settings: CameraSettings,
    capabilities: CameraCapabilities,
    telemetry: LiveCameraTelemetry,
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
    onSetColorTone: (ColorTonePreset) -> Unit,
    onHapticTick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSamsungProOverlay = settings.uiStyle == ProUiStyle.SAMSUNG_PRO
    val capsuleBg = if (isSamsungProOverlay) {
        Color.Black.copy(alpha = 0.45f)
    } else {
        Color(0xFF28282C)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Samsung-style horizontal tick-mark dial ruler directly above the Pro pill
        AnimatedVisibility(
            visible = selectedTab != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            if (selectedTab != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    when (selectedTab) {
                        ProControlTab.SHUTTER -> ShutterDialContent(
                            settings = settings,
                            capabilities = capabilities,
                            liveShutterNs = telemetry.measuredShutterNs,
                            onAuto = onSetAutoExposure,
                            onChange = onSetShutter,
                            onHapticTick = onHapticTick
                        )
                        ProControlTab.ISO -> IsoDialContent(
                            settings = settings,
                            capabilities = capabilities,
                            liveIso = telemetry.measuredIso,
                            onAuto = onSetAutoExposure,
                            onChange = onSetIso,
                            onHapticTick = onHapticTick
                        )
                        ProControlTab.EV -> EvDialContent(
                            settings = settings,
                            capabilities = capabilities,
                            onChange = onSetEv,
                            onHapticTick = onHapticTick
                        )
                        ProControlTab.FOCUS -> FocusDialContent(
                            settings = settings,
                            capabilities = capabilities,
                            onAuto = onSetAutoFocus,
                            onChange = onSetManualFocus,
                            onHapticTick = onHapticTick
                        )
                        ProControlTab.WB -> WhiteBalanceDialContent(
                            settings = settings,
                            onSelectMode = onSetWbMode,
                            onChangeKelvin = onSetWbKelvin,
                            onHapticTick = onHapticTick
                        )
                        ProControlTab.TONE -> ColorToneContent(
                            settings = settings,
                            onSelectTone = onSetColorTone
                        )
                    }
                }
            }
        }

        // Main Pro Capsule Pill — adapts cleanly between Expert RAW and Samsung ПРО layouts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(capsuleBg)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (isSamsungProOverlay) {
                // Samsung ПРО style: ISO 100 A | 1/50s A | ±0.0 | AF | WB 3800K A
                CapsuleParamItem(
                    prefix = "ISO",
                    value = settings.formatIso(telemetry.measuredIso),
                    isAuto = !settings.isManualExposure,
                    isSelected = selectedTab == ProControlTab.ISO,
                    isManual = settings.isManualExposure,
                    onClick = { onSelectTab(ProControlTab.ISO) }
                )
                CapsuleParamItem(
                    prefix = "",
                    value = settings.formatShutter(telemetry.measuredShutterNs),
                    isAuto = !settings.isManualExposure,
                    isSelected = selectedTab == ProControlTab.SHUTTER,
                    isManual = settings.isManualExposure,
                    onClick = { onSelectTab(ProControlTab.SHUTTER) }
                )
                val evMod = !settings.isManualExposure && settings.formatEv() != "0.0"
                CapsuleParamItem(
                    prefix = "±",
                    value = settings.formatEv().removePrefix("+"),
                    isAuto = false,
                    isSelected = selectedTab == ProControlTab.EV,
                    isManual = evMod,
                    onClick = { onSelectTab(ProControlTab.EV) }
                )
                CapsuleParamItem(
                    prefix = "",
                    value = if (settings.isManualFocus) "MF" else "AF",
                    isAuto = false,
                    isSelected = selectedTab == ProControlTab.FOCUS,
                    isManual = settings.isManualFocus,
                    onClick = { onSelectTab(ProControlTab.FOCUS) }
                )
                CapsuleParamItem(
                    prefix = "WB",
                    value = settings.formatWhiteBalance(),
                    isAuto = settings.whiteBalanceMode == WhiteBalanceMode.AUTO,
                    isSelected = selectedTab == ProControlTab.WB,
                    isManual = settings.whiteBalanceMode != WhiteBalanceMode.AUTO,
                    onClick = { onSelectTab(ProControlTab.WB) }
                )
            } else {
                // Samsung Expert RAW style: F 1.7 | S 1/100 A | ISO 200 A | EV 0.0 | WB 3900K A
                val apertureText = telemetry.aperture?.let {
                    String.format(Locale.US, "F %.1f", it)
                } ?: "F 1.7"
                Text(
                    text = apertureText,
                    color = ProOnSurfaceMuted.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
                CapsuleParamItem(
                    prefix = "S",
                    value = settings.formatShutter(telemetry.measuredShutterNs),
                    isAuto = !settings.isManualExposure,
                    isSelected = selectedTab == ProControlTab.SHUTTER,
                    isManual = settings.isManualExposure,
                    onClick = { onSelectTab(ProControlTab.SHUTTER) }
                )
                CapsuleParamItem(
                    prefix = "ISO",
                    value = settings.formatIso(telemetry.measuredIso),
                    isAuto = !settings.isManualExposure,
                    isSelected = selectedTab == ProControlTab.ISO,
                    isManual = settings.isManualExposure,
                    onClick = { onSelectTab(ProControlTab.ISO) }
                )
                val evMod = !settings.isManualExposure && settings.formatEv() != "0.0"
                CapsuleParamItem(
                    prefix = "EV",
                    value = settings.formatEv(),
                    isAuto = false,
                    isSelected = selectedTab == ProControlTab.EV,
                    isManual = evMod,
                    onClick = { onSelectTab(ProControlTab.EV) }
                )
                CapsuleParamItem(
                    prefix = "WB",
                    value = settings.formatWhiteBalance(),
                    isAuto = settings.whiteBalanceMode == WhiteBalanceMode.AUTO,
                    isSelected = selectedTab == ProControlTab.WB,
                    isManual = settings.whiteBalanceMode != WhiteBalanceMode.AUTO,
                    onClick = { onSelectTab(ProControlTab.WB) }
                )
            }
        }
    }
}

@Composable
private fun CapsuleParamItem(
    prefix: String,
    value: String,
    isAuto: Boolean,
    isSelected: Boolean,
    isManual: Boolean,
    onClick: () -> Unit
) {
    val activeColor = if (isSelected || isManual) ProAmber else ProOnSurface
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) ProAmber.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (prefix.isNotEmpty()) {
            Text(
                text = prefix,
                color = if (isSelected || isManual) ProAmber else ProOnSurfaceMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Spacer(Modifier.width(2.dp))
        }
        Text(
            text = value,
            color = activeColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
        if (isAuto) {
            Spacer(Modifier.width(2.dp))
            Text(
                text = "A",
                color = ProOnSurfaceMuted,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Authentic Samsung Pro / Expert RAW horizontal tick-mark dial ruler.
 */
@Composable
private fun SamsungTickDial(
    valueFraction: Float,
    displayLabel: String,
    isAuto: Boolean,
    showAutoButton: Boolean,
    onAutoClick: () -> Unit,
    onFractionChange: (Float) -> Unit,
    onHapticTick: () -> Unit,
    leftLabel: String = "",
    rightLabel: String = ""
) {
    val latestFraction by rememberUpdatedState(valueFraction.coerceIn(0f, 1f))
    val latestOnChange by rememberUpdatedState(onFractionChange)
    var lastTickBucket by remember { mutableFloatStateOf((valueFraction * 40f).roundToInt().toFloat()) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = displayLabel,
            color = if (isAuto) ProOnSurface else ProAmber,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showAutoButton) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isAuto) ProAmber else Color.White.copy(alpha = 0.12f))
                        .clickable(onClick = onAutoClick),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "A",
                        color = if (isAuto) Color.Black else ProOnSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(10.dp))
            }

            if (leftLabel.isNotEmpty()) {
                Text(leftLabel, color = ProOnSurfaceMuted, fontSize = 11.sp, modifier = Modifier.padding(end = 6.dp))
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            val delta = -dragAmount / (size.width.toFloat().coerceAtLeast(1f) * 1.15f)
                            val next = (latestFraction + delta).coerceIn(0f, 1f)
                            val bucket = (next * 40f).roundToInt().toFloat()
                            if (bucket != lastTickBucket) {
                                lastTickBucket = bucket
                                onHapticTick()
                            }
                            latestOnChange(next)
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val centerX = w / 2f
                val totalTicks = 40
                val tickSpacing = w / 26f
                val offsetIndex = latestFraction * totalTicks

                for (i in 0..totalTicks) {
                    val x = centerX + (i - offsetIndex) * tickSpacing
                    if (x < 0f || x > w) continue
                    val isMajor = i % 5 == 0
                    val tickHeight = if (isMajor) h * 0.56f else h * 0.30f
                    val distRatio = (1f - (kotlin.math.abs(x - centerX) / (w * 0.52f))).coerceIn(0.15f, 1f)
                    drawLine(
                        color = Color.White.copy(alpha = (if (isMajor) 0.9f else 0.45f) * distRatio),
                        start = Offset(x, h - tickHeight),
                        end = Offset(x, h),
                        strokeWidth = if (isMajor) 1.6.dp.toPx() else 1.dp.toPx()
                    )
                }

                // Fixed center yellow needle
                drawLine(
                    color = ProAmber,
                    start = Offset(centerX, h * 0.14f),
                    end = Offset(centerX, h),
                    strokeWidth = 2.2.dp.toPx()
                )
            }

            if (rightLabel.isNotEmpty()) {
                Text(rightLabel, color = ProOnSurfaceMuted, fontSize = 11.sp, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
private fun IsoDialContent(
    settings: CameraSettings,
    capabilities: CameraCapabilities,
    liveIso: Int?,
    onAuto: () -> Unit,
    onChange: (Int) -> Unit,
    onHapticTick: () -> Unit
) {
    if (!capabilities.supportsManualSensor) {
        Text("Ручной ISO не поддерживается камерой. Используйте EV.", color = ProOnSurfaceMuted, fontSize = 12.sp)
        return
    }
    val minIso = capabilities.isoRange.first.coerceAtLeast(1)
    val maxIso = capabilities.isoRange.last.coerceAtLeast(minIso + 1)
    val logMin = ln(minIso.toFloat())
    val logMax = ln(maxIso.toFloat())
    val fraction = ((ln(settings.iso.coerceIn(minIso, maxIso).toFloat()) - logMin) / (logMax - logMin)).coerceIn(0f, 1f)

    SamsungTickDial(
        valueFraction = fraction,
        displayLabel = "ISO ${settings.formatIso(liveIso)}" + if (!settings.isManualExposure) " (Авто)" else "",
        isAuto = !settings.isManualExposure,
        showAutoButton = true,
        onAutoClick = onAuto,
        onFractionChange = { f ->
            val raw = exp(logMin + f * (logMax - logMin)).roundToInt()
            val stepped = ((raw + 25) / 50) * 50
            onChange(stepped.coerceIn(minIso, maxIso))
        },
        onHapticTick = onHapticTick
    )
}

@Composable
private fun ShutterDialContent(
    settings: CameraSettings,
    capabilities: CameraCapabilities,
    liveShutterNs: Long?,
    onAuto: () -> Unit,
    onChange: (Long) -> Unit,
    onHapticTick: () -> Unit
) {
    if (!capabilities.supportsManualSensor) {
        Text("Ручная выдержка не поддерживается камерой. Используйте EV.", color = ProOnSurfaceMuted, fontSize = 12.sp)
        return
    }
    val minNs = capabilities.shutterSpeedRangeNs.first.coerceAtLeast(10_000L)
    val maxNs = capabilities.shutterSpeedRangeNs.last.coerceAtLeast(minNs + 10_000L)
    val logMin = ln(minNs.toDouble())
    val logMax = ln(maxNs.toDouble())
    val fraction = ((ln(settings.shutterSpeedNs.coerceIn(minNs, maxNs).toDouble()) - logMin) / (logMax - logMin)).toFloat().coerceIn(0f, 1f)

    SamsungTickDial(
        valueFraction = fraction,
        displayLabel = "S ${settings.formatShutter(liveShutterNs)}" + if (!settings.isManualExposure) " (Авто)" else "",
        isAuto = !settings.isManualExposure,
        showAutoButton = true,
        onAutoClick = onAuto,
        onFractionChange = { f ->
            val ns = exp(logMin + f * (logMax - logMin)).roundToLong()
            onChange(ns.coerceIn(minNs, maxNs))
        },
        onHapticTick = onHapticTick
    )
}

@Composable
private fun EvDialContent(
    settings: CameraSettings,
    capabilities: CameraCapabilities,
    onChange: (Float) -> Unit,
    onHapticTick: () -> Unit
) {
    val minEv = capabilities.minEvStops
    val maxEv = capabilities.maxEvStops.coerceAtLeast(minEv + 0.5f)
    val fraction = ((settings.exposureCompensationStops - minEv) / (maxEv - minEv)).coerceIn(0f, 1f)

    SamsungTickDial(
        valueFraction = fraction,
        displayLabel = "EV ${settings.formatEv()}",
        isAuto = !settings.isManualExposure && settings.formatEv() == "0.0",
        showAutoButton = true,
        onAutoClick = { onChange(0f) },
        onFractionChange = { f ->
            val raw = minEv + f * (maxEv - minEv)
            val snapped = (raw / capabilities.evStep).roundToInt() * capabilities.evStep
            onChange(snapped.coerceIn(minEv, maxEv))
        },
        onHapticTick = onHapticTick
    )
}

@Composable
private fun FocusDialContent(
    settings: CameraSettings,
    capabilities: CameraCapabilities,
    onAuto: () -> Unit,
    onChange: (Float) -> Unit,
    onHapticTick: () -> Unit
) {
    if (!capabilities.supportsManualFocus) {
        Text("Ручной фокус не поддерживается на этом объективе.", color = ProOnSurfaceMuted, fontSize = 12.sp)
        return
    }
    SamsungTickDial(
        valueFraction = settings.focusNormalized,
        displayLabel = if (settings.isManualFocus) "MF ${settings.formatFocus()}" else "AF (Автофокус)",
        isAuto = !settings.isManualFocus,
        showAutoButton = true,
        onAutoClick = onAuto,
        onFractionChange = onChange,
        onHapticTick = onHapticTick,
        leftLabel = "∞",
        rightLabel = "Макро"
    )
}

@Composable
private fun WhiteBalanceDialContent(
    settings: CameraSettings,
    onSelectMode: (WhiteBalanceMode) -> Unit,
    onChangeKelvin: (Int) -> Unit,
    onHapticTick: () -> Unit
) {
    Column {
        val fraction = ((settings.whiteBalanceKelvin - 2300f) / (9000f - 2300f)).coerceIn(0f, 1f)
        SamsungTickDial(
            valueFraction = fraction,
            displayLabel = "WB ${settings.formatWhiteBalance()}" + if (settings.whiteBalanceMode == WhiteBalanceMode.AUTO) " (Авто)" else "",
            isAuto = settings.whiteBalanceMode == WhiteBalanceMode.AUTO,
            showAutoButton = true,
            onAutoClick = { onSelectMode(WhiteBalanceMode.AUTO) },
            onFractionChange = { f ->
                val raw = 2300f + f * (9000f - 2300f)
                val stepped = ((raw + 50f) / 100f).toInt() * 100
                onChangeKelvin(stepped.coerceIn(2300, 9000))
            },
            onHapticTick = onHapticTick,
            leftLabel = "2300K",
            rightLabel = "9000K"
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WhiteBalanceMode.entries.filter { it != WhiteBalanceMode.MANUAL_KELVIN }.forEach { mode ->
                val selected = settings.whiteBalanceMode == mode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) ProAmber else ProSurfaceVariant)
                        .clickable { onSelectMode(mode) }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = mode.label,
                        color = if (selected) Color.Black else ProOnSurface,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorToneContent(
    settings: CameraSettings,
    onSelectTone: (ColorTonePreset) -> Unit
) {
    Column {
        Text(
            text = "Цветовой тон / Фильтр: ${settings.colorTone.label}",
            color = ProOnSurface,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ColorTonePreset.entries.forEach { tone ->
                val selected = settings.colorTone == tone
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) ProAmber else ProSurfaceVariant)
                        .clickable { onSelectTone(tone) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = tone.label,
                        color = if (selected) Color.Black else ProOnSurface,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
