package com.bloqade.app.ui.analytics

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.bloqade.app.domain.*
import com.bloqade.app.ui.theme.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

@Composable
internal fun Knob(selected: Int, modifier: Modifier, choose: (Int) -> Unit) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val pointer by animateFloatAsState((selected-1)*48f,spring(.72f,480f),label="Detent")
    val latest by rememberUpdatedState(choose)
    BoxWithConstraints(modifier) {
        val side = minOf(maxWidth*.64f,maxHeight*.71f)
        val iconSize = maxWidth*.33f
        listOf("Bar graph","Line graph","Donut chart").forEachIndexed { i,label ->
            Box(Modifier.align(Alignment.TopCenter).offset(x=iconSize*(i-1),y=if(i==1) 0.dp else maxHeight*.17f)
                .size(iconSize).semantics { contentDescription=label; this.selected=i==selected }
                .clickable { choose(i) },contentAlignment=Alignment.Center) {
                Canvas(Modifier.size(iconSize*.47f)) {
                    val color=if(selected==i) amber else muted
                    val u=size.width/20
                    when(i) {
                        0 -> repeat(4) {
                            drawLine(color,Offset((2+it*5)*u,17*u),Offset((2+it*5)*u,(14-it*3)*u),2.8f*u,StrokeCap.Round)
                        }
                        1 -> {
                            val points=listOf(Offset(u,15*u),Offset(8*u,7*u),Offset(13*u,12*u),Offset(19*u,4*u))
                            points.zipWithNext().forEach { (a,b) -> drawLine(color,a,b,2*u) }
                            points.forEach { drawCircle(color,2.2f*u,it) }
                        }
                        else -> {
                            drawArc(color,-87f,83f,false,Offset(2*u,2*u),Size(16*u,16*u),style=Stroke(3.6f*u))
                            drawArc(color,3f,264f,false,Offset(2*u,2*u),Size(16*u,16*u),style=Stroke(3.6f*u))
                        }
                    }
                }
            }
        }
        Canvas(Modifier.align(Alignment.BottomCenter).size(side).semantics { contentDescription="Rotate chart selector" }
            .pointerInput(Unit) {
                var previous=0f
                fun angle(p: Offset) = atan2(p.x-size.width/2f,size.height/2f-p.y)*180f/PI.toFloat()
                detectDragGestures(onDragStart={ previous=angle(it); drag=pointer },
                    onDragEnd={ drag=null },onDragCancel={ drag=null }) { change,_ ->
                    change.consume()
                    val a=angle(change.position)
                    val delta=(a-previous+540f)%360f-180f
                    previous=a
                    val value=((drag ?: pointer)+delta).coerceIn(-48f,48f)
                    drag=value
                    latest((value/48f).roundToInt()+1)
                }
            }) {
            drawCircle(QuickGrey.tile)
            drawCircle(QuickGrey.outline,style=Stroke(1.dp.toPx()))
            rotate(drag ?: pointer) {
                drawLine(amber,Offset(center.x,3.dp.toPx()),Offset(center.x,size.height*.25f),
                    3.dp.toPx(),StrokeCap.Round)
            }
        }
    }
}

internal fun axisStep(ms: Long): Long {
    val half = ms/120000.0
    return (listOf(1,2,5,10,15,30,60,90,120,180,240,360,480,600,720).firstOrNull { it>=half }
        ?: (ceil(half/60)*60).toInt())*60000L
}

private fun scaleLabel(ms: Long, hours: Boolean) = when {
    ms==0L -> if(hours) "0h" else "0m"
    ms%3600000L==0L -> "${ms/3600000}h"
    ms>3600000L -> "${ms/3600000.0}h"
    else -> "${ms/60000}m"
}

@Composable
internal fun Chart(kind: Int,mode: RangeMode,data: Report,zone: ZoneId) {
    val density=LocalDensity.current
    val points=data.values
    val step=axisStep(points.maxOrNull() ?: 0L)
    val text=remember(density) { android.graphics.Paint(1).apply {
        typeface=android.graphics.Typeface.MONOSPACE
        color=ink.toArgb()
        textSize=with(density){12.sp.toPx()}
        textAlign=android.graphics.Paint.Align.CENTER
    } }
    val labels=remember(data,mode,zone) {
        points.indices.map { i -> when(mode) {
            RangeMode.Day -> data.first.atStartOfDay(zone).plusHours(i.toLong()).format(DateTimeFormatter.ofPattern("HH:mm"))
            RangeMode.Week -> data.first.plusDays(i.toLong()).fmt("EEE")
            RangeMode.Month -> (i+1).toString()
        } }
    }
    var index by remember(data,kind,mode) { mutableIntStateOf(-1) }
    val completed=data.completed
    val early=data.sessions-completed
    val fraction=if(data.sessions==0) 0f else completed.toFloat()/data.sessions
    val pad=with(density) { 34.dp.toPx() }
    BoxWithConstraints(Modifier.fillMaxSize().semantics {
        contentDescription=if(kind==2) "$completed completed, $early ended early"
        else labels.indices.joinToString { "${labels[it]} ${points[it]/60000} minutes" }
        val count = if (kind == 2) 2 else points.size
        if (index in 0 until count) stateDescription = if (kind == 2) {
            if (index == 0) "$completed completed" else "$early ended early"
        } else "${labels[index]}, ${points[index]/60000} minutes"
        if (count > 0) customActions = listOf(
            CustomAccessibilityAction("Next value") { index = (index + 1) % count; true },
            CustomAccessibilityAction("Previous value") {
                index = if (index <= 0) count - 1 else index - 1
                true
            }
        )
    }.pointerInput(data,kind,mode) {
        awaitEachGesture {
            val down=awaitFirstDown()
            down.consume()
            fun inspect(p: Offset) {
                index=if(kind==2) {
                    val x=size.width*.235f
                    if(p.x>2*x) { if(p.y<size.height/2) 0 else 1 }
                    else if ((atan2(p.y-size.height/2,p.x-x)*180f/PI.toFloat()+450f)%360f < fraction*360f) 0 else 1
                } else (p.x/(size.width-pad)*points.size).toInt().coerceIn(points.indices)
            }
            inspect(down.position)
            do {
                val event=awaitPointerEvent()
                event.changes.forEach { if(it.pressed) inspect(it.position); it.consume() }
            } while(event.changes.any { it.pressed })
        }
    }) {
        val width=maxWidth
        val factor=width.value/340f
        if (kind==2) {
            Box(Modifier.align(Alignment.CenterStart).width(width*.47f).fillMaxHeight(),contentAlignment=Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val radius=size.minDimension*.409f
                    val stroke=radius*.34f
                    drawCircle(if(data.sessions==0) QuickGrey.outline else muted,radius,style=Stroke(stroke))
                    if(completed>0) drawArc(amber,-90f,360f*fraction,false,
                        center-Offset(radius,radius),Size(radius*2,radius*2),style=Stroke(stroke))
                    if(completed>0 && early>0) for(a in listOf(0f,360f*fraction)) rotate(a) {
                        drawLine(Color.Black,center-Offset(0f,radius-stroke/2),center-Offset(0f,radius+stroke/2),1.5.dp.toPx())
                    }
                }
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Type(when(index){0->completed;1->early;else->data.sessions}.toString(),32*factor,bold=true)
                    Type(when(index){0->"Completed";1->"Early";else->"Sessions"},12*factor,muted)
                }
            }
            Column(Modifier.align(Alignment.CenterEnd).width(width*.49f),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                listOf("Completed" to completed,"Ended early" to early).forEachIndexed { i,(label,count) ->
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Canvas(Modifier.size(10.dp)) { drawCircle(if(i==0) amber else muted) }
                        Spacer(Modifier.width(6.dp))
                        Type(label,12.5f*factor,if(index==i) amber else ink,modifier=Modifier.weight(1f))
                        Type(count.toString(),13*factor)
                    }
                }
            }
        } else {
            Canvas(Modifier.fillMaxSize()) {
                val graph=size.width-pad
                val top=12.dp.toPx()
                val bottom=size.height-28.dp.toPx()
                val unit=graph/points.size
                fun point(i: Int)=Offset(unit*(i+.5f),bottom-(bottom-top)*(points[i].toFloat()/(2*step)))
                val canvas=drawContext.canvas.nativeCanvas
                for(k in 0..2) {
                    val y=bottom-(bottom-top)*k/2
                    drawLine(line,Offset(0f,y),Offset(graph,y),1.dp.toPx())
                    canvas.drawText(scaleLabel(step*k,step>=3600000),graph+pad*.53f,y+text.textSize*.34f,text)
                }
                val path=Path()
                points.indices.forEach { i ->
                    val p=point(i)
                    val show=when(mode) {
                        RangeMode.Week -> true
                        RangeMode.Day -> i%6==0 && i<=18
                        RangeMode.Month -> i==0 || (i+1)%5==0
                    }
                    if(show) canvas.drawText(labels[i],p.x.coerceIn(text.textSize*1.5f,graph-text.textSize),
                        size.height-6.dp.toPx(),text)
                    if(kind==0 && points[i]>0) {
                        val bar=unit*.74f
                        val h=bottom-p.y
                        drawRoundRect(if(i==index) ink else amber, Offset(p.x-bar/2,p.y),Size(bar,h),
                            CornerRadius(min(bar*.16f,h/2)))
                        var y=bottom-5.dp.toPx()
                        while(y>p.y+4.dp.toPx()) {
                            drawLine(Color.Black,Offset(p.x-bar*.36f,y),Offset(p.x+bar*.36f,y),.9.dp.toPx())
                            y-=5.6.dp.toPx()
                        }
                    }
                    if(kind==1) {
                        if(i==0) path.moveTo(p.x,p.y) else {
                            val prev=point(i-1)
                            path.cubicTo(prev.x+unit*.42f,prev.y,p.x-unit*.42f,p.y,p.x,p.y)
                        }
                    }
                }
                if(kind==1 && data.total>0) {
                    drawPath(path,amber,style=Stroke(2.dp.toPx()))
                    points.indices.forEach { i ->
                        val r=min(unit*.32f,4.dp.toPx())
                        drawCircle(if(index==i) ink else amber,r,point(i))
                        drawCircle(Color.Black,r*.54f,point(i))
                    }
                }
            }
            if(index>=0) {
                val ms=points[index]
                Type("${labels[index]}  ${ms/3600000}h ${ms/60000%60}m ${ms/1000%60}s",12f,ink,
                    modifier=Modifier.align(Alignment.TopCenter).background(QuickGrey.tile,capsule).padding(7.dp))
            } else if (data.total==0L) Type("No focus time",14f,muted,
                modifier=Modifier.align(Alignment.Center).background(Color.Black).padding(6.dp))
        }
    }
}
