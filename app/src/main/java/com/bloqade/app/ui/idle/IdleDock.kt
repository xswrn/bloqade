package com.bloqade.app.ui.idle

import com.bloqade.app.ui.theme.QuickGrey

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.draw.drawWithCache
import com.bloqade.app.domain.Session
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.bloqade.app.ui.theme.bloqadeColors
import kotlin.math.*
import com.bloqade.app.ui.drawSuitcase

@Composable
internal fun IdleDock(current: Destination, ruler: Boolean, wheel: Wheel, slot: Int?, modifier: Modifier,
                      navigate: (Destination) -> Unit) {
    Crossfade(ruler, modifier, animationSpec = tween(175), label = "Idle dock") { measuring ->
        if (measuring) Ruler(wheel, ruler) else {
            Row(Modifier.fillMaxSize().padding(horizontal = 18.dp).selectableGroup()) {
                Destination.entries.forEach { item ->
                    val active = current == item
                    Box(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = item.title }
                        .selectable(active, enabled = !ruler, role = Role.Tab, onClick = { navigate(item) }),
                        contentAlignment = Alignment.Center) {
                        DockIcon(item, active, slot)
                    }
                }
            }
        }
    }
}

@Composable
private fun Ruler(wheel: Wheel, enabled: Boolean) {
    val accent = bloqadeColors.accent
    Box(Modifier.fillMaxSize().semantics {
        contentDescription = wheel.clockLabel ?: "Duration wheel"
        val minutes = wheel.selection.totalMinutes
        stateDescription = if (wheel.clockLabel == null) "$minutes minutes" else clockText(minutes)
        progressBarRangeInfo = ProgressBarRangeInfo(minutes.toFloat(),
            wheel.range.first.toFloat()..wheel.range.last.toFloat(), wheel.range.last - wheel.range.first - 1)
        setProgress { wheel.adjust(it.roundToInt()); true }
    }.pointerInput(wheel, enabled) {
        if (!enabled) return@pointerInput
        val spacing = size.width * WheelTuning.spacing / density
        awaitEachGesture {
            val down = awaitFirstDown()
            wheel.touch(down.uptimeMillis)
            val token = wheel.generation
            down.consume()
            while (token == wheel.generation) {
                val event = awaitPointerEvent()
                if (token != wheel.generation) break
                val pointer = event.changes.firstOrNull { it.id == down.id }
                if (pointer == null || event.changes.size > 1 || pointer.isConsumed) {
                    wheel.stop()
                    break
                }
                if (!pointer.pressed) {
                    wheel.release(spacing, pointer.uptimeMillis, false)
                    break
                }
                wheel.drag(pointer.positionChange().x / density, spacing, pointer.uptimeMillis)
                pointer.consume()
            }
        }
    }.drawWithCache {
        val step = size.width * WheelTuning.spacing
        val axis = minOf(size.height / 2, maxOf(size.height * .39f, size.width * .082f))
        val minor = minOf(size.width * .021f, axis * .85f)
        val major = minOf(size.width * .052f, axis * .85f)
        val marker = minOf(size.width * .068f, axis * .85f)
        val grey = QuickGrey.muted
        onDrawBehind {
            val offset = wheel.fraction
            val index = wheel.selection.totalMinutes - 30
            for (i in -17..17) {
                val x = center.x + (i + offset) * step
                val half = if ((i - index) % 7 == 0) major else minor
                drawLine(grey, Offset(x, axis-half), Offset(x, axis+half),
                    size.width * .0048f, StrokeCap.Round)
            }
            drawLine(accent, Offset(center.x,axis-marker), Offset(center.x,axis+marker),
                size.width * .0085f, StrokeCap.Round)
        }
    })
}

@Composable
internal fun DockIcon(item: Destination, active: Boolean, slot: Int?, indicator: Boolean = true) {
    val colors = bloqadeColors
    val ink = if (active) colors.accent else colors.secondary
    Canvas(Modifier.size(27.dp)) {
        val u = size.width / 24
        val pen = Stroke(1.55f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun point(x: Int, y: Int) = Offset(x * u, y * u)
        fun line(x: Int, y: Int, x2: Int, y2: Int) =
            drawLine(ink, point(x,y), point(x2,y2), pen.width, StrokeCap.Round)
        fun rect(x: Int, y: Int, w: Int, h: Int) = drawRoundRect(ink, point(x,y),
            Size(w*u, h*u), CornerRadius(2*u), style = pen)
        when (item) {
            Destination.Quick -> drawPath(Path().apply {
                moveTo(14*u,2*u); lineTo(4*u,14*u); lineTo(11*u,14*u)
                lineTo(10*u,22*u); lineTo(20*u,10*u); lineTo(13*u,10*u); close()
            }, ink, style = pen)
            Destination.Routines -> {
                rect(3,5,18,16); line(3,10,21,10); line(8,3,8,7); line(16,3,16,7)
                line(8,15,11,18); line(11,18,16,13)
            }
            Destination.Suitcases -> drawSuitcase(slot ?: 1, ink)
            Destination.Analytics -> {
                line(4,20,20,20); line(6,15,6,11); line(12,15,12,4); line(18,15,18,8)
            }
            Destination.Settings -> {
                drawCircle(ink, 3*u, style = pen)
                val cog = Path()
                repeat(32) { n ->
                    val a = (n - .5) * PI / 16
                    val radius = if (n % 4 < 2) 10*u else 7.7f*u
                    val x = center.x + radius*cos(a).toFloat()
                    val y = center.y + radius*sin(a).toFloat()
                    if (n == 0) cog.moveTo(x,y) else cog.lineTo(x,y)
                }
                cog.close()
                drawPath(cog, ink, style = pen)
            }
        }
        if (active && indicator) drawCircle(ink, 1.7f*u, point(12,31))
    }
}
