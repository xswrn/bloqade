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

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bloqade.app.ui.components.clock.rememberLocalMinute
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn

internal val ink = Color(0xFFFAF8F5)
internal val muted = Color(0xFFBBBBBB)
internal val amber = Color(0xFFF59A30)
internal val line = Color(0xFF383838)
internal val capsule = RoundedCornerShape(12.dp)

@Composable
internal fun Type(value: String, size: Float, color: Color = ink, bold: Boolean = false,
                  modifier: Modifier = Modifier, spacing: Float = 0f) {
    Text(value, modifier, color = color, fontFamily = FontFamily.Monospace, fontSize = size.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, letterSpacing = spacing.sp,
        maxLines = 1,overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun Arrow(next: Boolean, action: () -> Unit) {
    Box(Modifier.size(48.dp).clickable(onClick=action).semantics {
        contentDescription = if (next) "Next period" else "Previous period"
    },contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(16.dp)) {
            val dx = size.width * if (next) .2f else -.2f
            for (side in listOf(-1,1)) drawLine(ink,center+Offset(dx,0f),
                center+Offset(-dx,size.height*.37f*side),2.dp.toPx(),StrokeCap.Round)
        }
    }
}

internal fun LocalDate.fmt(pattern: String) = format(DateTimeFormatter.ofPattern(pattern,Locale.ENGLISH))

private fun rangeLabel(mode: RangeMode, first: LocalDate): String {
    val end = first.plusDays(6)
    return when(mode) {
        RangeMode.Day -> first.fmt("d MMM yyyy")
        RangeMode.Month -> first.fmt("MMM yyyy")
        RangeMode.Week -> first.fmt(if (first.month == end.month) "d" else "d MMM") + " – " + end.fmt("d MMM")
    }
}

@Composable
internal fun AnalyticsPage(source: Flow<List<AnalyticsRecord>>, preview: LocalDate?, archive: () -> Unit) {
    val today = preview ?: rememberLocalMinute().toLocalDate()
    val zone = ZoneId.systemDefault()
    val summaries = remember(source, zone, today) {
        source.map { records ->
            val history = FocusHistory(records, zone)
            history to history.streaks(today)
        }.flowOn(Dispatchers.Default)
    }
    val summary by summaries.collectAsStateWithLifecycle(initialValue = null)
    val (history, streak) = summary ?: return
    var mode by rememberSaveable { mutableStateOf(RangeMode.Week) }
    var date by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    val anchor = date ?: today
    val report = remember(history,mode,anchor) { history.report(mode,anchor) }
    var chart by rememberSaveable { mutableIntStateOf(0) }
    var sheet by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val buzz = com.bloqade.app.ui.focus.feedback(true)
    fun move(step: Long) {
        val next = mode.move(anchor,step)
        date = if (mode.first(next) == mode.first(today)) null else next
        buzz(com.bloqade.app.ui.focus.tick)
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)
        .pointerInput(mode,anchor) {
            var distance = 0f
            detectHorizontalDragGestures(onDragStart={distance=0f},onDragEnd={
                if (abs(distance) >= 42.dp.toPx()) move(if (distance < 0) 1 else -1)
            }) { change,dx -> change.consume(); distance+=dx }
        }) {
        val w = maxWidth
        val h = maxHeight
        val f = w.value/400f
        val side = w*.081f
        Row(Modifier.fillMaxWidth().offset(y=h*.052f).padding(horizontal=side).height(42.dp),
            horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Type("ANALYTICS",19*f,bold=true,spacing=2.2f)
            Badge(streak.current) { sheet=true }
        }
        Row(Modifier.fillMaxWidth().offset(y=h*.131f).padding(start=side-13.dp,end=side),
            verticalAlignment=Alignment.CenterVertically) {
            Arrow(false) { move(-1) }
            Type(rangeLabel(mode,report.first),14*f)
            Arrow(true) { move(1) }
            Spacer(Modifier.weight(1f))
            Box {
                Row(Modifier.clip(capsule).background(QuickGrey.track).border(1.dp,line,capsule)
                    .clickable { menu=true }.padding(horizontal=12.dp,vertical=7.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    Type(mode.name,14*f)
                    Canvas(Modifier.padding(start=10.dp).size(10.dp)) {
                        for (s in listOf(-1,1)) drawLine(ink,center+Offset(0f,2.dp.toPx()),
                            center+Offset(s*center.x,-2.dp.toPx()),1.8.dp.toPx())
                    }
                }
                DropdownMenu(menu,{menu=false},containerColor=QuickGrey.tile) {
                    RangeMode.entries.forEach { option ->
                        DropdownMenuItem(text={ Type(option.name,15f,if (option==mode) amber else ink) },
                            onClick={ mode=option; menu=false })
                    }
                }
            }
        }
        Row(Modifier.offset(y=h*.211f).fillMaxWidth().height(h*.19f)
            .padding(start=side,end=w*.06f),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val hours = (report.total/3600000).toString().padStart(2,'0')
                val number = (if (hours.length>2) 49 else 57)*f
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Type(hours,number)
                    Type("h",21*f,amber,modifier=Modifier.offset(y=number.dp*.24f))
                    Spacer(Modifier.width(11.dp))
                    Type((report.total/60000%60).toString().padStart(2,'0'),number)
                    Type("m",21*f,amber,modifier=Modifier.offset(y=number.dp*.24f))
                }
                Type("Focus time",14*f,muted,modifier=Modifier.padding(start=4.dp))
            }
            Knob(chart,Modifier.width(w*.301f).height(minOf(w*.27f,h*.184f))) {
                if (it!=chart) { chart=it; buzz(com.bloqade.app.ui.focus.tick) }
            }
        }
        Box(Modifier.offset(y=h*.431f).fillMaxWidth().height(h*.254f).padding(start=side,end=w*.061f)) {
            Crossfade(chart,animationSpec=tween(235),label="Graph") { kind ->
                Chart(kind,mode,report,zone)
            }
        }
        Row(Modifier.offset(y=h*.725f).fillMaxWidth().padding(horizontal=w*.048f)) {
            listOf("Sessions" to report.sessions.toString(), "Completed" to "${report.percent}%",
                "Active days" to report.active.toString()).forEach { (label,value) ->
                Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                    Type(value,31*f,bold=true)
                    Type(label,12*f,muted)
                }
            }
        }
        Timeline(streak,today,Modifier.offset(y=h*.821f).padding(horizontal=side)
            .fillMaxWidth().height(h*.077f).clickable { sheet=true })
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom=h*.015f).clickable(onClick=archive)
            .height(48.dp).padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Canvas(Modifier.size(22.dp,14.dp)) {
                drawRoundRect(amber,cornerRadius=CornerRadius(2.dp.toPx()),style=Stroke(1.4.dp.toPx()))
                for (x in listOf(0f,size.width)) {
                    drawCircle(Color.Black,2.8.dp.toPx(),Offset(x,center.y))
                    drawArc(amber,if (x==0f) -90f else 90f,180f,false,Offset(x-2.8.dp.toPx(),center.y-2.8.dp.toPx()),
                        Size(5.6.dp.toPx(),5.6.dp.toPx()),style=Stroke(1.4.dp.toPx()))
                }
                repeat(3) { drawCircle(amber,.8.dp.toPx(),Offset(size.width*.68f,size.height*(.25f+it*.25f))) }
            }
            Type("Used tickets",13f)
            Type("›",22f)
        }
    }
    if (sheet) StreakCalendar(streak,today) { sheet=false }
}
