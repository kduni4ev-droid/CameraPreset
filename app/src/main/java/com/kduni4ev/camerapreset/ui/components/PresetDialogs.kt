package com.kduni4ev.camerapreset.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kduni4ev.camerapreset.data.AspectRatioOption
import com.kduni4ev.camerapreset.data.CameraCapabilities
import com.kduni4ev.camerapreset.data.CameraPreset
import com.kduni4ev.camerapreset.data.CameraSettings
import com.kduni4ev.camerapreset.data.ColorTonePreset
import com.kduni4ev.camerapreset.data.FlashMode
import com.kduni4ev.camerapreset.data.MeteringMode
import com.kduni4ev.camerapreset.data.WhiteBalanceMode
import com.kduni4ev.camerapreset.ui.theme.ProAmber
import com.kduni4ev.camerapreset.ui.theme.ProDanger
import com.kduni4ev.camerapreset.ui.theme.ProOnSurface
import com.kduni4ev.camerapreset.ui.theme.ProOnSurfaceMuted
import com.kduni4ev.camerapreset.ui.theme.ProSurface
import com.kduni4ev.camerapreset.ui.theme.ProSurfaceVariant
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresetArchiveSheet(
    presets: List<CameraPreset>,
    activePresetId: String?,
    onDismiss: () -> Unit,
    onApplyPreset: (CameraPreset) -> Unit,
    onOpenSaveDialog: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onEditPreset: (CameraPreset) -> Unit,
    onDuplicatePreset: (String) -> Unit,
    onDeletePreset: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }

    val filtered = remember(presets, searchQuery, favoritesOnly) {
        presets.filter { preset ->
            val matchesFav = !favoritesOnly || preset.isFavorite
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                preset.name.lowercase().contains(q) ||
                preset.description.lowercase().contains(q)
            matchesFav && matchesSearch
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ProSurface,
        contentColor = ProOnSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Архив пресетов",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProOnSurface
                    )
                    Text(
                        text = "Нажмите на пресет, чтобы сразу снимать",
                        fontSize = 12.sp,
                        color = ProOnSurfaceMuted
                    )
                }

                // Clean Floppy Disk icon button (no bulky text)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ProAmber)
                        .clickable {
                            onDismiss()
                            onOpenSaveDialog()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = "Сохранить текущие настройки",
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Поиск по названию...", color = ProOnSurfaceMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ProOnSurfaceMuted) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !favoritesOnly,
                    onClick = { favoritesOnly = false },
                    label = { Text("Все (${presets.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ProAmber.copy(alpha = 0.22f),
                        selectedLabelColor = ProAmber
                    )
                )
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = true },
                    label = { Text("Избранные (${presets.count { it.isFavorite }})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ProAmber.copy(alpha = 0.22f),
                        selectedLabelColor = ProAmber
                    )
                )
            }

            Spacer(Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (presets.isEmpty()) "Архив пуст. Нажмите на дискету, чтобы сохранить пресет." else "Ничего не найдено",
                        color = ProOnSurfaceMuted,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { preset ->
                        PresetArchiveCard(
                            preset = preset,
                            isActive = preset.id == activePresetId,
                            onApply = {
                                onApplyPreset(preset)
                                onDismiss()
                            },
                            onToggleFavorite = { onToggleFavorite(preset.id) },
                            onEdit = { onEditPreset(preset) },
                            onDuplicate = { onDuplicatePreset(preset.id) },
                            onDelete = { onDeletePreset(preset.id) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetArchiveCard(
    preset: CameraPreset,
    isActive: Boolean,
    onApply: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val borderColor = if (isActive) ProAmber else Color.White.copy(alpha = 0.08f)
    val bgColor = if (isActive) ProAmber.copy(alpha = 0.12f) else ProSurfaceVariant.copy(alpha = 0.7f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onApply)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (preset.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = "Избранное",
                    tint = if (preset.isFavorite) ProAmber else ProOnSurfaceMuted
                )
            }

            Spacer(Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = preset.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isActive) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Активен",
                            tint = ProAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (preset.description.isNotBlank()) {
                    Text(
                        text = preset.description,
                        fontSize = 12.sp,
                        color = ProOnSurfaceMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Direct 1-tap Edit pencil button
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Редактировать пресет",
                    tint = ProOnSurfaceMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Действия",
                        tint = ProOnSurfaceMuted
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Редактировать") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Дублировать") },
                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onDuplicate()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Удалить", color = ProDanger) },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = ProDanger) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            preset.settings.summaryBadges().forEach { badge ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.35f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badge,
                        fontSize = 11.sp,
                        color = ProOnSurface,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavePresetDialog(
    currentSettings: CameraSettings,
    activePresetName: String?,
    canOverwriteActive: Boolean,
    onDismiss: () -> Unit,
    onSaveNew: (name: String, description: String, isFavorite: Boolean) -> Unit,
    onOverwriteActive: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isFavorite by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ProSurface,
        title = {
            Text(
                text = "Сохранить пресет",
                color = ProOnSurface,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название") },
                    placeholder = { Text("Например: Ночной портрет") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Заметка (необязательно)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("В избранное", color = ProOnSurface, fontSize = 14.sp)
                    Switch(
                        checked = isFavorite,
                        onCheckedChange = { isFavorite = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = ProAmber)
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    currentSettings.summaryBadges().forEach { badge ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ProSurfaceVariant)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(badge, fontSize = 11.sp, color = ProAmber, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                if (canOverwriteActive && activePresetName != null) {
                    OutlinedButton(
                        onClick = {
                            onOverwriteActive()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Обновить «$activePresetName»", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSaveNew(name, description, isFavorite)
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ProAmber, contentColor = Color.Black)
            ) {
                Icon(Icons.Default.Save, contentDescription = "Сохранить", modifier = Modifier.size(18.dp))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = ProOnSurfaceMuted)
            }
        }
    )
}

/**
 * Full Preset Editor dialog: edit name, description, favorite, AND all pro camera parameters.
 */
@Composable
fun EditPresetDialog(
    preset: CameraPreset,
    currentLiveSettings: CameraSettings,
    capabilities: CameraCapabilities,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, isFavorite: Boolean, settings: CameraSettings) -> Unit
) {
    var name by remember(preset.id) { mutableStateOf(preset.name) }
    var description by remember(preset.id) { mutableStateOf(preset.description) }
    var isFavorite by remember(preset.id) { mutableStateOf(preset.isFavorite) }
    var editedSettings by remember(preset.id) { mutableStateOf(preset.settings) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ProSurface,
        title = {
            Text("Редактировать пресет", color = ProOnSurface, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Заметка") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Избранное", color = ProOnSurface, fontSize = 14.sp)
                    Switch(
                        checked = isFavorite,
                        onCheckedChange = { isFavorite = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = ProAmber)
                    )
                }

                // Quick button to pull current live camera settings into this preset
                OutlinedButton(
                    onClick = { editedSettings = currentLiveSettings },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Взять текущие настройки камеры", fontSize = 12.sp)
                }

                // Exposure: Auto vs Manual
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Ручная экспозиция (ISO + S)", color = ProOnSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = editedSettings.isManualExposure,
                        onCheckedChange = { editedSettings = editedSettings.copy(isManualExposure = it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = ProAmber)
                    )
                }

                if (editedSettings.isManualExposure) {
                    val minIso = capabilities.isoRange.first.coerceAtLeast(1)
                    val maxIso = capabilities.isoRange.last.coerceAtLeast(minIso + 1)
                    val logMin = ln(minIso.toFloat())
                    val logMax = ln(maxIso.toFloat())
                    val isoPos = ((ln(editedSettings.iso.coerceIn(minIso, maxIso).toFloat()) - logMin) / (logMax - logMin)).coerceIn(0f, 1f)
                    Text("ISO: ${editedSettings.iso}", color = ProAmber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Slider(
                        value = isoPos,
                        onValueChange = { f ->
                            val raw = exp(logMin + f * (logMax - logMin)).roundToInt()
                            val stepped = ((raw + 25) / 50) * 50
                            editedSettings = editedSettings.copy(iso = stepped.coerceIn(minIso, maxIso))
                        },
                        colors = editorSliderColors()
                    )

                    val minNs = capabilities.shutterSpeedRangeNs.first.coerceAtLeast(10_000L)
                    val maxNs = capabilities.shutterSpeedRangeNs.last.coerceAtLeast(minNs + 10_000L)
                    val sLogMin = ln(minNs.toDouble())
                    val sLogMax = ln(maxNs.toDouble())
                    val sPos = ((ln(editedSettings.shutterSpeedNs.coerceIn(minNs, maxNs).toDouble()) - sLogMin) / (sLogMax - sLogMin)).toFloat().coerceIn(0f, 1f)
                    Text("Выдержка (S): ${editedSettings.formatShutter()}", color = ProAmber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Slider(
                        value = sPos,
                        onValueChange = { f ->
                            val ns = exp(sLogMin + f * (sLogMax - sLogMin)).roundToLong()
                            editedSettings = editedSettings.copy(shutterSpeedNs = ns.coerceIn(minNs, maxNs))
                        },
                        colors = editorSliderColors()
                    )
                } else {
                    val minEv = capabilities.minEvStops
                    val maxEv = capabilities.maxEvStops.coerceAtLeast(minEv + 0.5f)
                    Text("Экспокоррекция (EV): ${editedSettings.formatEv()}", color = ProAmber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Slider(
                        value = editedSettings.exposureCompensationStops.coerceIn(minEv, maxEv),
                        onValueChange = { v ->
                            val snapped = (v / capabilities.evStep).roundToInt() * capabilities.evStep
                            editedSettings = editedSettings.copy(exposureCompensationStops = snapped.coerceIn(minEv, maxEv))
                        },
                        valueRange = minEv..maxEv,
                        colors = editorSliderColors()
                    )
                }

                // Focus: AF vs MF
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Ручной фокус (MF)", color = ProOnSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = editedSettings.isManualFocus,
                        onCheckedChange = { editedSettings = editedSettings.copy(isManualFocus = it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = ProAmber)
                    )
                }
                if (editedSettings.isManualFocus) {
                    Text("Дистанция фокуса: ${editedSettings.formatFocus()}", color = ProAmber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Slider(
                        value = editedSettings.focusNormalized,
                        onValueChange = { editedSettings = editedSettings.copy(focusNormalized = it) },
                        valueRange = 0f..1f,
                        colors = editorSliderColors()
                    )
                }

                // White Balance
                Text("Баланс белого: ${editedSettings.formatWhiteBalance()}", color = ProOnSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WhiteBalanceMode.entries.forEach { mode ->
                        EditorChip(
                            text = mode.label,
                            selected = editedSettings.whiteBalanceMode == mode,
                            onClick = { editedSettings = editedSettings.copy(whiteBalanceMode = mode) }
                        )
                    }
                }
                if (editedSettings.whiteBalanceMode == WhiteBalanceMode.MANUAL_KELVIN) {
                    Slider(
                        value = editedSettings.whiteBalanceKelvin.toFloat(),
                        onValueChange = { k ->
                            val stepped = ((k + 50f) / 100f).toInt() * 100
                            editedSettings = editedSettings.copy(whiteBalanceKelvin = stepped.coerceIn(2300, 9000))
                        },
                        valueRange = 2300f..9000f,
                        colors = editorSliderColors()
                    )
                }

                // Color Tone
                Text("Цветовой тон", color = ProOnSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ColorTonePreset.entries.forEach { tone ->
                        EditorChip(
                            text = tone.label,
                            selected = editedSettings.colorTone == tone,
                            onClick = { editedSettings = editedSettings.copy(colorTone = tone) }
                        )
                    }
                }

                // Aspect Ratio
                Text("Соотношение сторон", color = ProOnSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AspectRatioOption.entries.forEach { ratio ->
                        EditorChip(
                            text = ratio.label,
                            selected = editedSettings.aspectRatio == ratio,
                            onClick = { editedSettings = editedSettings.copy(aspectRatio = ratio) }
                        )
                    }
                }

                // Metering Mode
                Text("Замер экспозиции", color = ProOnSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MeteringMode.entries.forEach { m ->
                        EditorChip(
                            text = m.shortLabel,
                            selected = editedSettings.meteringMode == m,
                            onClick = { editedSettings = editedSettings.copy(meteringMode = m) }
                        )
                    }
                }

                // Flash & Timer
                Text("Вспышка", color = ProOnSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FlashMode.entries.forEach { fm ->
                        EditorChip(
                            text = fm.label,
                            selected = editedSettings.flashMode == fm,
                            onClick = { editedSettings = editedSettings.copy(flashMode = fm) }
                        )
                    }
                }

                Text("Таймер", color = ProOnSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 3, 5, 10).forEach { sec ->
                        EditorChip(
                            text = if (sec == 0) "Выкл" else "${sec}с",
                            selected = editedSettings.timerSeconds == sec,
                            onClick = { editedSettings = editedSettings.copy(timerSeconds = sec) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, description, isFavorite, editedSettings)
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ProAmber, contentColor = Color.Black)
            ) {
                Icon(Icons.Default.Save, contentDescription = "Сохранить", modifier = Modifier.size(18.dp))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = ProOnSurfaceMuted)
            }
        }
    )
}

@Composable
private fun EditorChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ProAmber else ProSurfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = if (selected) Color.Black else ProOnSurface,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun editorSliderColors() = SliderDefaults.colors(
    thumbColor = ProAmber,
    activeTrackColor = ProAmber,
    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
)
