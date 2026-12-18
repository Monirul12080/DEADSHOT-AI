package com.deadshot.ai

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

/** Exact user-selected Orb #10, positioned in the centre-lower focal point of Home design #6. */
@Composable
fun DeadshotOrb(state: String = "READY", compact: Boolean = false, modifier: Modifier = Modifier) {
    val motion = rememberInfiniteTransition(label = "deadshot-selected-orb")
    val thinking = state.contains("THINK", true) || state.contains("GENERAT", true) || state.contains("EXECUT", true)
    val pulse by motion.animateFloat(
        initialValue = .975f,
        targetValue = if (thinking) 1.045f else 1.018f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (thinking) 620 else 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "selected-orb-pulse"
    )
    val imageSize = if (compact) modifier.size(54.dp) else modifier.width(250.dp).height(270.dp)
    Image(
        painter = painterResource(R.drawable.deadshot_orb10),
        contentDescription = "DEADSHOT AI Orb #10",
        modifier = imageSize.graphicsLayer { scaleX=pulse; scaleY=pulse },
        contentScale = ContentScale.Fit
    )
}
