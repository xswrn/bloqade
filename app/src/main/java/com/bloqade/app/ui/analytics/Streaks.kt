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

private fun days(n: Int) = if(n==1) "1 day" else "$n days"

@Composable
internal fun Badge(count: Int, open: ()->Unit) {
    Row(Modifier.clip(capsule).background(QuickGrey.track).border(1.dp,line,capsule)
        .clickable(onClick=open).padding(horizontal=11.dp,vertical=7.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.size(17.dp)) {
            val u=size.width/9
            listOf("000010000","000011000","001011100","001111110","011111110",
                "111111111","111101111","111000111","011000110").forEachIndexed { y,row ->
                row.forEachIndexed { x,ch -> if(ch=='1') drawRect(amber,Offset(u*x,u*y),Size(u+.5f,u+.5f)) }
            }
        }
        Type(days(count),13f)
    }
}

@Composable
internal fun Timeline(streak: Streaks,today: LocalDate,modifier: Modifier) {
    val summary = (6L downTo 0L).joinToString(", ") { offset ->
        val day = today.minusDays(offset)
        day.fmt("EEE") + when {
            day in streak.days -> " qualified"
            offset == 0L -> " pending"
            else -> " missed"
        }
    }
    Box(modifier.semantics { contentDescription="Open streak calendar, ${days(streak.current)}. $summary" }) {
        Canvas(Modifier.fillMaxSize()) {
            val unit=size.width/7
            val y=size.height*.30f
            for (i in 0..6) {
                val day=today.minusDays(6L-i)
                val p=Offset(unit*(i+.5f),y)
                if (day in streak.days && day.plusDays(1) in streak.days && i<6)
                    drawLine(amber,p,p+Offset(unit,0f),2.dp.toPx())
                drawCircle(if(day in streak.days) amber else QuickGrey.muted,4.5.dp.toPx(),p)
                if(day==today) drawCircle(amber,8.dp.toPx(),p,style=Stroke(1.3.dp.toPx()))
            }
        }
        Row(Modifier.fillMaxWidth().align(Alignment.BottomCenter)) {
            repeat(7) { i ->
                val day=today.minusDays(6L-i)
                Box(Modifier.weight(1f),contentAlignment=Alignment.Center) {
                    Type(day.fmt("EEE"),11f,if(i==6) ink else muted)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StreakCalendar(streak: Streaks,today: LocalDate,close: ()->Unit) {
    var month by rememberSaveable { mutableStateOf(today.withDayOfMonth(1)) }
    ModalBottomSheet(onDismissRequest=close,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),
        containerColor=Color(0xFF101010),contentColor=ink,scrimColor=Color.Black.copy(alpha=.60f),
        shape=RoundedCornerShape(topStart=32.dp,topEnd=32.dp),
        dragHandle={ Box(Modifier.padding(top=11.dp,bottom=5.dp).size(42.dp,5.dp).background(muted,capsule)) }) {
        com.bloqade.app.ui.HideDialogStatusBar()
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=22.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Type("STREAKS",19f,bold=true,spacing=2f,modifier=Modifier.weight(1f))
                Box(Modifier.size(48.dp).clickable(onClick=close).semantics { contentDescription="Close" },
                    contentAlignment=Alignment.Center) { Type("×",29f) }
            }
            Spacer(Modifier.height(12.dp))
            Row {
                for ((i,pair) in listOf(streak.current to "Current streak",streak.longest to "Longest streak").withIndex()) {
                    Column(Modifier.weight(1f)) {
                        Type(days(pair.first),23f,if(i==0) amber else ink,true)
                        Type(pair.second,13f,muted)
                    }
                }
            }
            HorizontalDivider(Modifier.padding(top=20.dp,bottom=8.dp),color=line)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                Arrow(false) { month=month.minusMonths(1) }
                Type(month.fmt("MMMM yyyy"),18f)
                Arrow(true) { month=month.plusMonths(1) }
            }
            Row(Modifier.padding(vertical=10.dp)) {
                "MTWTFSS".forEach { c -> Box(Modifier.weight(1f),contentAlignment=Alignment.Center) { Type("$c",13f,muted) } }
            }
            val start=month.dayOfWeek.ordinal
            repeat((month.lengthOfMonth()+start+6)/7) { row ->
                Row {
                    repeat(7) { col ->
                        val d=month.plusDays((row*7+col-start).toLong())
                        Box(Modifier.weight(1f).height(43.dp),contentAlignment=Alignment.Center) {
                            if (d.month==month.month) {
                                val current=streak.connected(d)
                                val dot=d in streak.days
                                val highlight=d==today && dot
                                Canvas(Modifier.fillMaxSize().semantics {
                                    contentDescription = "${d.fmt("EEE d MMM")}, " +
                                        (if (d == today) "today, " else "") +
                                        when {
                                            dot -> "qualified"
                                            d > today -> "future"
                                            d == today -> "pending"
                                            else -> "missed"
                                        }
                                }) {
                                    val radius=min(17.dp.toPx(),center.x)
                                    if(current) {
                                        val left=col==0 || d.dayOfMonth==1 || !streak.connected(d.minusDays(1))
                                        val right=col==6 || d.dayOfMonth==month.lengthOfMonth() || !streak.connected(d.plusDays(1))
                                        drawCircle(Color(0xFF593411),radius)
                                        if (!left) drawRect(Color(0xFF593411),Offset(0f,center.y-radius),Size(center.x,radius*2))
                                        if (!right) drawRect(Color(0xFF593411),Offset(center.x-1,center.y-radius),Size(center.x+1,radius*2))
                                    }
                                    if (highlight) drawCircle(amber,radius)
                                    else if (d==today) drawCircle(amber,radius,style=Stroke(1.4.dp.toPx()))
                                    else if(dot && !current) drawCircle(amber,2.5.dp.toPx(),center+Offset(0f,14.dp.toPx()))
                                }
                                Type(d.dayOfMonth.toString(),15f,when {
                                    highlight -> Color.Black
                                    d>today -> Color(0xFF777777)
                                    else -> ink
                                },current)
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical=18.dp),horizontalArrangement=Arrangement.Center,
                verticalAlignment=Alignment.CenterVertically) {
                Type("●",14f,amber); Type(" Active    ",13f,muted)
                Type("○",17f,amber); Type(" Today",13f,muted)
            }
        }
    }
}
