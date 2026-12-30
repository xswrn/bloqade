package com.bloqade.app.ui.idle

import com.bloqade.app.ui.theme.QuickGrey

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.animation.core.Animatable
import com.bloqade.app.ui.focus.Motion
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import com.bloqade.app.ui.components.RibbedThumb
import com.bloqade.app.ui.theme.bloqadeColors

private val tile = QuickGrey.tile
private val track = QuickGrey.track
private val outline = QuickGrey.outline
private val neighbor = QuickGrey.muted

@Composable
private fun Number(value: String, size: Dp, color: Color, bold: Boolean = true) {
    val em = size * LocalDensity.current.fontScale.coerceAtMost(1.06f)
    val font = with(LocalDensity.current) { em.toSp() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        value.forEach { digit ->
            if (digit == '1') {
                // The reference has a flat foot, absent from Android's default numeral.
                Canvas(Modifier.width(em * .565f).height(em)) {
                    val u = this.size.height
                    drawOne(center.x, center.y, u, color, bold)
                }
            } else {
                Text(digit.toString(), color = color, maxLines = 1, softWrap = false, style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = if (bold) FontWeight.Black else FontWeight.Normal,
                    fontSize = font, lineHeight = font))
            }
        }
    }
}

private fun DrawScope.drawOne(cx: Float, cy: Float, u: Float, color: Color, bold: Boolean) {
    val thickness = u * if (bold) .125f else .077f
    val x = cx + .02f * u
    val y = cy - .35f * u + thickness / 2
    val base = cy + .35f * u - thickness / 2
    drawLine(color, Offset(x, y), Offset(x, base), thickness)
    drawLine(color, Offset(x - u * .18f, y + u * .105f),
        Offset(x + thickness * .24f, y - thickness * .06f), thickness)
    drawLine(color, Offset(x - u * .228f, base), Offset(x + u * .228f, base), thickness)
}

// Fixed cells and cached paint keep duration changes out of text measurement and layout.
// Clip incoming and outgoing glyph pairs inside each cell for interruptible vertical travel.
@Composable
private fun RollingPair(wheel: Wheel, hours: Boolean, neighborOffset: Int,
                        size: Dp, ink: Color) {
    val bold = neighborOffset == 0
    val em = size * LocalDensity.current.fontScale.coerceAtMost(1.06f)
    Spacer(Modifier.size(em * 1.13f, em).graphicsLayer().drawWithCache {
        val u = this.size.height
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = ink.toArgb()
            textSize = u
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(
                if (bold) "sans-serif-black" else "sans-serif", android.graphics.Typeface.NORMAL)
        }
        val baseline = -(paint.ascent() + paint.descent()) * .5f
        val digits = "0123456789"
        val period = if (hours) 13 else 60
        fun DrawScope.glyph(n: Int, x: Float, y: Float) {
            if (n == 1) drawOne(x, y, u, ink, bold)
            else drawContext.canvas.nativeCanvas.drawText(digits, n, n + 1, x, y + baseline, paint)
        }
        fun DrawScope.pair(value: Int, y: Float) {
            val v = (value + neighborOffset + period) % period
            glyph(v / 10, center.x * .5f, y)
            glyph(v % 10, center.x * 1.5f, y)
        }
        onDrawBehind {
            val state = wheel.selection
            val value = if (hours) state.hours else state.minutes
            val f = wheel.fraction
            val moving = !hours || (state.minutes == 59 && f > 0) || (state.minutes == 0 && f < 0)
            val shift = if (moving) f * u else 0f
            clipRect {
                pair(value, center.y - shift)
                if (shift > 0f) pair(value + 1, center.y + u - shift)
                if (shift < 0f) pair(value - 1, center.y - u - shift)
            }
        }
    })
}

@Composable
internal fun DurationDisplay(wheel: Wheel, scale: Dp, modifier: Modifier) {
    Row(modifier.clearAndSetSemantics {
        val state = wheel.selection
        contentDescription = "${state.hours} hr ${state.minutes} min"
    }, horizontalArrangement = Arrangement.spacedBy(scale * .05f, Alignment.CenterHorizontally)) {
        DurationCell(wheel, true, scale)
        DurationCell(wheel, false, scale)
    }
}

@Composable
private fun DurationCell(wheel: Wheel, hours: Boolean, scale: Dp) {
    val colors = bloqadeColors
    Column(Modifier.width(scale * .366f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            RollingPair(wheel, hours, -1, scale * .078f, neighbor)
        }
        Box(Modifier.fillMaxWidth().weight(1.04f)
            .background(colors.surface, RoundedCornerShape(scale * .038f)), contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RollingPair(wheel, hours, 0, scale * .102f, Color.White)
                Spacer(Modifier.width(scale * .024f))
                Mono(if (hours) "hr" else "min", scale * .055f, bold = true)
            }
            if (!hours) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth(.85f)
                .height(scale * .009f).background(colors.accent, RoundedCornerShape(50)))
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            RollingPair(wheel, hours, 1, scale * .078f, neighbor)
        }
    }
}

@Composable
internal fun Presets(state: QuickSelection, scale: Dp, choose: (Preset) -> Unit, modifier: Modifier) {
    val gap = scale * .015f
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(gap)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
            Tile(Preset.HalfHour, state, choose, scale, Modifier.weight(.394f))
            Tile(Preset.ThreeHours, state, choose, scale, Modifier.weight(.606f))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(gap)) {
            Tile(Preset.Hour, state, choose, scale, Modifier.weight(.637f))
            Tile(Preset.Custom, state, choose, scale, Modifier.weight(.363f))
        }
    }
}

@Composable
private fun Tile(preset: Preset, state: QuickSelection, choose: (Preset) -> Unit,
                 scale: Dp, modifier: Modifier) {
    val selected = state.selected(preset)
    val ink = if (selected) bloqadeColors.accent else bloqadeColors.text
    val shape = RoundedCornerShape(scale * .052f)
    Box(modifier.fillMaxWidth().clip(shape).background(if (selected) track else tile)
        .then(if (selected) Modifier.border(scale * .009f, ink, shape) else Modifier)
        .selectable(selected, role = Role.RadioButton, onClick = { choose(preset) })
        .clearAndSetSemantics {
            contentDescription = preset.label
            this.selected = selected
            role = Role.RadioButton
            onClick { choose(preset); true }
        }, contentAlignment = Alignment.Center) {
        if (preset == Preset.Custom) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Mono("Custom", scale * .06f, color = ink)
                Spacer(Modifier.width(scale * .041f))
                Pencil(ink, Modifier.size(scale * .064f))
            }
        } else {
            val small = preset == Preset.HalfHour
            Column(Modifier.offset(y = if (preset == Preset.ThreeHours) -scale * .035f else 0.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(-scale * if (small) .018f else .021f)) {
                Number(preset.label.substringBefore(' '), scale * if (small) .13f else .175f, ink)
                Mono(preset.label.substringAfter(' '), scale * if (small) .057f else .065f, color = ink)
            }
        }
    }
}

@Composable
private fun Pencil(ink: Color, modifier: Modifier) {
    Canvas(modifier) {
        val u = size.minDimension / 24
        val path = Path().apply {
            moveTo(u,23*u); lineTo(3*u,16*u); lineTo(18*u,u)
            lineTo(23*u,6*u); lineTo(8*u,21*u); close()
            moveTo(3*u,16*u); lineTo(8*u,21*u)
            moveTo(15*u,4*u); lineTo(20*u,9*u)
        }
        drawPath(path, ink, style = Stroke(1.55f*u, join = StrokeJoin.Round))
    }
}

@Composable
internal fun StartControls(scale: Dp, wheel: Wheel, start: ((Int, Boolean) -> Unit)?,
                           suitcase: (() -> Unit)?, busy: Boolean, slot: Int?, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    val displacement = remember { Animatable(0f) }
    var drag by remember { mutableFloatStateOf(0f) }
    var settling by remember { mutableStateOf<Job?>(null) }
    val currentStart by rememberUpdatedState(start)
    fun request(accessible: Boolean) {
        wheel.dismiss()
        currentStart?.invoke(wheel.selection.totalMinutes, accessible)
    }
    val enabled = start != null && !busy
    val thumb = scale * .112f
    val thumbPx = with(LocalDensity.current) { thumb.toPx() }
    val colors = bloqadeColors
    val shape = RoundedCornerShape(scale * .055f)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(scale * .016f)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().background(track, shape)
            .border(scale * .009f, outline, shape).padding(scale * .01f)
            .clearAndSetSemantics {
                contentDescription = "Slide to start"
                role = Role.Button
                if (!enabled) disabled() else onClick("Review and confirm block") {
                    request(true)
                    true
                }
            }) {
            val travel = (constraints.maxWidth - thumbPx).coerceAtLeast(1f)
            Box(Modifier.fillMaxSize()
                .pointerInput(enabled, travel, wheel) {
                    if (!enabled) return@pointerInput
                    try {
                        awaitEachGesture {
                            val first = awaitFirstDown()
                            // Keep hit testing and movement in the stationary track's space.
                            val local = first.position.x - travel * drag
                            if (local !in 0f..thumbPx) return@awaitEachGesture
                            first.consume()
                            settling?.cancel()
                            wheel.stop()
                            val token = wheel.generation
                            val origin = drag
                            var distance = 0f
                            var moved = false
                            var released = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val p = event.changes.singleOrNull() ?: break
                                if (p.id != first.id || p.isConsumed || token != wheel.generation) break
                                // ACTION_UP can carry the last part of travel when frames coalesce.
                                distance = (p.position.x - first.position.x) / travel
                                if (p.changedToUp()) {
                                    released = moved
                                    break
                                }
                                if (kotlin.math.abs(p.position.x - first.position.x) >= viewConfiguration.touchSlop) {
                                    moved = true
                                }
                                val position = origin + distance
                                drag = when {
                                    position < 0f -> maxOf(-.012f, position * .1f)
                                    position > 1f -> minOf(1.012f, 1f + (position - 1f) * .1f)
                                    else -> position
                                }
                                p.consume()
                            }
                            val done = WheelTuning.completes(distance, released)
                            if (done) request(false)
                            settling = scope.launch {
                                displacement.snapTo(drag)
                                if (done) displacement.animateTo(1f, Motion.dnd) { drag = value }
                                displacement.animateTo(0f, Motion.slider) { drag = value }
                            }
                        }
                    } finally {
                        settling?.cancel()
                        drag = 0f
                    }
                }) {
                Box(Modifier.fillMaxSize().padding(start = scale * .11f)
                    .graphicsLayer { alpha = (1f - drag * 3).coerceIn(0f, 1f) },
                    contentAlignment = Alignment.Center) {
                    Mono("SLIDE TO START", scale * .046f, tracking = .03f)
                }
                RibbedThumb(colors.accent, Modifier.width(thumb).fillMaxHeight()
                    .graphicsLayer { translationX = travel * drag }, ribs = 6)
            }
        }
        val selected = slot != null
        Box(Modifier.width(scale * .167f).fillMaxHeight().background(if (selected) track else colors.surface, shape)
            .then(if (selected) Modifier.border(scale * .0035f, colors.accent, shape) else Modifier)
            .clip(shape).clickable(enabled = suitcase != null && !busy, role = Role.Button) {
                wheel.dismiss()
                suitcase?.invoke()
            }.semantics { contentDescription = "Select suitcase"
                stateDescription = slot?.let { "Suitcase 0${it + 1}" } ?: "None" },
            contentAlignment = Alignment.Center) {
            com.bloqade.app.ui.SuitcaseIcon(slot, if (selected) colors.accent else colors.text,
                Modifier.size(scale * .105f))
        }
    }
}
