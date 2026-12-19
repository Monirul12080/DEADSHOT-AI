package com.deadshot.ai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DText=Color(0xFFF0F6FF); private val DMuted=Color(0xFFB7C8E8)
private val DCyan=Color(0xFF57DFFF); private val DViolet=Color(0xFF9B62FF)
private val DPanel=Color(0xC809172B); private val DLine=Color(0xFF28527A)

@Composable private fun DeadshotBackground(modifier:Modifier=Modifier) {
    Canvas(modifier) {
        val w=size.width; val h=size.height
        drawRect(Brush.verticalGradient(0f to Color(0xFF020817),.34f to Color(0xFF061A3C),.76f to Color(0xFF071B3A),1f to Color(0xFF020612),endY=h))
        repeat(90) { i -> val x=((i*79)%997)/997f*w; val y=((i*137+17)%997)/997f*h*.74f
            drawCircle(if(i%4==0)DViolet.copy(alpha=.48f) else DCyan.copy(alpha=.35f),if(i%11==0)1.6f*density else .7f*density,Offset(x,y)) }
        val moon=Offset(w*.5f,h*.235f); val mr=minOf(w*.34f,h*.19f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF8BCBFF).copy(alpha=.45f),Color(0xFF2869C5).copy(alpha=.2f),Color.Transparent),moon,mr*1.42f),mr*1.42f,moon)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF8DBDFF),Color(0xFF345DAB),Color(0xFF07152B)),moon,mr),mr,moon)
        val hood=Path().apply { moveTo(w*.39f,h*.34f);cubicTo(w*.39f,h*.255f,w*.445f,h*.225f,w*.5f,h*.22f);cubicTo(w*.57f,h*.23f,w*.62f,h*.29f,w*.62f,h*.36f);lineTo(w*.58f,h*.405f);lineTo(w*.56f,h*.45f);lineTo(w*.64f,h*.49f);cubicTo(w*.72f,h*.55f,w*.79f,h*.66f,w*.87f,h*.78f);cubicTo(w*.72f,h*.76f,w*.62f,h*.73f,w*.5f,h*.72f);cubicTo(w*.36f,h*.73f,w*.23f,h*.77f,w*.12f,h*.79f);cubicTo(w*.22f,h*.63f,w*.29f,h*.53f,w*.39f,h*.48f);close() }
        drawPath(hood,Brush.verticalGradient(listOf(Color(0xFF172A50),Color(0xFF030915)),startY=h*.23f,endY=h*.78f))
        drawLine(DCyan.copy(alpha=.28f),Offset(0f,h*.79f),Offset(w,h*.79f),1.dp.toPx())
    }
}
@Composable fun DeadshotLogoIcon(modifier:Modifier=Modifier) {
    Canvas(modifier) { val c=Offset(size.width/2,size.height/2);val r=size.minDimension*.43f
        drawCircle(Brush.radialGradient(listOf(Color(0xFF17365E),Color(0xFF050A18),Color.Transparent),c,r*1.45f),r*1.45f,c)
        drawCircle(Brush.sweepGradient(listOf(Color.White,DCyan,DViolet,Color(0xFF2B5BFF),Color.White),c),r,c,style=Stroke(size.minDimension*.045f))
        drawCircle(Brush.radialGradient(listOf(Color.White,DCyan,Color(0xFF2454FF),DViolet.copy(alpha=.2f)),c,r*.48f),r*.24f,c)
    }
}
@Composable fun DeadshotHomeScreen(runtime:DeadshotRuntime,onModules:()->Unit,onChat:()->Unit,onSetup:()->Unit,onDevice:()->Unit) {
    val h=runtime.brain.health();val ready=h.canGenerateModelResponses
    val status=when { h.localModelReady&&h.optionalOnlineModelReady->"LOCAL BRAIN READY · CLOUD OPTIONAL";h.localModelReady->"LOCAL BRAIN READY · OFFLINE";h.optionalOnlineModelReady->"CLOUD CONNECTED · LOCAL MODEL NOT LOADED";else->"BRAIN STANDBY · DOWNLOAD MODEL" }
    val statusColor=if(ready)Color(0xFF36E89A) else Color(0xFFFFC477)
    Box(Modifier.fillMaxSize().background(Color(0xFF020817))) {
        DeadshotBackground(Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x33020817),.5f to Color(0x22020817),1f to Color(0x99020817))))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=16.dp,vertical=9.dp),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                Surface(onClick=onSetup,color=Color(0xB30B1D31),shape=CircleShape,border=androidx.compose.foundation.BorderStroke(1.dp,DCyan.copy(alpha=.8f))) {
                    Text("⚙",Modifier.padding(horizontal=12.dp,vertical=7.dp),color=DCyan,fontSize=20.sp)
                }
                Surface(color=Color(0xD0081D34),shape=RoundedCornerShape(16.dp),border=androidx.compose.foundation.BorderStroke(1.dp,DCyan.copy(alpha=.65f))) {
                    Column(Modifier.padding(horizontal=12.dp,vertical=7.dp)) {
                        Text(if(h.optionalOnlineModelReady)"● ONLINE" else "● LOCAL MODE",color=statusColor,fontSize=11.sp,fontWeight=FontWeight.Bold)
                        Text(if(h.localModelReady)"Qwen · Loaded" else "Master Brain · Not loaded",color=DText,fontSize=9.sp)
                    }
                }
            }
            Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(2.dp)) {
                Text("DEADSHOT AI",color=DText,fontSize=27.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=1.8.sp)
                Text("Y O U R   U L T I M A T E   A I   A S S I S T A N T",color=DMuted,fontSize=8.sp,fontWeight=FontWeight.SemiBold,letterSpacing=1.sp)
            }
            Box(Modifier.fillMaxWidth().heightIn(min=230.dp,max=340.dp),contentAlignment=Alignment.Center) {
                DeadshotOrb(state=if(ready)"IDLE" else "STANDBY",modifier=Modifier.size(250.dp))
            }
            Text(status,color=statusColor,fontSize=9.sp,fontWeight=FontWeight.Bold,letterSpacing=.5.sp)
            Surface(onClick=onChat,modifier=Modifier.fillMaxWidth().height(72.dp),color=Color(0xE6091630),
                shape=RoundedCornerShape(27.dp),border=androidx.compose.foundation.BorderStroke(1.6.dp,Brush.horizontalGradient(listOf(DCyan,DViolet)))) {
                Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
                    Text("🎙",fontSize=27.sp);Spacer(Modifier.width(12.dp))
                    Column { Text("Tap to Talk",color=Color.White,fontSize=19.sp,fontWeight=FontWeight.Bold);Text("Speak  ·  Ask  ·  Create",color=DCyan,fontSize=11.sp) }
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                HomeTile("MODULES","Skills & system","◈",onModules,Modifier.weight(1f))
                HomeTile("DEVICE","Phone status","▣",onDevice,Modifier.weight(1f))
                HomeTile("SETUP","Brain & cloud","⌘",onSetup,Modifier.weight(1f))
            }
            Text("OWNER CONTROL  ·  ANDROID 11+  ·  LOCAL-FIRST",color=DMuted,fontSize=8.sp,letterSpacing=.5.sp,modifier=Modifier.padding(bottom=4.dp))
        }
    }
}
@Composable private fun HomeTile(title:String,desc:String,glyph:String,click:()->Unit,modifier:Modifier=Modifier) {
    Card(onClick=click,modifier=modifier,colors=CardDefaults.cardColors(containerColor=DPanel),shape=RoundedCornerShape(14.dp),border=androidx.compose.foundation.BorderStroke(1.dp,DLine)) {
        Column(Modifier.fillMaxWidth().padding(9.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Text(glyph,color=DCyan,fontSize=17.sp,fontWeight=FontWeight.Bold);Text(title,color=DText,fontSize=9.sp,fontWeight=FontWeight.Bold)
            Text(desc,color=DMuted,fontSize=8.sp,lineHeight=11.sp)
        }
    }
}
