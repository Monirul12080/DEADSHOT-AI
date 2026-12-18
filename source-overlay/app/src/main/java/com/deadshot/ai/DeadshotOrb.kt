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
    val listening = state.contains("LISTEN", ignoreCase = true)
    val thinking = state.contains("THINK", ignoreCase = true) ||
        state.contains("GENERAT", ignoreCase = true) ||
        state.contains("EXECUT", ignoreCase = true)
    val speaking = state.contains("SPEAK", ignoreCase = true)
    val error = state.contains("ERROR", ignoreCase = true)
    val targetScale = when {
        speaking -> 1.055f
        listening -> 1.035f
        thinking -> 1.045f
        error -> 1.008f
        else -> 1.018f
    }
    val pulseDuration = when {
        speaking -> 420
        listening -> 980
        thinking -> 620
        error -> 1_250
        else -> 1_900
    }
    val pulse by motion.animateFloat(
        initialValue = if (speaking) 1.01f else 0.975f,
        targetValue = targetScale,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = pulseDuration, easing = LinearEasing),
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
                scaleY = pulse,
                alpha = if (error) 0.9f else 1f
            },
        contentScale = ContentScale.Fit
    )
}
