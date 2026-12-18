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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Lightweight native rendering of the user-approved silver/cyan/violet spiral Orb.
 * No brain glyph, brain silhouette, or brain texture is used.
 */
@Composable
fun DeadshotOrb(
    state: String = "IDLE",
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val motion = rememberInfiniteTransition(label = "deadshot-spiral-orb")
    val active = listOf("LISTEN", "THINK", "SPEAK", "PROCESS", "GENERAT", "EXECUT")
        .any { state.contains(it, ignoreCase = true) }
    val rotation by motion.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (active) 5200 else 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb-rotation"
    )
    val pulse by motion.animateFloat(
        initialValue = 0.96f,
        targetValue = if (active) 1.055f else 1.018f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (active) 680 else 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb-pulse"
    )

    Canvas(
        modifier = modifier
            .size(if (compact) 54.dp else 224.dp)
            .semantics { contentDescription = "DEADSHOT AI spiral Orb, state $state" }
    ) {
        val c = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        val unit = size.minDimension
        val halo = Brush.radialGradient(
            listOf(Color(0xAA3D9DFF), Color(0x553F43FF), Color.Transparent),
            center = c,
            radius = unit * 0.49f
        )
        drawCircle(halo, radius = unit * 0.49f, center = c)
        drawCircle(
            color = Color(0x553E9DFF),
            radius = unit * 0.405f,
            center = c,
            style = Stroke(unit * 0.006f)
        )

        rotate(rotation, pivot = c) {
            val bladeBrush = Brush.sweepGradient(
                listOf(
                    Color(0xFFEAF6FF), Color(0xFF5CCEFF), Color(0xFF174DCE),
                    Color(0xFF8E54FF), Color(0xFFE7F4FF), Color(0xFF3F8EFF)
                ),
                center = c
            )
            for (i in 0..3) {
                rotate(i * 90f, pivot = c) {
                    drawArc(
                        brush = bladeBrush,
                        startAngle = 204f,
                        sweepAngle = 238f,
                        useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(c.x - unit * 0.34f, c.y - unit * 0.235f),
                        size = androidx.compose.ui.geometry.Size(unit * 0.68f, unit * 0.47f),
                        style = Stroke(width = unit * 0.045f, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color(0xFFECF7FF).copy(alpha = 0.78f),
                        startAngle = 208f,
                        sweepAngle = 115f,
                        useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(c.x - unit * 0.305f, c.y - unit * 0.205f),
                        size = androidx.compose.ui.geometry.Size(unit * 0.61f, unit * 0.41f),
                        style = Stroke(width = unit * 0.012f, cap = StrokeCap.Round)
                    )
                }
            }
            drawOval(
                color = Color(0xFF39C8FF).copy(alpha = 0.88f),
                topLeft = androidx.compose.ui.geometry.Offset(c.x - unit * 0.46f, c.y - unit * 0.17f),
                size = androidx.compose.ui.geometry.Size(unit * 0.92f, unit * 0.34f),
                style = Stroke(width = unit * 0.009f)
            )
            drawOval(
                color = Color(0xFFC45BFF).copy(alpha = 0.8f),
                topLeft = androidx.compose.ui.geometry.Offset(c.x - unit * 0.43f, c.y - unit * 0.205f),
                size = androidx.compose.ui.geometry.Size(unit * 0.86f, unit * 0.41f),
                style = Stroke(width = unit * 0.007f)
            )
        }

        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White, Color(0xFF8BEAFF), Color(0xFF436BFF), Color(0xFF9B48FF)),
                center = c,
                radius = unit * 0.16f
            ),
            radius = unit * 0.105f * pulse,
            center = c
        )
        drawCircle(Color.White.copy(alpha = 0.92f), radius = unit * 0.012f, center = c)
    }
}
