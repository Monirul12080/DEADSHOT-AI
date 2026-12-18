package com.deadshot.ai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DText = Color(0xFFF0F6FF)
private val DMuted = Color(0xFFB7C8E8)
private val DCyan = Color(0xFF57DFFF)
private val DViolet = Color(0xFF9B62FF)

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
        drawLine(DCyan.copy(alpha=.28f),Offset(0f,h*.79f),Offset(w,h*.79f),1.dp.toPx())
        for(i in 0..10){
            val y=h*(.82f+i*.014f)
            drawLine(Color(0xFF1C5A9C).copy(alpha=.16f),Offset(w*.5f-w*.45f*(i/11f),y),Offset(w*.5f+w*.45f*(i/11f),y),.8.dp.toPx())
        }
        drawCircle(DViolet.copy(alpha=.18f),w*.30f,Offset(w*.5f,h*.91f),style=Stroke(1.dp.toPx()))
        drawLine(DCyan.copy(alpha=.55f),Offset(w*.5f,h*.78f),Offset(w*.5f,h),1.dp.toPx())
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
    val ready = runtime.brain.health().canGenerateModelResponses
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF020817))) {
        DeadshotBackground(Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color(0x22020817), .55f to Color(0x16020817), 1f to Color(0x55020817)
        )))
        Column(
            Modifier.align(Alignment.TopCenter).padding(top=maxHeight*.405f),
            horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(3.dp)
        ) {
            Text("DEADSHOT AI",color=DText,fontSize=27.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=1.1.sp)
            Text("Your Ultimate AI Assistant",color=DMuted,fontSize=13.sp,fontWeight=FontWeight.Medium)
        }
        Box(
            Modifier.align(Alignment.TopCenter).padding(top=maxHeight*.46f),
            contentAlignment=Alignment.Center
        ) {
            DeadshotOrb(state=if(ready) "READY" else "STANDBY")
        }
        Surface(
            modifier=Modifier.align(Alignment.TopCenter).padding(top=maxHeight*.825f)
                .width(196.dp).height(52.dp).clickable(onClick=onChat),
            color=Color(0xE9081B42),shape=RoundedCornerShape(30.dp),
            border=androidx.compose.foundation.BorderStroke(1.5.dp,DCyan.copy(alpha=.88f)),
            shadowElevation=12.dp
        ) {
            Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
                Text("🎙",fontSize=19.sp)
                Spacer(Modifier.width(10.dp))
                Text("Tap to Talk",color=DText,fontSize=15.sp,fontWeight=FontWeight.SemiBold)
            }
        }
    }
}
