package com.example.winecard

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Lightweight, original vector splash animation.
 *
 * The catalog remains composed underneath this layer, so its ViewModel can load
 * the wines while the intro is playing. No video or external animation asset is used.
 */
@Composable
fun WineIntroAnimation(onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 6200, easing = LinearEasing)
        )
        onFinished()
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val scale = min(size.width / 360f, size.height / 760f)
        val offsetX = (size.width - 360f * scale) / 2f
        val offsetY = (size.height - 760f * scale) / 2f
        val seconds = progress.value * 6.2f

        withTransform({
            translate(offsetX, offsetY)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            if (seconds < 3.45f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF210911), Color(0xFF10070B), Color(0xFF17070D)),
                        startY = 0f,
                        endY = 760f
                    ),
                    size = Size(360f, 760f)
                )
            }

            if (seconds < 2.35f) {
                val bottleAlpha = when {
                    seconds < 0.15f -> 0f
                    seconds < 0.55f -> (seconds - 0.15f) / 0.4f
                    seconds < 1.75f -> 1f
                    else -> (1f - (seconds - 1.75f) / 0.6f).coerceIn(0f, 1f)
                }
                drawBottle(bottleAlpha.coerceIn(0f, 1f))

                if (seconds >= 0.85f) {
                    val crackProgress = ((seconds - 0.85f) / 0.65f).coerceIn(0f, 1f)
                    drawBottleCracks(crackProgress)
                }
                if (seconds >= 1.75f) {
                    val burstProgress = ((seconds - 1.75f) / 0.6f).coerceIn(0f, 1f)
                    drawBottleShards(burstProgress)
                }
            }

            if (seconds >= 2.25f && seconds < 3.1f) {
                val splashProgress = ((seconds - 2.25f) / 0.85f).coerceIn(0f, 1f)
                drawExpandingWineSplash(splashProgress)
            }

            if (seconds in 3.1f..3.45f) {
                // Hold a completely opaque wine-coloured screen before it starts draining.
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF8E1838), Color(0xFF5C1028), Color(0xFF270912)),
                        startY = 0f,
                        endY = 760f
                    ),
                    size = Size(360f, 760f)
                )
            } else if (seconds > 3.45f) {
                // During the reveal, leave the upper canvas transparent so the live app
                // underneath becomes visible as the wine edge travels down.
                val reveal = ((seconds - 3.45f) / 2.75f).coerceIn(0f, 1f)
                drawDrainingWine(reveal, seconds)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBottle(alpha: Float) {
    if (alpha <= 0f) return

    drawOval(
        color = Color(0xFF050306).copy(alpha = alpha * 0.65f),
        topLeft = Offset(126f, 606f),
        size = Size(108f, 13f)
    )

    val bottle = Path().apply {
        moveTo(145f, 590f)
        lineTo(145f, 324f)
        cubicTo(145f, 293f, 155f, 272f, 173f, 255f)
        lineTo(173f, 183f)
        cubicTo(173f, 176f, 187f, 176f, 187f, 183f)
        lineTo(187f, 255f)
        cubicTo(205f, 272f, 215f, 293f, 215f, 324f)
        lineTo(215f, 590f)
        cubicTo(215f, 607f, 204f, 616f, 190f, 616f)
        lineTo(170f, 616f)
        cubicTo(156f, 616f, 145f, 607f, 145f, 590f)
        close()
    }

    drawPath(
        path = bottle,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF3B101E), Color(0xFF160910), Color(0xFF080609)),
            startY = 175f,
            endY = 616f
        )
    )
    drawPath(
        path = bottle,
        color = Color(0xFFE8C99F).copy(alpha = alpha),
        style = Stroke(width = 2.6f)
    )

    drawRoundRect(
        color = Color(0xFF6F1830).copy(alpha = alpha),
        topLeft = Offset(171f, 164f),
        size = Size(18f, 30f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawLine(
        color = Color(0xFFE8C99F).copy(alpha = alpha * 0.9f),
        start = Offset(171f, 180f),
        end = Offset(189f, 180f),
        strokeWidth = 1.5f
    )

    drawRoundRect(
        color = Color(0xFF65152D).copy(alpha = alpha),
        topLeft = Offset(147f, 374f),
        size = Size(66f, 112f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRoundRect(
        color = Color(0xFFE6C59A).copy(alpha = alpha * 0.65f),
        topLeft = Offset(147f, 374f),
        size = Size(66f, 112f),
        cornerRadius = CornerRadius(3f, 3f),
        style = Stroke(width = 1f)
    )

    val glass = Path().apply {
        moveTo(174f, 393f)
        lineTo(186f, 393f)
        lineTo(184f, 409f)
        cubicTo(183f, 415f, 177f, 415f, 176f, 409f)
        close()
        moveTo(180f, 415f)
        lineTo(180f, 426f)
        moveTo(174f, 426f)
        lineTo(186f, 426f)
    }
    drawPath(
        glass,
        color = Color(0xFFF0D5B1).copy(alpha = alpha),
        style = Stroke(width = 1.5f)
    )

    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb((255f * alpha).toInt(), 245, 222, 190)
        textSize = 12f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("serif", Typeface.NORMAL)
    }
    drawContext.canvas.nativeCanvas.drawText("WineCard", 180f, 454f, labelPaint)
    drawLine(
        color = Color(0xFFE8C99F).copy(alpha = alpha * 0.8f),
        start = Offset(171f, 466f),
        end = Offset(189f, 466f),
        strokeWidth = 1f
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBottleCracks(progress: Float) {
    val crack = Path().apply {
        moveTo(177f, 272f)
        lineTo(190f, 295f)
        lineTo(181f, 310f)
        lineTo(198f, 330f)
        moveTo(190f, 295f)
        lineTo(205f, 286f)
        moveTo(181f, 310f)
        lineTo(165f, 328f)
        lineTo(176f, 345f)
        lineTo(164f, 364f)
        moveTo(198f, 330f)
        lineTo(188f, 351f)
        lineTo(203f, 369f)
        lineTo(193f, 389f)
        moveTo(164f, 364f)
        lineTo(154f, 382f)
        moveTo(193f, 389f)
        lineTo(205f, 409f)
        lineTo(193f, 429f)
        moveTo(176f, 345f)
        lineTo(185f, 366f)
    }
    drawPath(
        path = crack,
        color = Color(0xFFFFA1A0).copy(alpha = progress * 0.95f),
        style = Stroke(width = 2.1f)
    )
    drawCircle(
        color = Color(0xFFFFC0A7).copy(alpha = progress * 0.7f),
        radius = 4f + progress * 3f,
        center = Offset(198f, 330f)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBottleShards(progress: Float) {
    if (progress <= 0f) return

    val directions = listOf(
        Offset(-1f, -0.55f), Offset(-0.72f, 0.15f), Offset(-0.35f, 0.8f),
        Offset(0.35f, -0.8f), Offset(0.82f, -0.15f), Offset(1f, 0.55f),
        Offset(0.2f, 1f), Offset(-0.95f, -0.05f)
    )

    directions.forEachIndexed { index, direction ->
        val distance = 22f + progress * (48f + index * 5f)
        val center = Offset(180f, 395f) + direction * distance
        val shard = Path().apply {
            moveTo(center.x, center.y - 12f)
            lineTo(center.x + 9f + progress * 3f, center.y + 8f)
            lineTo(center.x - 7f, center.y + 5f)
            close()
        }
        drawPath(
            path = shard,
            color = if (index % 2 == 0) Color(0xFFE8C99F).copy(alpha = progress * 0.9f)
            else Color(0xFFB92A4B).copy(alpha = progress * 0.9f)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawExpandingWineSplash(progress: Float) {
    val radius = 470f * progress
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFC53A59), Color(0xFF8E1838), Color(0xFF4A0D22)),
            center = Offset(180f, 380f),
            radius = radius.coerceAtLeast(1f)
        ),
        radius = radius,
        center = Offset(180f, 380f)
    )

    val ribbon = Path().apply {
        moveTo(0f, 470f)
        cubicTo(70f, 390f, 88f, 510f, 158f, 440f)
        cubicTo(230f, 365f, 285f, 465f, 360f, 365f)
        lineTo(360f, 455f)
        cubicTo(280f, 540f, 230f, 450f, 160f, 535f)
        cubicTo(95f, 600f, 55f, 485f, 0f, 560f)
        close()
    }
    drawPath(
        path = ribbon,
        color = Color(0xFFB72B4D).copy(alpha = progress * 0.85f)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDrainingWine(
    reveal: Float,
    seconds: Float
) {
    if (reveal >= 1f) return

    val edgeY = 760f * reveal
    val waveAmplitude = 13f * sin(reveal * Math.PI).toFloat()
    val liquid = Path().apply {
        moveTo(0f, edgeY)
        cubicTo(
            58f, edgeY + waveAmplitude,
            102f, edgeY - waveAmplitude,
            158f, edgeY + waveAmplitude * 0.55f
        )
        cubicTo(
            226f, edgeY + waveAmplitude * 1.2f,
            286f, edgeY - waveAmplitude * 0.8f,
            360f, edgeY + waveAmplitude * 0.25f
        )
        lineTo(360f, 760f)
        lineTo(0f, 760f)
        close()
    }

    drawPath(
        path = liquid,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF941B3D), Color(0xFF5A1028), Color(0xFF260911)),
            startY = edgeY,
            endY = 760f
        )
    )

    val edge = Path().apply {
        moveTo(0f, edgeY)
        cubicTo(
            58f, edgeY + waveAmplitude,
            102f, edgeY - waveAmplitude,
            158f, edgeY + waveAmplitude * 0.55f
        )
        cubicTo(
            226f, edgeY + waveAmplitude * 1.2f,
            286f, edgeY - waveAmplitude * 0.8f,
            360f, edgeY + waveAmplitude * 0.25f
        )
    }
    drawPath(
        path = edge,
        color = Color(0xFFD45A70).copy(alpha = (1f - reveal) * 0.9f),
        style = Stroke(width = 2.2f)
    )

    // A few small drops travel downward ahead of the retreating wine edge.
    if (reveal in 0.04f..0.94f) {
        val dropAlpha = (1f - reveal) * 0.85f
        val dropXs = listOf(54f, 176f, 302f)
        dropXs.forEachIndexed { index, x ->
            val y = edgeY * (0.48f + index * 0.11f) + (sin(seconds * 4f + index) * 5f)
            val drop = Path().apply {
                moveTo(x, y - 10f)
                cubicTo(x - 7f, y - 1f, x - 7f, y + 5f, x, y + 8f)
                cubicTo(x + 7f, y + 5f, x + 7f, y - 1f, x, y - 10f)
                close()
            }
            drawPath(
                path = drop,
                color = Color(0xFFB92D4C).copy(alpha = dropAlpha)
            )
        }
    }
}
