package com.deadshot.ai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DText = Color(0xFFEAF4FF)
private val DMuted = Color(0xFF9BB2CC)
private val DCyan = Color(0xFF57DFFF)
private val DViolet = Color(0xFF9B62FF)
private val DPanel = Color(0xC809172B)
private val DLine = Color(0xFF28527A)

/** Holographic Earth control-room background, rendered natively for low memory use. */
@Composable
private fun DeadshotBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color(0xFF030817),
                0.48f to Color(0xFF07152A),
                1f to Color(0xFF020610),
                endY = h
            )
        )

        // Distant stars and data particles.
        for (i in 0..86) {
            val x = ((i * 83) % 997) / 997f * w
            val y = ((i * 149 + 23) % 479) / 479f * h * 0.57f
            val radius = if (i % 9 == 0) 1.7f else 0.75f
            drawCircle(
                color = (if (i % 3 == 0) DViolet else DCyan).copy(alpha = if (i % 5 == 0) 0.65f else 0.24f),
                radius = radius * density,
                center = Offset(x, y)
            )
        }

        // Holographic planet / Earth selected as background concept #6.
        val earth = Offset(w * 0.5f, h * 0.285f)
        val er = minOf(w * 0.39f, h * 0.145f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF2A9CEB).copy(alpha = 0.26f), Color(0xFF0A4D91).copy(alpha = 0.23f), Color.Transparent),
                center = earth,
                radius = er * 1.55f
            ),
            radius = er * 1.55f,
            center = earth
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF153D68), Color(0xFF07172C), Color(0xFF020A16)),
                center = Offset(earth.x - er * 0.28f, earth.y - er * 0.32f),
                radius = er * 1.32f
            ),
            radius = er,
            center = earth
        )
        drawCircle(
            color = DCyan.copy(alpha = 0.78f),
            radius = er,
            center = earth,
            style = Stroke(width = 1.25.dp.toPx())
        )
        drawCircle(
            color = DViolet.copy(alpha = 0.42f),
            radius = er * 1.08f,
            center = earth,
            style = Stroke(width = 0.8.dp.toPx())
        )

        // Glowing continental network shapes.
        val continentA = Path().apply {
            moveTo(earth.x - er * 0.78f, earth.y - er * 0.20f)
            cubicTo(earth.x - er * 0.55f, earth.y - er * 0.72f, earth.x - er * 0.22f, earth.y - er * 0.58f, earth.x - er * 0.11f, earth.y - er * 0.23f)
            cubicTo(earth.x + er * 0.05f, earth.y - er * 0.06f, earth.x - er * 0.12f, earth.y + er * 0.18f, earth.x - er * 0.36f, earth.y + er * 0.12f)
            cubicTo(earth.x - er * 0.55f, earth.y + er * 0.46f, earth.x - er * 0.75f, earth.y + er * 0.27f, earth.x - er * 0.78f, earth.y - er * 0.20f)
            close()
        }
        val continentB = Path().apply {
            moveTo(earth.x + er * 0.10f, earth.y - er * 0.60f)
            cubicTo(earth.x + er * 0.38f, earth.y - er * 0.74f, earth.x + er * 0.78f, earth.y - er * 0.37f, earth.x + er * 0.63f, earth.y - er * 0.09f)
            cubicTo(earth.x + er * 0.54f, earth.y + er * 0.16f, earth.x + er * 0.39f, earth.y + er * 0.30f, earth.x + er * 0.19f, earth.y + er * 0.16f)
            cubicTo(earth.x + er * 0.04f, earth.y - er * 0.01f, earth.x + er * 0.18f, earth.y - er * 0.26f, earth.x + er * 0.10f, earth.y - er * 0.60f)
            close()
        }
        drawPath(continentA, Color(0xFF29C8FF).copy(alpha = 0.12f))
        drawPath(continentB, Color(0xFF816BFF).copy(alpha = 0.12f))
        drawPath(continentA, color = DCyan.copy(alpha = 0.36f), style = Stroke(width = 1.dp.toPx()))
        drawPath(continentB, color = DViolet.copy(alpha = 0.34f), style = Stroke(width = 1.dp.toPx()))

        // Orbital rings around Earth.
        rotate(-18f, pivot = earth) {
            drawArc(
                color = DCyan.copy(alpha = 0.64f),
                startAngle = 188f,
                sweepAngle = 164f,
                useCenter = false,
                topLeft = Offset(earth.x - er * 1.30f, earth.y - er * 0.36f),
                size = Size(er * 2.60f, er * 0.72f),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
        rotate(24f, pivot = earth) {
            drawArc(
                color = DViolet.copy(alpha = 0.55f),
                startAngle = 12f,
                sweepAngle = 190f,
                useCenter = false,
                topLeft = Offset(earth.x - er * 1.42f, earth.y - er * 0.48f),
                size = Size(er * 2.84f, er * 0.96f),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Control-room architecture framing the hologram.
        val horizon = h * 0.55f
        val panel = Path().apply {
            moveTo(0f, h * 0.16f); lineTo(w * 0.10f, h * 0.12f); lineTo(w * 0.10f, horizon)
            lineTo(0f, horizon + h * 0.045f)
        }
        val panelRight = Path().apply {
            moveTo(w, h * 0.16f); lineTo(w * 0.90f, h * 0.12f); lineTo(w * 0.90f, horizon)
            lineTo(w, horizon + h * 0.045f)
        }
        drawPath(panel, color = DCyan.copy(alpha = 0.28f), style = Stroke(width = 1.dp.toPx()))
        drawPath(panelRight, color = DViolet.copy(alpha = 0.28f), style = Stroke(width = 1.dp.toPx()))
        for (i in 0..5) {
            val x = w * (0.13f + i * 0.15f)
            drawLine(Color(0xFF235B91).copy(alpha = 0.22f), Offset(x, horizon), Offset(w * 0.5f + (x - w * 0.5f) * 1.65f, h), 0.8.dp.toPx())
        }
        for (i in 0..13) {
            val t = i / 13f
            val y = horizon + (h - horizon) * t * t
            drawLine(Color(0xFF245B90).copy(alpha = 0.20f + t * 0.11f), Offset(0f, y), Offset(w, y), 0.65.dp.toPx())
        }
        drawLine(DCyan.copy(alpha = 0.34f), Offset(w * 0.08f, horizon), Offset(w * 0.92f, horizon), 1.dp.toPx())
        drawCircle(DViolet.copy(alpha = 0.22f), radius = w * 0.24f, center = Offset(w * 0.5f, h * 0.90f), style = Stroke(width = 1.dp.toPx()))
    }
}

/** Logo #4: orbital eye / silver-blue-violet intelligence mark. */
@Composable
fun DeadshotLogoIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.43f
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFF17365E), Color(0xFF050A18), Color.Transparent), center = c, radius = r * 1.45f),
            radius = r * 1.45f,
            center = c
        )
        drawCircle(
            brush = Brush.sweepGradient(listOf(Color(0xFFEAF5FF), DCyan, DViolet, Color(0xFF2B5BFF), Color(0xFFEAF5FF)), center = c),
            radius = r,
            center = c,
            style = Stroke(width = size.minDimension * 0.045f)
        )
        rotate(-22f, pivot = c) {
            drawArc(Color(0xFFEAF5FF).copy(alpha = 0.94f), 202f, 126f, false, Offset(c.x - r * 0.88f, c.y - r * 0.54f), Size(r * 1.76f, r * 1.08f), style = Stroke(size.minDimension * 0.055f))
        }
        rotate(28f, pivot = c) {
            drawArc(DViolet, 18f, 160f, false, Offset(c.x - r * 0.95f, c.y - r * 0.68f), Size(r * 1.90f, r * 1.36f), style = Stroke(size.minDimension * 0.045f))
        }
        drawCircle(brush = Brush.radialGradient(listOf(Color.White, DCyan, Color(0xFF2454FF), DViolet.copy(alpha = 0.2f)), center = Offset(c.x - r * 0.08f, c.y - r * 0.09f), radius = r * 0.48f), radius = r * 0.24f, center = c)
        drawCircle(Color.White.copy(alpha = 0.9f), radius = size.minDimension * 0.025f, center = Offset(c.x - r * 0.09f, c.y - r * 0.12f))
    }
}

@Composable
fun DeadshotHomeScreen(
    runtime: DeadshotRuntime,
    onModules: () -> Unit,
    onChat: () -> Unit,
    onSetup: () -> Unit,
    onDevice: () -> Unit
) {
    val health = runtime.brain.health()
    val ready = health.canGenerateModelResponses
    val coreStatus = when {
        health.localModelReady && health.optionalOnlineModelReady -> "LOCAL CORE READY · ONLINE OPTIONAL"
        health.localModelReady -> "LOCAL CORE READY · OFFLINE"
        health.optionalOnlineModelReady -> "ONLINE CORE READY · LOCAL MODEL READY TO LOAD"
        else -> "CORE STANDBY · MODEL SETUP REQUIRED"
    }
    val statusColor = if (ready) Color(0xFF8CE4B2) else Color(0xFFFFC477)

    Box(Modifier.fillMaxSize().background(Color(0xFF040916))) {
        DeadshotBackground(Modifier.fillMaxSize())
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0x8D030817),
                    0.42f to Color(0x90030A18),
                    1f to Color(0xF5030712)
                )
            )
        )
        Column(
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 17.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                DeadshotLogoIcon(Modifier.size(47.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("DEADSHOT AI", color = DText, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.7.sp)
                    Text("PERSONAL AI BRAIN", color = DCyan, fontSize = 8.sp, letterSpacing = 2.1.sp)
                }
                Surface(
                    color = Color(0xB30B1D31),
                    shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF27749C))
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(6.dp).background(statusColor, CircleShape))
                        Text(if (ready) "READY" else "STANDBY", color = statusColor, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("YOUR COMMAND CENTER", color = DCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.1.sp)
                Text("One intelligence.\nEvery possibility.", color = DText, fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
                Text("Your AI system is ready for your direction.", color = DMuted, fontSize = 11.sp)
            }

            Box(Modifier.fillMaxWidth().height(222.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(brush = Brush.radialGradient(listOf(DViolet.copy(alpha = 0.23f), DCyan.copy(alpha = 0.08f), Color.Transparent), center = c, radius = size.minDimension * 0.49f), radius = size.minDimension * 0.49f, center = c)
                    drawCircle(color = DCyan.copy(alpha = 0.20f), radius = size.minDimension * 0.43f, center = c, style = Stroke(1.dp.toPx()))
                }
                DeadshotOrb(state = if (ready) "READY" else "STANDBY")
            }

            Surface(
                color = DPanel,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DLine)
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(Modifier.size(8.dp).background(statusColor, CircleShape))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("MASTER BRAIN STATUS", color = DCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Text(coreStatus, color = DText, fontSize = 9.sp)
                    }
                    Text("◈", color = DViolet, fontSize = 20.sp)
                }
            }

            Button(
                onClick = onChat,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF155BB8), contentColor = Color.White),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("TALK TO DEADSHOT", fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeActionTile("SKILLS & MODULES", "Explore system capabilities", "◈", onModules, Modifier.weight(1f))
                HomeActionTile("DEVICE STATUS", "Live phone diagnostics", "▣", onDevice, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeActionTile("AI CONNECTION", "Provider and model setup", "⌘", onSetup, Modifier.weight(1f))
                HomeActionTile("OPEN CHAT", "Continue your conversation", "◉", onChat, Modifier.weight(1f))
            }

            Text(
                "OWNER CONTROL  ·  ANDROID 11+  ·  LOCAL-FIRST ARCHITECTURE",
                color = DMuted,
                fontSize = 8.sp,
                letterSpacing = 0.65.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 5.dp)
            )
        }
    }
}

@Composable
private fun HomeActionTile(
    title: String,
    description: String,
    glyph: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = DPanel),
        shape = RoundedCornerShape(15.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, DLine)
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(glyph, color = DCyan, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(title, color = DText, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.45.sp)
            Text(description, color = DMuted, fontSize = 9.sp, lineHeight = 12.sp)
        }
    }
}
