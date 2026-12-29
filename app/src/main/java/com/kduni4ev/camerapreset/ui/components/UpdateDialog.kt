package com.kduni4ev.camerapreset.ui.components

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kduni4ev.camerapreset.BuildConfig
import com.kduni4ev.camerapreset.ui.theme.ProAmber
import com.kduni4ev.camerapreset.ui.theme.ProOnSurface
import com.kduni4ev.camerapreset.ui.theme.ProOnSurfaceMuted
import com.kduni4ev.camerapreset.ui.theme.ProSurface
import com.kduni4ev.camerapreset.updater.GitHubUpdater
import com.kduni4ev.camerapreset.updater.ReleaseInfo
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

@Composable
fun GitHubUpdateDialog(
    context: Context,
    release: ReleaseInfo,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var downloadedApkFile by remember(release.tagName) { mutableStateOf<File?>(null) }
    var isDownloading by remember(release.tagName) { mutableStateOf(false) }
    var progress by remember(release.tagName) { mutableFloatStateOf(0f) }
    var errorText by remember(release.tagName) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        containerColor = ProSurface,
        title = {
            Text(
                text = "Доступно обновление v${release.versionName}",
                color = ProOnSurface,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Текущая версия: v${BuildConfig.VERSION_NAME}",
                    color = ProOnSurfaceMuted,
                    fontSize = 12.sp
                )
                if (release.notes.isNotBlank()) {
                    Text(release.notes.take(400), color = ProOnSurface, fontSize = 13.sp)
                }
                if (isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { progress },
                            color = ProAmber,
                            trackColor = Color.White.copy(alpha = 0.15f),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Загрузка: ${(progress * 100).roundToInt()}%",
                            color = ProAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                errorText?.let { err ->
                    Text(err, color = Color(0xFFFF6B6B), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isDownloading,
                colors = ButtonDefaults.buttonColors(containerColor = ProAmber, contentColor = Color.Black),
                onClick = {
                    if (!GitHubUpdater.canInstallPackages(context)) {
                        errorText = "Разрешите установку обновлений для CameraPreset и нажмите «Обновить» ещё раз."
                        GitHubUpdater.openInstallPermissionSettings(context)
                        return@Button
                    }
                    val existing = downloadedApkFile
                    if (existing != null && existing.exists()) {
                        GitHubUpdater.installApk(context, existing)
                        return@Button
                    }
                    errorText = null
                    isDownloading = true
                    progress = 0f
                    scope.launch {
                        val result = GitHubUpdater.downloadApk(context, release) { p -> progress = p }
                        isDownloading = false
                        result.onSuccess { apkFile ->
                            downloadedApkFile = apkFile
                            GitHubUpdater.installApk(context, apkFile)
                        }.onFailure { ex ->
                            errorText = ex.localizedMessage ?: "Не удалось скачать обновление"
                        }
                    }
                }
            ) {
                Text(
                    text = if (downloadedApkFile != null) "Установить" else "Обновить",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(enabled = !isDownloading, onClick = onDismiss) {
                Text("Позже", color = ProOnSurfaceMuted)
            }
        }
    )
}
