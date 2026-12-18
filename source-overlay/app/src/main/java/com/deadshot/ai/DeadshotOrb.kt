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

internal data class OrbMotionProfile(
    val initialScale: Float,
    val targetScale: Float,
    val durationMillis: Int,
    val alpha: Float,
)

internal fun orbMotionProfile(state: String): OrbMotionProfile {
    val normalized = state.trim().uppercase()
    return when {
        normalized.contains("ERROR") ->
            OrbMotionProfile(0.985f, 1.008f, 1_250, 0.90f)
        normalized.contains("SPEAK") ->
            OrbMotionProfile(1.010f, 1.055f, 420, 1.00f)
        normalized.contains("LISTEN") ->
            OrbMotionProfile(0.985f, 1.035f, 980, 1.00f)
        normalized.contains("THINK") || normalized.contains("GENERAT") || normalized.contains("EXECUT") ->
            OrbMotionProfile(0.975f, 1.045f, 620, 1.00f)
        else ->
            OrbMotionProfile(0.975f, 1.018f, 1_900, 1.00f)
    }
}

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
    val profile = remember(state) { orbMotionProfile(state) }
    val motion = rememberInfiniteTransition(label = "deadshot-selected-orb")
    val pulse by motion.animateFloat(
        initialValue = profile.initialScale,
        targetValue = profile.targetScale,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = profile.durationMillis, easing = LinearEasing),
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
                alpha = profile.alpha
            },
        contentScale = ContentScale.Fit
    )
}
