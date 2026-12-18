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

/** Home background direction #6: moonlit hooded sentinel, blue night cliffs and luminous path. */
@Composable
private fun DeadshotBackground(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(brush = Brush.verticalGradient(
            0f to Color(0xFF020817), 0.38f to Color(0xFF061A3C),
            0.78f to Color(0xFF071B3A), 1f to Color(0xFF020612), endY = h
        ))
        for (i in 0..105) {
            val x = ((i * 79) % 997) / 997f * w
            val y = ((i * 137 + 17) % 997) / 997f * h * 0.72f
            drawCircle(if (i % 4 == 0) DViolet.copy(alpha=.48f) else DCyan.copy(alpha=.35f),
                radius = (if (i % 11 == 0) 1.6f else .7f) * density, center = Offset(x,y))
        }
        val moon = Offset(w*.5f,h*.235f)
        val mr = minOf(w*.34f,h*.19f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF8BCBFF).copy(alpha=.45f),Color(0xFF2869C5).copy(alpha=.23f),Color.Transparent),moon,mr*1.42f),mr*1.42f,moon)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF8DBDFF),Color(0xFF345DAB),Color(0xFF12264E)),moon,mr),mr,moon)
        for(i in 0..7){
            val a=i*.82f
            val cx=moon.x+kotlin.math.cos(a.toDouble()).toFloat()*mr*.55f
            val cy=moon.y+kotlin.math.sin(a.toDouble()).toFloat()*mr*.55f
            drawCircle(Color(0xFF243F79).copy(alpha=.30f),mr*(.07f+(i%3)*.025f),Offset(cx,cy))
        }
        drawCircle(DCyan.copy(alpha=.5f),mr,moon,style=Stroke(1.3.dp.toPx()))
        val hood=Path().apply{
            moveTo(w*.39f,h*.34f); cubicTo(w*.39f,h*.255f,w*.445f,h*.225f,w*.5f,h*.22f)
            cubicTo(w*.57f,h*.23f,w*.62f,h*.29f,w*.62f,h*.36f)
            lineTo(w*.58f,h*.405f); lineTo(w*.56f,h*.45f); lineTo(w*.64f,h*.49f)
            cubicTo(w*.72f,h*.55f,w*.79f,h*.66f,w*.87f,h*.78f)
            cubicTo(w*.72f,h*.76f,w*.62f,h*.73f,w*.5f,h*.72f)
            cubicTo(w*.36f,h*.73f,w*.23f,h*.77f,w*.12f,h*.79f)
            cubicTo(w*.22f,h*.63f,w*.29f,h*.53f,w*.39f,h*.48f)
            lineTo(w*.44f,h*.44f); lineTo(w*.42f,h*.40f); close()
        }
        drawPath(hood,Brush.verticalGradient(listOf(Color(0xFF101A32),Color(0xFF030915)),startY=h*.23f,endY=h*.78f))
        val face=Path().apply{moveTo(w*.445f,h*.34f);lineTo(w*.5f,h*.285f);lineTo(w*.555f,h*.34f);lineTo(w*.535f,h*.405f);lineTo(w*.5f,h*.43f);lineTo(w*.465f,h*.405f);close()}
        drawPath(face,Color(0xFF020713))
        val left=Path().apply{moveTo(0f,h*.47f);lineTo(w*.08f,h*.52f);lineTo(w*.15f,h*.60f);lineTo(w*.19f,h*.72f);lineTo(w*.10f,h*.82f);lineTo(0f,h*.77f);close()}
        val right=Path().apply{moveTo(w,h*.45f);lineTo(w*.91f,h*.54f);lineTo(w*.84f,h*.65f);lineTo(w*.82f,h*.77f);lineTo(w*.93f,h*.84f);lineTo(w,h*.78f);close()}
        drawPath(left,Color(0xFF030B1B));drawPath(right,Color(0xFF030B1B))
        // Futuristic skyline framing the sentinel and the Orb, replacing the old cliff/water mood.
        val towerXs = listOf(.015f, .075f, .145f, .205f, .785f, .855f, .925f)
        towerXs.forEachIndexed { index, x ->
            val tw = if (index % 2 == 0) .055f else .038f
            val top = when (index % 3) { 0 -> .30f; 1 -> .39f; else -> .46f }
            val tower = Path().apply {
                moveTo(w*x, h*.78f); lineTo(w*x, h*top)
                lineTo(w*(x+tw*.34f), h*(top-.035f))
                lineTo(w*(x+tw*.68f), h*top); lineTo(w*(x+tw), h*(top+.025f))
                lineTo(w*(x+tw), h*.78f); close()
            }
            drawPath(tower, Brush.verticalGradient(
                listOf(Color(0xFF15345D), Color(0xFF050D20)), startY=h*top, endY=h*.79f
            ))
            for (row in 0..7) {
                val wy = h*(top+.045f+row*.045f)
                if (wy < h*.77f) {
                    drawLine(DCyan.copy(alpha=.26f), Offset(w*(x+.012f),wy),
                        Offset(w*(x+tw-.012f),wy), .7.dp.toPx())
                }
            }
            drawLine(DViolet.copy(alpha=.32f), Offset(w*(x+tw*.5f),h*(top-.035f)),
                Offset(w*(x+tw*.5f),h*.78f), 1.dp.toPx())
        }
        // Holographic circular landing platform beneath the Orb.
        drawOval(Color(0xAA168DFF), Offset(w*.13f,h*.805f), Size(w*.74f,h*.085f), style=Stroke(2.dp.toPx()))
        drawOval(Color(0x885E55FF), Offset(w*.20f,h*.82f), Size(w*.60f,h*.065f), style=Stroke(1.4.dp.toPx()))
        drawOval(Color(0xFF071B35), Offset(w*.24f,h*.825f), Size(w*.52f,h*.07f))
        drawOval(DCyan.copy(alpha=.75f), Offset(w*.28f,h*.842f), Size(w*.44f,h*.025f), style=Stroke(1.5.dp.toPx()))
        drawLine(DCyan.copy(alpha=.28f),Offset(0f,h*.79f),Offset(w,h*.79f),1.dp.toPx())
        for(i in 0..10){
            val y=h*(.82f+i*.014f)
            drawLine(Color(0xFF1C5A9C).copy(alpha=.16f),Offset(w*.5f-w*.45f*(i/11f),y),Offset(w*.5f+w*.45f*(i/11f),y),.8.dp.toPx())
        }
        drawCircle(DViolet.copy(alpha=.18f),w*.30f,Offset(w*.5f,h*.91f),style=Stroke(1.dp.toPx()))
        drawLine(DCyan.copy(alpha=.55f),Offset(w*.5f,h*.78f),Offset(w*.5f,h),1.dp.toPx())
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
                    Text("YOUR ULTIMATE AI ASSISTANT", color = DCyan, fontSize = 8.sp, letterSpacing = 1.45.sp)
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
                        Text("DEADSHOT SYSTEM STATUS", color = DCyan, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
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
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) { Text("Tap to Talk", fontSize = 15.sp, fontWeight = FontWeight.Bold); Text("Speak • Ask • Create", fontSize = 10.sp, color = Color(0xFFBFEFFF)) }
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
