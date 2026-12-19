package com.deadshot.ai

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** Resolution-independent animated energy orb; supports IDLE, LISTENING, THINKING, SPEAKING and ERROR. */
@Composable
fun DeadshotOrb(state: String = "IDLE", compact: Boolean = false, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label="deadshot-orb")
    val s=state.uppercase()
    val listen=s.contains("LISTEN"); val think=s.contains("THINK")||s.contains("PROCESS")||s.contains("GENERAT")||s.contains("EXECUT")
    val speak=s.contains("SPEAK"); val error=s.contains("ERROR")
    val speed=when { think->1450; listen->2400; speak->1800; error->4200; else->7600 }
    val spin by t.animateFloat(0f,360f,infiniteRepeatable(tween(speed,easing=LinearEasing)),label="spin")
    val reverse by t.animateFloat(360f,0f,infiniteRepeatable(tween((speed*1.6f).toInt(),easing=LinearEasing)),label="reverse")
    val pulse by t.animateFloat(.94f,if(listen||speak)1.07f else 1.025f,infiniteRepeatable(tween(if(think)520 else 1250),RepeatMode.Reverse),label="pulse")
    val wave by t.animateFloat(.12f,1f,infiniteRepeatable(tween(if(listen||speak)460 else 1400),RepeatMode.Reverse),label="wave")
    val cyan=when { error->Color(0xFFFF5270);listen->Color(0xFF4CFFDB);speak->Color(0xFF8BEAFF);else->Color(0xFF36CFFF) }
    val violet=if(error)Color(0xFFFF3B8D) else Color(0xFFB34CFF)
    Canvas(modifier.size(if(compact)54.dp else 244.dp)) {
        val c=Offset(size.width/2,size.height/2); val r=size.minDimension*.38f*pulse; val glow=r*1.6f
        drawCircle(Brush.radialGradient(listOf(cyan.copy(alpha=.34f),violet.copy(alpha=.2f),Color.Transparent),c,glow),glow,c)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF244E7C),Color(0xFF071326),Color(0xFF020713)),c,r*1.1f),r,c)
        drawCircle(cyan.copy(alpha=.5f),r*1.12f,c,style=Stroke(size.minDimension*.008f))
        drawCircle(violet.copy(alpha=.35f),r*1.25f,c,style=Stroke(size.minDimension*.004f))
        rotate(spin,pivot=c) {
            repeat(6) { i -> rotate(i*60f,pivot=c) {
                val p=Path().apply {
                    moveTo(c.x-r*.12f,c.y-r*.2f)
                    cubicTo(c.x+r*.02f,c.y-r*.9f,c.x+r*.62f,c.y-r*.88f,c.x+r*.8f,c.y-r*.42f)
                    cubicTo(c.x+r*.5f,c.y-r*.56f,c.x+r*.28f,c.y-r*.26f,c.x+r*.12f,c.y+r*.02f)
                    cubicTo(c.x-r*.02f,c.y-r*.1f,c.x-r*.08f,c.y-r*.16f,c.x-r*.12f,c.y-r*.2f); close()
                }
                drawPath(p,Brush.linearGradient(listOf(Color(0xFFEAF8FF),cyan,Color(0xFF456B9B),violet),Offset(c.x-r,c.y-r),Offset(c.x+r,c.y+r)))
                drawPath(p,Color.White.copy(alpha=.38f),style=Stroke(size.minDimension*.003f))
            } }
        }
        rotate(reverse,pivot=c) {
            drawArc(cyan.copy(alpha=.9f),205f,105f,false,Offset(c.x-r*1.35f,c.y-r*.47f),Size(r*2.7f,r*.94f),style=Stroke(size.minDimension*.009f))
            drawArc(violet.copy(alpha=.8f),18f,112f,false,Offset(c.x-r*1.42f,c.y-r*.55f),Size(r*2.84f,r*1.1f),style=Stroke(size.minDimension*.006f))
        }
        repeat(18) { i ->
            val a=i/18.0*Math.PI*2; val inner=r*1.31f
            val outer=inner+r*(.06f+wave*(if(listen||speak).24f else .08f))*(.45f+.55f*kotlin.math.abs(sin(a*3+spin*.025f)).toFloat())
            drawLine(if(i%3==0)violet.copy(alpha=.85f) else cyan.copy(alpha=.85f),
                Offset(c.x+cos(a).toFloat()*inner,c.y+sin(a).toFloat()*inner),
                Offset(c.x+cos(a).toFloat()*outer,c.y+sin(a).toFloat()*outer),size.minDimension*.008f)
        }
        val core=r*(if(think).24f else .2f)
        drawCircle(Brush.radialGradient(listOf(Color.White,cyan,Color(0xFF1B70FF),violet.copy(alpha=.4f),Color.Transparent),c,core*2.8f),core*2.8f,c)
        drawCircle(Color.White,core*.62f,c)
    }
}
