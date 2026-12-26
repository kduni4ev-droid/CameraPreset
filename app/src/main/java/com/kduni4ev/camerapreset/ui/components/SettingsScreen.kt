package com.kduni4ev.camerapreset.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kduni4ev.camerapreset.BuildConfig
import com.kduni4ev.camerapreset.data.AspectRatioOption
import com.kduni4ev.camerapreset.data.CameraSettings
import com.kduni4ev.camerapreset.ui.theme.ProAmber
import com.kduni4ev.camerapreset.ui.theme.ProBackground
import com.kduni4ev.camerapreset.ui.theme.ProOnSurface
import com.kduni4ev.camerapreset.ui.theme.ProOnSurfaceMuted
import com.kduni4ev.camerapreset.ui.theme.ProSurface
import com.kduni4ev.camerapreset.ui.theme.ProSurfaceVariant

/**
 * Samsung One UI / Expert RAW style Settings screen.
 */
@Composable
fun CameraSettingsScreen(
    settings: CameraSettings,
    keepLastSettings: Boolean,
    presetCount: Int,
    updateStatusText: String?,
    onBack: () -> Unit,
    onSelectAspectRatio: (AspectRatioOption) -> Unit,
    onToggleHistogram: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleLevel: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleKeepLastSettings: () -> Unit,
    onOpenArchive: () -> Unit,
    onCheckUpdates: () -> Unit,
    onResetSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ProBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // One UI Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад",
                    tint = ProOnSurface
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Настройки камеры",
                color = ProOnSurface,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section: Фотографии
            SectionTitle("Фотографии")
            SettingsCard {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Text("Соотношение сторон", color = ProOnSurface, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text("Сохраняется в каждый пресет", color = ProOnSurfaceMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AspectRatioOption.entries.forEach { ratio ->
                            val selected = settings.aspectRatio == ratio
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) ProAmber else ProSurfaceVariant)
                                    .clickable { onSelectAspectRatio(ratio) }
                                    .padding(horizontal = 16.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = ratio.label,
                                    color = if (selected) Color.Black else ProOnSurface,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Гистограмма",
                    subtitle = "Отображать живую гистограмму яркости в видоискателе",
                    checked = settings.histogramEnabled,
                    onCheckedChange = { onToggleHistogram() }
                )
            }

            // Section: Общие
            SectionTitle("Общие")
            SettingsCard {
                SettingsSwitchRow(
                    title = "Направляющие для композиции",
                    subtitle = if (settings.gridEnabled && settings.levelEnabled) "Сетка и уровень"
                    else if (settings.gridEnabled) "Только сетка 3×3"
                    else "Выключено",
                    subtitleHighlight = settings.gridEnabled,
                    checked = settings.gridEnabled,
                    onCheckedChange = { onToggleGrid() }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Уровень горизонта",
                    subtitle = "Показывать электронный уровень в центре кадра",
                    checked = settings.levelEnabled,
                    onCheckedChange = { onToggleLevel() }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Вибрационная обратная связь",
                    subtitle = "Тактильный отклик при съёмке и переключении пресетов",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = { onToggleHaptics() }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Сохранять последние настройки",
                    subtitle = "Открывать приложение с теми же настройками и пресетом, что были перед закрытием",
                    checked = keepLastSettings,
                    onCheckedChange = { onToggleKeepLastSettings() }
                )
                SettingsDivider()
                SettingsClickRow(
                    title = "Архив пресетов",
                    subtitle = "В архиве: $presetCount пресетов",
                    subtitleHighlight = true,
                    onClick = {
                        onBack()
                        onOpenArchive()
                    }
                )
            }

            // Section: Обновление и сброс
            SettingsCard {
                SettingsClickRow(
                    title = "Проверить обновления (GitHub)",
                    subtitle = updateStatusText ?: "Текущая версия: v${BuildConfig.VERSION_NAME}",
                    subtitleHighlight = updateStatusText != null,
                    onClick = onCheckUpdates
                )
                SettingsDivider()
                SettingsClickRow(
                    title = "Сброс настроек",
                    subtitle = "Вернуть экспозицию, фокус и баланс белого на Авто",
                    onClick = {
                        onResetSettings()
                        onBack()
                    }
                )
                SettingsDivider()
                SettingsClickRow(
                    title = "О CameraPreset",
                    subtitle = "Версия v${BuildConfig.VERSION_NAME} • Pro Camera & Preset Archive",
                    onClick = {}
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = ProOnSurfaceMuted,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 12.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(ProSurface)
    ) {
        content()
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        thickness = 0.5.dp,
        color = Color.White.copy(alpha = 0.08f)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    subtitleHighlight: Boolean = false,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = ProOnSurface, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = if (subtitleHighlight) ProAmber else ProOnSurfaceMuted,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ProAmber,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = ProSurfaceVariant
            )
        )
    }
}

@Composable
private fun SettingsClickRow(
    title: String,
    subtitle: String,
    subtitleHighlight: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Text(text = title, color = ProOnSurface, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = if (subtitleHighlight) ProAmber else ProOnSurfaceMuted,
            fontSize = 12.sp
        )
    }
}
