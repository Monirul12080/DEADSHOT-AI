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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * DEADSHOT's selected #10 Quantum Vortex core.
 * Drawn natively with Compose Canvas to keep the APK light and avoid
 * decoding a large animated image on the target 6 GB Android device.
 */
@Composable
fun DeadshotOrb(
    state: String = "READY",
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val motion = rememberInfiniteTransition(label = "deadshot-quantum-vortex")
    val thinking = state.contains("THINK", ignoreCase = true) ||
        state.contains("GENERAT", ignoreCase = true) ||
        state.contains("EXECUT", ignoreCase = true)
    val rotation by motion.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    compact -> 36000
                    thinking -> 5200
                    else -> 18500
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "vortex-rotation"
    )
    val pulse by motion.animateFloat(
        initialValue = 0.955f,
        targetValue = if (thinking) 1.055f else 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (thinking) 650 else 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vortex-pulse"
    )

    Canvas(modifier = modifier.size(if (compact) 54.dp else 202.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.405f
        val cyan = Color(0xFF40DFFF)
        val blue = Color(0xFF176BFF)
        val violet = Color(0xFF9A4DFF)
        val purple = Color(0xFFD45CFF)
        val steel = Color(0xFFD8E7F5)
        val haloRadius = r * 1.38f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    violet.copy(alpha = if (thinking) 0.38f else 0.27f),
                    blue.copy(alpha = 0.15f),
                    Color.Transparent
                ),
                center = c,
                radius = haloRadius
            ),
            radius = haloRadius,
            center = c
        )

        // Dark armored shell with a cool metallic rim.
        drawCircle(
            color = Color(0xFF030713).copy(alpha = 0.92f),
            radius = r * pulse,
            center = c
        )
        drawCircle(
            brush = Brush.sweepGradient(
                listOf(steel, cyan, blue, violet, purple, steel),
                center = c
            ),
            radius = r * 0.98f,
            center = c,
            style = Stroke(width = if (compact) 1.25.dp.toPx() else 2.5.dp.toPx())
        )

        // Angular armor petals surrounding the vortex.
        val armor = Path()
        for (i in 0..11) {
            val angle = (i * 30.0 - 90.0) * PI / 180.0
            val radius = r * if (i % 2 == 0) 1.06f else 0.88f
            val point = Offset(
                c.x + cos(angle).toFloat() * radius,
                c.y + sin(angle).toFloat() * radius
            )
            if (i == 0) armor.moveTo(point.x, point.y) else armor.lineTo(point.x, point.y)
        }
        armor.close()
        rotate(rotation * 0.22f, pivot = c) {
            drawPath(
                armor,
                brush = Brush.linearGradient(listOf(steel, blue, violet, steel)),
                style = Stroke(
                    width = if (compact) 1.0.dp.toPx() else 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            )
        }

        // Three separate orbit rails create the gyroscopic silhouette.
        rotate(rotation, pivot = c) {
            drawArc(
                color = steel.copy(alpha = 0.78f),
                startAngle = 204f,
                sweepAngle = 118f,
                useCenter = false,
                topLeft = Offset(c.x - r * 1.16f, c.y - r * 0.55f),
                size = Size(r * 2.32f, r * 1.1f),
                style = Stroke(if (compact) 1.dp.toPx() else 2.dp.toPx())
            )
            drawArc(
                color = cyan.copy(alpha = 0.88f),
                startAngle = 18f,
                sweepAngle = 146f,
                useCenter = false,
                topLeft = Offset(c.x - r * 1.08f, c.y - r * 0.63f),
                size = Size(r * 2.16f, r * 1.26f),
                style = Stroke(if (compact) 0.9.dp.toPx() else 1.7.dp.toPx())
            )
        }
        rotate(-rotation * 0.72f, pivot = c) {
            drawArc(
                color = violet.copy(alpha = 0.9f),
                startAngle = 82f,
                sweepAngle = 196f,
                useCenter = false,
                topLeft = Offset(c.x - r * 0.92f, c.y - r * 0.92f),
                size = Size(r * 1.84f, r * 1.84f),
                style = Stroke(if (compact) 1.dp.toPx() else 2.dp.toPx())
            )
        }

        // The inward spiral is the visual signature of selected Orb #10.
        for (arm in 0..2) {
            val spiral = Path()
            for (step in 0..100) {
                val t = step / 100f
                val angle = t * (PI * 4.8) + (arm * PI * 2.0 / 3.0) +
                    (rotation * PI / 180.0) * (if (arm % 2 == 0) 1.0 else -0.72)
                val radius = r * (0.79f - 0.70f * t)
                val point = Offset(
                    c.x + cos(angle).toFloat() * radius,
                    c.y + sin(angle).toFloat() * radius
                )
                if (step == 0) spiral.moveTo(point.x, point.y) else spiral.lineTo(point.x, point.y)
            }
            drawPath(
                spiral,
                brush = Brush.sweepGradient(listOf(cyan, blue, violet, purple, steel, cyan), center = c),
                style = Stroke(
                    width = (if (compact) 1.25f else 3.0f) * pulse * density,
                    cap = StrokeCap.Round
                )
            )
            if (!compact) {
                drawPath(
                    spiral,
                    color = violet.copy(alpha = 0.16f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Bright quantum nucleus and central depth.
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFF6FBFF), cyan, violet, Color(0xFF140A39)),
                center = Offset(c.x - r * 0.08f, c.y - r * 0.10f),
                radius = r * 0.43f
            ),
            radius = r * 0.31f * pulse,
            center = c
        )
        drawCircle(Color.White.copy(alpha = 0.82f), radius = r * 0.035f, center = Offset(c.x - r * 0.1f, c.y - r * 0.12f))
    }
}
