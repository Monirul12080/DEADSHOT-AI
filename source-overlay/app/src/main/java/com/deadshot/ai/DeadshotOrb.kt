package com.deadshot.ai

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

/**
 * Lightweight, fully native DEADSHOT identity orb.
 * It uses Canvas primitives rather than a large video/3D asset so it remains
 * practical on mid-range Android devices.
 */
@Composable
fun DeadshotOrb(
    state: String = "READY",
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val listening = state == "LISTENING"
    val thinking = state == "THINKING"
    val speaking = state == "SPEAKING"
    val motion = rememberInfiniteTransition(label = "deadshot-orb-motion")
    val rotation by motion.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    compact -> 18000
                    thinking -> 5500
                    listening -> 8500
                    speaking -> 7200
                    else -> 12500
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb-rotation"
    )
    val pulse by motion.animateFloat(
        initialValue = when {
            listening -> 0.88f
            thinking -> 0.93f
            speaking -> 0.91f
            else -> 0.94f
        },
        targetValue = when {
            listening -> 1.12f
            thinking -> 1.08f
            speaking -> 1.10f
            else -> 1.04f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    listening -> 1250
                    thinking -> 620
                    speaking -> 760
                    else -> 1900
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb-pulse"
    )

    Canvas(modifier = modifier.size(if (compact) 76.dp else 174.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.43f
        val red = Color(0xFFD12C45)
        val silver = Color(0xFFD8DEE8)
        val haloAlpha = when {
            thinking -> 0.62f
            listening -> 0.52f
            speaking -> 0.58f
            else -> 0.32f
        }

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(red.copy(alpha = haloAlpha), Color(0xFF4A101B).copy(alpha = 0.18f), Color.Transparent),
                center = center,
                radius = radius * 1.28f
            ),
            radius = radius * 1.28f,
            center = center
        )
        drawCircle(
            color = red.copy(alpha = if (listening || thinking || speaking) 0.58f else 0.38f),
            radius = radius * pulse,
            center = center,
            style = Stroke(width = 1.3.dp.toPx())
        )

        rotate(rotation, pivot = center) {
            drawArc(
                color = silver.copy(alpha = 0.88f),
                startAngle = 208f,
                sweepAngle = 92f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = if (compact) 1.6.dp.toPx() else 2.dp.toPx())
            )
            drawArc(
                color = red.copy(alpha = 0.95f),
                startAngle = 24f,
                sweepAngle = 126f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.82f, center.y - radius * 0.82f),
                size = Size(radius * 1.64f, radius * 1.64f),
                style = Stroke(width = if (compact) 2.dp.toPx() else 2.6.dp.toPx())
            )
            drawCircle(
                color = silver.copy(alpha = 0.68f),
                radius = radius * 0.045f,
                center = Offset(center.x, center.y - radius)
            )
        }

        drawCircle(
            color = Color(0xFF11151D).copy(alpha = 0.96f),
            radius = radius * 0.68f,
            center = center
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFF667A).copy(alpha = 0.94f), red.copy(alpha = 0.78f), Color(0xFF3A0B14)),
                center = Offset(center.x - radius * 0.16f, center.y - radius * 0.18f),
                radius = radius * 0.76f
            ),
            radius = radius * 0.46f * pulse,
            center = center
        )
        drawCircle(
            color = Color(0xFFFFDDE2).copy(alpha = 0.82f),
            radius = radius * 0.075f,
            center = Offset(center.x - radius * 0.12f, center.y - radius * 0.14f)
        )
    }
}
