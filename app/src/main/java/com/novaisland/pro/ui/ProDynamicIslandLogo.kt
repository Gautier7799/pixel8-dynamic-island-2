package com.novaisland.pro.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** The app mark: the capsule, its camera sensor, the waveform and the privacy dot. */
@Composable
fun ProDynamicIslandLogo(modifier: Modifier = Modifier.size(220.dp)) {
    Box(
        modifier = modifier
            .shadow(elevation = 16.dp, shape = RoundedCornerShape(52.dp))
            .clip(RoundedCornerShape(52.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFF2F4F8), Color(0xFFD5DAE3))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(188.dp)
                .clip(RoundedCornerShape(42.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFF1F3F6))
                    )
                )
                .border(width = 1.dp, color = Color.White, shape = RoundedCornerShape(42.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(164.dp)) {
                val w = size.width
                val h = size.height

                val pillW = w * 0.92f
                val pillH = h * 0.36f
                val pillLeft = (w - pillW) / 2f
                val pillTop = (h - pillH) / 2f
                val pillRadius = CornerRadius(pillH / 2f, pillH / 2f)

                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.28f),
                    topLeft = Offset(pillLeft, pillTop + 5.dp.toPx()),
                    size = Size(pillW, pillH),
                    cornerRadius = pillRadius
                )

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF16181D), Color(0xFF050507))
                    ),
                    topLeft = Offset(pillLeft, pillTop),
                    size = Size(pillW, pillH),
                    cornerRadius = pillRadius
                )

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.25f), Color.Transparent),
                        startY = pillTop,
                        endY = pillTop + pillH * 0.45f
                    ),
                    topLeft = Offset(pillLeft + 2.dp.toPx(), pillTop + 1.dp.toPx()),
                    size = Size(pillW - 4.dp.toPx(), pillH * 0.45f),
                    cornerRadius = CornerRadius(pillH / 2f, pillH / 2f)
                )

                drawRoundRect(
                    color = Color(0xFF2C303A),
                    topLeft = Offset(pillLeft, pillTop),
                    size = Size(pillW, pillH),
                    cornerRadius = pillRadius,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                val sensorW = pillH * 0.34f
                val sensorH = pillH * 0.62f
                val sensorLeft = pillLeft + pillH * 0.32f
                val sensorTop = (h - sensorH) / 2f

                drawRoundRect(
                    color = Color(0xFF1C1F26),
                    topLeft = Offset(sensorLeft, sensorTop),
                    size = Size(sensorW, sensorH),
                    cornerRadius = CornerRadius(sensorW / 2f, sensorW / 2f)
                )

                val lensCenter = Offset(sensorLeft + sensorW / 2f, sensorTop + sensorW * 0.65f)
                drawCircle(color = Color(0xFF0F172A), radius = sensorW * 0.32f, center = lensCenter)
                drawCircle(
                    color = Color(0xFF38BDF8).copy(alpha = 0.6f),
                    radius = sensorW * 0.14f,
                    center = Offset(lensCenter.x - 1.dp.toPx(), lensCenter.y - 1.dp.toPx())
                )

                val waveStartX = sensorLeft + sensorW + 10.dp.toPx()
                val waveEndX = pillLeft + pillW - pillH * 0.58f
                val waveWidth = waveEndX - waveStartX
                val centerY = h / 2f

                val amplitudes = listOf(
                    0f, 0.05f, -0.05f, 0.22f, -0.18f, 0.38f, -0.32f,
                    0.55f, -0.48f, 0.35f, -0.28f, 0.18f, -0.12f, 0.04f, 0f
                )
                val stepX = waveWidth / (amplitudes.size - 1)
                val maxAmp = pillH * 0.42f

                val wavePath = Path().apply {
                    moveTo(waveStartX, centerY)
                    amplitudes.forEachIndexed { index, amp ->
                        lineTo(waveStartX + index * stepX, centerY - amp * maxAmp)
                    }
                }

                drawPath(
                    path = wavePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF22D3EE).copy(alpha = 0.4f),
                            Color(0xFF818CF8).copy(alpha = 0.4f),
                            Color(0xFFE879F9).copy(alpha = 0.4f)
                        ),
                        startX = waveStartX,
                        endX = waveEndX
                    ),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                drawPath(
                    path = wavePath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF22D3EE),
                            Color(0xFF60A5FA),
                            Color(0xFFA855F7),
                            Color(0xFFF43F5E)
                        ),
                        startX = waveStartX,
                        endX = waveEndX
                    ),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val dotCenter = Offset(x = pillLeft + pillW - pillH * 0.34f, y = centerY)
                val dotRadius = pillH * 0.09f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF4ADE80).copy(alpha = 0.65f), Color.Transparent),
                        center = dotCenter,
                        radius = dotRadius * 2.8f
                    ),
                    radius = dotRadius * 2.8f,
                    center = dotCenter
                )
                drawCircle(color = Color(0xFF4ADE80), radius = dotRadius, center = dotCenter)
            }
        }
    }
}
