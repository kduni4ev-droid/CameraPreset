package com.kduni4ev.camerapreset.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.material3.Switch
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
import com.kduni4ev.camerapreset.data.CameraPreset
import com.kduni4ev.camerapreset.data.CameraSettings
import com.kduni4ev.camerapreset.ui.theme.ProAmber
import com.kduni4ev.camerapreset.ui.theme.ProDanger
import com.kduni4ev.camerapreset.ui.theme.ProOnSurface
import com.kduni4ev.camerapreset.ui.theme.ProOnSurfaceMuted
import com.kduni4ev.camerapreset.ui.theme.ProSurface
import com.kduni4ev.camerapreset.ui.theme.ProSurfaceVariant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresetArchiveSheet(
    presets: List<CameraPreset>,
    activePresetId: String?,
    onDismiss: () -> Unit,
    onApplyPreset: (CameraPreset) -> Unit,
    onOpenSaveDialog: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRenamePreset: (CameraPreset) -> Unit,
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
                Column {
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
                Button(
                    onClick = {
                        onDismiss()
                        onOpenSaveDialog()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ProAmber,
                        contentColor = Color.Black
                    )
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Сохранить", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Поиск по названию...", color = ProOnSurfaceMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ProOnSurfaceMuted) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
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
                        text = if (presets.isEmpty()) "Архив пуст. Сохраните текущие настройки камеры!" else "Ничего не найдено",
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
                            onRename = { onRenamePreset(preset) },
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
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val borderColor = if (isActive) ProAmber else Color.White.copy(alpha = 0.08f)
    val bgColor = if (isActive) ProAmber.copy(alpha = 0.12f) else ProSurfaceVariant.copy(alpha = 0.7f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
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
                        fontSize = 16.sp,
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
                        text = { Text("Переименовать") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onRename()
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
                text = "Сохранить пресет в архив",
                color = ProOnSurface,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название пресета") },
                    placeholder = { Text("Например: Ночной портрет") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Заметка (необязательно)") },
                    placeholder = { Text("Для каких условий съёмки") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Закрепить в избранном", color = ProOnSurface, fontSize = 14.sp)
                    Switch(checked = isFavorite, onCheckedChange = { isFavorite = it })
                }

                Text("Сохраняемые параметры:", color = ProOnSurfaceMuted, fontSize = 12.sp)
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
                        Text("Обновить текущий «$activePresetName»", maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = ProAmber,
                    contentColor = Color.Black
                )
            ) {
                Text("Сохранить", fontWeight = FontWeight.Bold)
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
fun EditPresetDialog(
    preset: CameraPreset,
    onDismiss: () -> Unit,
    onSave: (name: String, description: String) -> Unit
) {
    var name by remember(preset.id) { mutableStateOf(preset.name) }
    var description by remember(preset.id) { mutableStateOf(preset.description) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ProSurface,
        title = { Text("Редактировать пресет", color = ProOnSurface, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, description)
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ProAmber, contentColor = Color.Black)
            ) {
                Text("Сохранить", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = ProOnSurfaceMuted)
            }
        }
    )
}
