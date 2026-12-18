package com.deadshot.ai

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

/**
 * Displays the user's exact selected Orb #10 artwork.
 * A subtle state-aware pulse keeps it alive without changing the artwork.
 */
@Composable
fun DeadshotOrb(
    state: String = "READY",
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val motion = rememberInfiniteTransition(label = "deadshot-selected-orb")
    val thinking = state.contains("THINK", ignoreCase = true) ||
        state.contains("GENERAT", ignoreCase = true) ||
        state.contains("EXECUT", ignoreCase = true)
    val pulse by motion.animateFloat(
        initialValue = 0.975f,
        targetValue = if (thinking) 1.045f else 1.018f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (thinking) 620 else 1900,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "selected-orb-pulse"
    )

    Image(
        painter = painterResource(id = R.drawable.deadshot_orb10),
        contentDescription = "DEADSHOT selected AI Orb #10",
        modifier = modifier
            .size(if (compact) 54.dp else 202.dp)
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            },
        contentScale = ContentScale.Fit
    )
}
