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
import androidx.compose.foundation.layout.width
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
import com.kduni4ev.camerapreset.data.LiveCameraTelemetry
import com.kduni4ev.camerapreset.data.WhiteBalanceMode
import com.kduni4ev.camerapreset.ui.theme.ProAmber
import com.kduni4ev.camerapreset.ui.theme.ProCapsule
import com.kduni4ev.camerapreset.ui.theme.ProOnSurface
import com.kduni4ev.camerapreset.ui.theme.ProOnSurfaceMuted
import com.kduni4ev.camerapreset.ui.theme.ProSurface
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
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Expandable slider drawer above the Pro capsule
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
                        .clip(RoundedCornerShape(20.dp))
                        .background(ProSurface.copy(alpha = 0.92f))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    when (selectedTab) {
                        ProControlTab.SHUTTER -> ShutterControlContent(
                            settings = settings,
                            capabilities = capabilities,
                            liveShutterNs = telemetry.measuredShutterNs,
                            onAuto = onSetAutoExposure,
                            onChange = onSetShutter
                        )
                        ProControlTab.ISO -> IsoControlContent(
                            settings = settings,
                            capabilities = capabilities,
                            liveIso = telemetry.measuredIso,
                            onAuto = onSetAutoExposure,
                            onChange = onSetIso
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
                    }
                }
            }
        }

        // Samsung Expert RAW / One UI Pro floating capsule:
        // F 1.7 | S 1/100 A | ISO 200 A | EV 0.0 | WB 3900K A
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(ProCapsule)
                .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Read-only aperture readout (e.g. F 1.7)
            val apertureText = telemetry.aperture?.let {
                String.format(Locale.US, "F %.1f", it)
            } ?: "F 1.8"
            Text(
                text = apertureText,
                color = ProOnSurfaceMuted.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )

            // S (Shutter)
            CapsuleParamItem(
                prefix = "S",
                value = settings.formatShutter(telemetry.measuredShutterNs),
                isAuto = !settings.isManualExposure,
                isSelected = selectedTab == ProControlTab.SHUTTER,
                isManual = settings.isManualExposure,
                onClick = { onSelectTab(ProControlTab.SHUTTER) }
            )

            // ISO
            CapsuleParamItem(
                prefix = "ISO",
                value = settings.formatIso(telemetry.measuredIso),
                isAuto = !settings.isManualExposure,
                isSelected = selectedTab == ProControlTab.ISO,
                isManual = settings.isManualExposure,
                onClick = { onSelectTab(ProControlTab.ISO) }
            )

            // EV
            val evModified = !settings.isManualExposure && settings.formatEv() != "0.0"
            CapsuleParamItem(
                prefix = "EV",
                value = settings.formatEv(),
                isAuto = false,
                isSelected = selectedTab == ProControlTab.EV,
                isManual = evModified,
                onClick = { onSelectTab(ProControlTab.EV) }
            )

            // WB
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

@Composable
private fun CapsuleParamItem(
    prefix: String,
    value: String,
    isAuto: Boolean,
    isSelected: Boolean,
    isManual: Boolean,
    onClick: () -> Unit
) {
    val highlightColor = when {
        isSelected -> ProAmber
        isManual -> ProAmber
        else -> ProOnSurface
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) ProAmber.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = prefix,
            color = if (isSelected || isManual) ProAmber else ProOnSurfaceMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = value,
            color = highlightColor,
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

@Composable
private fun IsoControlContent(
    settings: CameraSettings,
    capabilities: CameraCapabilities,
    liveIso: Int?,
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
                text = "ISO: ${settings.formatIso(liveIso)}",
                color = ProOnSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            MiniActionChip(
                text = "AUTO",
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

        val quickValues = listOf(50, 100, 200, 400, 800, 1600, 3200).filter { it in minIso..maxIso }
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
    liveShutterNs: Long?,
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
                text = "Выдержка (S): ${settings.formatShutter(liveShutterNs)}",
                color = ProOnSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            MiniActionChip(
                text = "AUTO",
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
            "1/4000" to 250_000L,
            "1/1000" to 1_000_000L,
            "1/250" to 4_000_000L,
            "1/100" to 10_000_000L,
            "1/30" to 33_333_333L,
            "1/8" to 125_000_000L,
            "1.0s" to 1_000_000_000L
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
                text = "Экспозиция (EV): ${settings.formatEv()}",
                color = ProOnSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            MiniActionChip(
                text = "0.0",
                selected = !settings.isManualExposure && settings.formatEv() == "0.0",
                onClick = { onChange(0f) }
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
                fontWeight = FontWeight.SemiBold
            )
            MiniActionChip(
                text = "AF",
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
            Text("∞", color = ProOnSurfaceMuted, fontSize = 15.sp, modifier = Modifier.padding(end = 6.dp))
            Slider(
                value = settings.focusNormalized,
                onValueChange = onChange,
                valueRange = 0f..1f,
                colors = proSliderColors(),
                modifier = Modifier.weight(1f)
            )
            Text("Макро", color = ProOnSurfaceMuted, fontSize = 11.sp, modifier = Modifier.padding(start = 6.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MiniActionChip(
                text = "∞ Даль",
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
            text = "Баланс белого (WB): ${settings.formatWhiteBalance()}",
            color = ProOnSurface,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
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
private fun MiniActionChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) ProAmber else ProSurfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = if (selected) Color.Black else ProOnSurface,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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
