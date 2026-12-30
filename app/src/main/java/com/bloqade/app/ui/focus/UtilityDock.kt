package com.bloqade.app.ui.focus

import com.bloqade.app.ui.theme.QuickGrey

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.bloqade.app.ui.theme.*
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.collect

import androidx.compose.ui.platform.LocalContext
import com.bloqade.app.ui.settings.WidgetLayout
private val sounds = listOf("Soft rain", "Ocean", "Brown noise")
private val toggles = listOf("Data", "Wi-Fi", "Airplane", "Hotspot")

@Composable
internal fun UtilityDock(modifier: Modifier, buzz: (Int) -> Unit, audio: Ambient) {
    val context = LocalContext.current
    val pages = remember { WidgetLayout(context).pages }
    if (pages.isEmpty()) {
        Box(modifier,contentAlignment = Alignment.Center) { DockLabel("Enable dock widgets in Settings") }
        return
    }
    val pager = rememberPagerState { pages.size }
    val colors = bloqadeColors
    val currentBuzz by rememberUpdatedState(buzz)
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.drop(1).collect { currentBuzz(tick) }
    }
    var sound by audio::sound
    var playing by audio::playing
    var volume by audio::volume
    val switches = quickStates()
    Column(modifier.semantics { contentDescription = "Utilities" }) {
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { page ->
            Row(Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly) {
                when (pages[page]) {
                    0 -> {
                        Box(Modifier.size(48.dp).semantics {
                            contentDescription = if (playing) "Pause audio" else "Play audio"
                        }.clickable { playing = !playing }, contentAlignment = Alignment.Center) {
                            DockIcon(if (playing) 1 else 0, true)
                        }
                        Column(Modifier.weight(1f).heightIn(min = 48.dp)
                            .clickable { sound = (sound + 1) % sounds.size },
                            verticalArrangement = Arrangement.Center) {
                            DockLabel("Ambient", true)
                            DockLabel(sounds[sound], large = true)
                        }
                        Box(Modifier.size(48.dp).semantics { contentDescription = "Volume down" }
                            .clickable { volume = (volume - 1).coerceAtLeast(0) },
                            contentAlignment = Alignment.Center) { DockIcon(3, false) }
                        Canvas(Modifier.size(38.dp, 22.dp).semantics {
                            stateDescription = "Ambient volume $volume of 5"
                        }) {
                            repeat(5) { i ->
                                val x = size.width * (i + .5f) / 5
                                val length = size.height * (.25f + .16f * i)
                                drawLine(if (i < volume) colors.accent else colors.secondary,
                                    Offset(x, center.y - length / 2), Offset(x, center.y + length / 2),
                                    2.dp.toPx(), StrokeCap.Round)
                            }
                        }
                        Box(Modifier.size(48.dp).semantics { contentDescription = "Volume up" }
                            .clickable { volume = (volume + 1).coerceAtMost(5) },
                            contentAlignment = Alignment.Center) { DockIcon(4, false) }
                    }
                    1 -> NextEvents()
                    else -> toggles.forEachIndexed { i, name ->
                        val active = switches[i]
                        Column(Modifier.weight(1f).heightIn(min = 48.dp)
                            .semantics { stateDescription = "Open $name settings" }
                            .clickable { context.control(i) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
                            DockIcon(5 + i, active)
                            DockLabel(name, active)
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(20.dp)) {

            Row(Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(pages.size) { i ->
                Canvas(Modifier.size(4.dp)) {
                    drawCircle(if (i == pager.currentPage) colors.accent else QuickGrey.muted)
                }
            }
        }
        }
    }
}

@Composable
internal fun DockLabel(value: String, accent: Boolean = false, large: Boolean = false) {
    Text(value, color = if (accent) bloqadeColors.accent else bloqadeColors.text,
        fontFamily = FontFamily.Monospace, fontSize = if (large) 14.sp else 11.sp,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun DockIcon(index: Int, accent: Boolean) {
    val color = if (accent) bloqadeColors.accent else bloqadeColors.text
    Canvas(Modifier.size(23.dp)) {
        val u = size.width / 24
        val pen = Stroke(1.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(a: Int, b: Int, c: Int, d: Int) =
            drawLine(color, Offset(a*u, b*u), Offset(c*u, d*u), pen.width, StrokeCap.Round)
        when (index) {
            0 -> { line(6,3,20,12); line(20,12,6,21); line(6,21,6,3) }
            1 -> { line(8,4,8,20); line(16,4,16,20) }
            2 -> {
                drawRoundRect(color, Offset(2*u,5*u), Size(20*u,16*u), CornerRadius(2*u), style = pen)
                line(2,10,22,10); line(7,2,7,7); line(17,2,17,7)
            }
            3, 4 -> { line(6,12,18,12); if (index == 4) line(12,6,12,18) }
            5 -> {
                line(7,21,7,3); line(3,7,7,3); line(7,3,11,7)
                line(17,3,17,21); line(13,17,17,21); line(17,21,21,17)
            }
            6 -> {
                for (r in 5..15 step 5) drawArc(color, -133f, 86f, false,
                    Offset((12-r)*u,(20-r)*u), Size(2*r*u,2*r*u), style = pen)
                drawCircle(color,1.4f*u,Offset(12*u,20*u))
            }
            7 -> {
                line(12,2,12,19); line(2,14,12,8); line(12,8,22,14)
                line(8,22,12,19); line(12,19,16,22)
            }
            8 -> {
                drawCircle(color, 2*u)
                for (r in 6..10 step 4) for (angle in -45..135 step 180)
                    drawArc(color,angle.toFloat(),90f,false,Offset((12-r)*u,(12-r)*u),
                        Size(2*r*u,2*r*u),style=pen)
            }
        }
    }
}
