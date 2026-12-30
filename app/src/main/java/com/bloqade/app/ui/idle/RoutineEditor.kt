package com.bloqade.app.ui.idle

import com.bloqade.app.ui.theme.QuickGrey

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.bloqade.app.data.RoutineDraft
import com.bloqade.app.data.scheduledWindows
import com.bloqade.app.ui.Action
import com.bloqade.app.ui.Panel
import com.bloqade.app.ui.folder
import com.bloqade.app.ui.theme.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

internal fun clockText(value: Int) = "%02d:%02d".format(Locale.ROOT, value / 60, value % 60)
private val days = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
private val dayFormat = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

@Composable
internal fun RoutineEditor(
    width: Dp, height: Dp, routines: List<RoutineDraft>, index: Int,
    names: List<String>, editing: String?, onTab: (Int) -> Unit,
    onEdit: (RoutineDraft) -> Unit, onTime: (Boolean) -> Unit
) {
    val c = bloqadeColors
    val d = routines[index]
    val buzz = LocalHapticFeedback.current
    fun tick() = buzz.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    var rename by rememberSaveable { mutableStateOf(false) }
    val now by produceState(java.time.ZonedDateTime.now()) {
        while (true) {
            value = java.time.ZonedDateTime.now()
            delay(1000L * (60 - value.second))
        }
    }
    val instant = now.toInstant().toEpochMilli()
    val next = remember(routines, index, instant, now.zone) {
        routines.scheduledWindows(instant, now.zone).firstOrNull { it.slot == index && it.start > instant }
    }
    val summary = when {
        d.duration == 0 -> "Choose an end time"
        d.days == 0 -> "Choose days"
        next == null -> "Off"
        else -> "Next ${next.day.format(dayFormat)}"
    }
    val duration = "%dh %02dm".format(Locale.ROOT, d.duration / 60, d.duration % 60)
    val pad = width * .041f
    Column(Modifier.fillMaxSize().padding(horizontal = width * .055f)
        .padding(top = maxOf(height * .068f, WindowInsets.statusBars.asPaddingValues()
            .calculateTopPadding() + 6.dp), bottom = height * .04f)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Mono("ROUTINES", 12.dp, Modifier.semantics { heading() }, c.secondary, tracking = .17f)
            if (next != null && next.freeze <= instant) Mono("Locked", 12.dp, color = c.accent)
        }
        Spacer(Modifier.height(height * .022f))
        Column(Modifier.fillMaxWidth().weight(1f).folder(index)) {
            Row(Modifier.fillMaxWidth().height(48.dp).selectableGroup()) {
                routines.forEachIndexed { i, routine ->
                    val active = i == index
                    Row(Modifier.weight(1f).fillMaxHeight().selectable(active, role = Role.Tab) {
                        tick()
                        onTab(i)
                    }.semantics { contentDescription = "Routine ${i + 1}, ${routine.name}" }
                        .padding(top = if (active) 0.dp else 10.dp),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        if (active) Box(Modifier.padding(end = 7.dp).size(7.dp)
                            .background(c.accent, BloqadeDimensions.capsule))
                        Mono("0${i + 1}", 15.dp, color = if (active) c.text else c.secondary, bold = active)
                    }
                }
            }
            Column(Modifier.fillMaxWidth().weight(1f).padding(horizontal = pad)
                .padding(top = height * .023f, bottom = height * .046f),
                verticalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f).height(48.dp).clickable {
                            editing?.let { onTime(it == "Start time") }
                            rename = true
                        }.semantics { contentDescription = "Rename routine" },
                            verticalAlignment = Alignment.CenterVertically) {
                            DockIcon(Destination.Routines, true, null, false)
                            Spacer(Modifier.width(7.dp))
                            Text(d.name, Modifier.weight(1f, false), color = c.text, fontWeight = FontWeight.Bold,
                                fontSize = (width.value * .058f).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Canvas(Modifier.padding(horizontal = 6.dp).size(15.dp)) {
                                val u = size.width / 16
                                drawPath(Path().apply {
                                    moveTo(u,15*u); lineTo(2*u,11*u); lineTo(12*u,u)
                                    lineTo(15*u,4*u); lineTo(5*u,14*u); close()
                                }, c.secondary, style = Stroke(1.4f*u))
                            }
                        }
                        PowerSwitch(d.enabled) { tick(); onEdit(d.copy(enabled = it)) }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Mono(summary, 13.dp, color = c.secondary)
                        Mono(if (d.end < d.start) "$duration +1d" else duration, 13.dp)
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    for (start in listOf(true, false)) {
                        val label = if (start) "Start time" else "End time"
                        val active = if (editing == null) start else editing == label
                        if (!start) Canvas(Modifier.size(24.dp)) {
                            val pen = 1.6.dp.toPx()
                            drawLine(c.secondary, Offset(0f,center.y), Offset(size.width,center.y),pen)
                            for (y in listOf(.12f,.88f)) drawLine(c.secondary,
                                Offset(size.width*.6f,size.height*y),Offset(size.width,center.y),pen)
                        }
                        Box(Modifier.heightIn(min = 56.dp).clickable { tick(); onTime(start) }
                            .semantics { contentDescription = label; selected = editing == label },
                            contentAlignment = Alignment.Center) {
                            Mono(clockText(if (start) d.start else d.end), width * .108f,
                                color = if (active) c.accent else c.text, bold = true)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    days.forEachIndexed { i, day ->
                        DayKey(day, d.includes(i), Modifier.weight(1f)) {
                            tick()
                            onEdit(d.copy(days = d.days xor (1 shl i)))
                        }
                    }
                }
                RoutineSuitcaseSelector(names, d.suitcase, { onEdit(d.copy(suitcase = it)) })
            }
        }
        Spacer(Modifier.height(height * .035f))
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(18.dp)) {
                val u = size.width / 18
                drawRoundRect(c.accent, Offset(2*u,8*u),Size(14*u,9*u), CornerRadius(u),style = Stroke(1.5f*u))
                drawArc(c.accent,180f,180f,false,Offset(5*u,u),Size(8*u,14*u),style = Stroke(1.5f*u))
            }
            Spacer(Modifier.width(8.dp))
            Text("Lock before start", Modifier.weight(1f), color = c.text, fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold)
            Mono(if (d.lock == 0) "—" else (if (d.start < d.lock * 60) "−1d " else "") +
                clockText(d.lockMinute), 15.dp)
        }
        Spacer(Modifier.height(height * .02f))
        val shape = RoundedCornerShape(40)
        Row(Modifier.fillMaxWidth().height(maxOf(54.dp,height*.082f)).clip(shape)
            .background(c.surface).border(1.dp,QuickGrey.outline,shape).padding(3.dp).selectableGroup()) {
            listOf(0,2,4,8).forEach { hours ->
                val active = d.lock == hours
                Box(Modifier.weight(1f).fillMaxHeight().clip(shape)
                    .background(if (active) QuickGrey.outline else Color.Transparent)
                    .selectable(active,role = Role.RadioButton) { tick(); onEdit(d.copy(lock = hours)) },
                    contentAlignment = Alignment.Center) {
                    Mono(if (hours == 0) "Off" else "${hours}h", 17.dp,
                        color = if (active) c.accent else c.secondary, bold = true)
                    if (active) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)
                        .size(14.dp,3.dp).background(c.accent,shape))
                }
            }
        }
    }
    if (rename) Panel("Rename routine", { rename = false }) {
        var name by rememberSaveable(index) { mutableStateOf(d.name) }
        TextField(name, { name = it.take(32) }, singleLine = true, label = { Text("Name") })
        if (name.isNotBlank()) Action("Save") {
            onEdit(d.copy(name = name.trim()))
            rename = false
        }
    }
}

@Composable
private fun PowerSwitch(enabled: Boolean, change: (Boolean) -> Unit) {
    val c = bloqadeColors
    val shape = BloqadeDimensions.capsule
    val x by animateDpAsState(if (enabled) 35.dp else 0.dp, spring(), label = "Power")
    Box(Modifier.height(48.dp).toggleable(enabled, role = Role.Switch, onValueChange = change)
        .semantics { contentDescription = "Enable routine preview" }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(63.dp,28.dp).background(if (enabled) c.accent else QuickGrey.outline,shape)
            .padding(2.dp)) {
            Canvas(Modifier.offset { IntOffset(x.roundToPx(), 0) }.size(24.dp).background(c.surface,shape)) {
                for (i in -1..1) {
                    val pos = center.x + i*4.dp.toPx()
                    drawLine(QuickGrey.muted,Offset(pos,size.height*.3f),Offset(pos,size.height*.7f),1.dp.toPx())
                }
            }
        }
    }
}

@Composable
private fun DayKey(day: String, pressed: Boolean, modifier: Modifier, press: () -> Unit) {
    val c = bloqadeColors
    val depth by animateDpAsState(if (pressed) 2.dp else 0.dp, spring(), label = "Key travel")
    Box(modifier.height(54.dp).toggleable(pressed, role = Role.Checkbox) { press() }
        .padding(top = depth).background(Color.Black, RoundedCornerShape(5.dp)).padding(1.dp)
        .clip(RoundedCornerShape(5.dp)).background(if (pressed) QuickGrey.track else QuickGrey.outline),
        contentAlignment = Alignment.Center) {
        Mono(day, 12.dp, Modifier.offset(y = if (pressed) 0.dp else (-4).dp), bold = true)
        if (pressed) Box(Modifier.align(Alignment.TopCenter).padding(top = 2.dp)
            .size(15.dp,3.dp).background(c.accent,BloqadeDimensions.capsule))
        else Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(10.dp)
            .background(QuickGrey.tile)) {
            for (i in -2..2) {
                val x = center.x + i*3.dp.toPx()
                drawLine(QuickGrey.muted,Offset(x,2.dp.toPx()),Offset(x,8.dp.toPx()),1.dp.toPx())
            }
        }
    }
}
