package com.kduni4ev.camerapreset.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kduni4ev.camerapreset.ui.theme.ProAmber
import com.kduni4ev.camerapreset.ui.theme.ProBackground
import com.kduni4ev.camerapreset.ui.theme.ProOnSurface
import com.kduni4ev.camerapreset.ui.theme.ProOnSurfaceMuted
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LiveHistogramOverlay(
    binsFlow: StateFlow<FloatArray>,
    modifier: Modifier = Modifier
) {
    val bins by binsFlow.collectAsState()
    if (bins.size < 2) return

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.38f))
            .padding(horizontal = 3.dp, vertical = 3.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val stepX = w / (bins.size - 1).toFloat()

            val path = Path().apply {
                moveTo(0f, h)
                bins.forEachIndexed { i, v ->
                    val x = i * stepX
                    val y = h - (v.coerceIn(0f, 1f) * h * 0.92f)
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(path = path, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
fun CompositionOverlay(
    showGrid: Boolean,
    showLevel: Boolean,
    tiltDegrees: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (showGrid) {
            val lineColor = Color.White.copy(alpha = 0.28f)
            val stroke = 0.75.dp.toPx()
            val thirdW = size.width / 3f
            val thirdH = size.height / 3f
            drawLine(lineColor, Offset(thirdW, 0f), Offset(thirdW, size.height), stroke)
            drawLine(lineColor, Offset(thirdW * 2, 0f), Offset(thirdW * 2, size.height), stroke)
            drawLine(lineColor, Offset(0f, thirdH), Offset(size.width, thirdH), stroke)
            drawLine(lineColor, Offset(0f, thirdH * 2), Offset(size.width, thirdH * 2), stroke)
        }

        if (showLevel) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val isLevel = abs(tiltDegrees) < 1.6f
            val levelColor = if (isLevel) ProAmber else Color.White.copy(alpha = 0.75f)
            val stroke = 1.5.dp.toPx()
            val outerSpan = 40.dp.toPx()
            val innerGap = 22.dp.toPx()

            drawLine(Color.White.copy(alpha = 0.42f), Offset(cx - outerSpan, cy), Offset(cx - innerGap, cy), stroke)
            drawLine(Color.White.copy(alpha = 0.42f), Offset(cx + innerGap, cy), Offset(cx + outerSpan, cy), stroke)

            val rad = Math.toRadians((-tiltDegrees).coerceIn(-45f, 45f).toDouble())
            val halfLen = 19.dp.toPx()
            val dx = (cos(rad) * halfLen).toFloat()
            val dy = (sin(rad) * halfLen).toFloat()
            drawLine(levelColor, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), stroke * 1.2f)
        }
    }
}

@Composable
fun PermissionRequestView(onRequestPermission: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ProBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Доступ к камере и фото", color = ProOnSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Разрешите доступ к камере и галерее, чтобы снимать в Pro-режиме и сохранять снимки.",
                color = ProOnSurfaceMuted,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(containerColor = ProAmber, contentColor = Color.Black)
            ) {
                Text("Предоставить доступ", fontWeight = FontWeight.Bold)
            }
        }
    }
}
