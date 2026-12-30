package com.bloqade.app.ui.focus

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.*
import kotlin.math.*

internal object Motion {
    val slider = spring<Float>(.90f, 1050f)
    val dnd = spring<Float>(.94f, 1150f)
    val dock = spring<Float>(.97f, 380f)
    val timer = spring<Float>(.94f, 185f)
}

internal fun detent(from: Int, position: Float, speed: Float, low: Int, high: Int): Int {
    val delta = position-from
    if (abs(delta)<.13f) return from
    val projection = position + speed.coerceIn(-4f,4f)*.105f
    return projection.roundToInt().coerceIn(low,high)
}

@Stable
internal class Axis(initial: Int, val low: Int, val high: Int, val scope: CoroutineScope,
                    private val spec: AnimationSpec<Float>) {
    var value by mutableFloatStateOf(initial.toFloat())
        private set
    var target by mutableIntStateOf(initial)
        private set
    private var job: Job? = null
    private var lastTick = initial
    fun move(delta: Float, tick: () -> Unit = {}) {
        job?.cancel()
        val next = value + delta
        value = when {
            next > high -> high + min(.045f,(next-high)*.18f)
            next < low -> low - min(.045f,(low-next)*.18f)
            else -> next
        }
        if (abs(value-lastTick) > .61f) {
            lastTick = value.roundToInt().coerceIn(low,high)
            tick()
        }
    }
    fun destination(speed: Float) = detent(target,value,speed,low,high)
    fun settle(to: Int, tick: () -> Unit = {}, done: () -> Unit = {}) {
        job?.cancel()
        target = to
        if (lastTick != to) tick()
        lastTick = to
        job = scope.launch {
            animate(value,to.toFloat(),animationSpec=spec) { v,_ -> value = v.coerceIn(low-.045f,high+.045f) }
            value = to.toFloat()
            done()
        }
    }
}

@Composable
internal fun feedback(enabled: Boolean): (Int) -> Unit {
    val view = LocalView.current
    val settings = com.bloqade.app.ui.settings.LocalFeedback.current
    return remember(view,enabled,settings) {
        { kind -> if (enabled && settings?.haptics != false) view.performHapticFeedback(kind) }
    }
}

internal const val tick = HapticFeedbackConstants.CLOCK_TICK
internal const val click = HapticFeedbackConstants.VIRTUAL_KEY

internal fun adjacentStop(from: Int, travel: Float, low: Int, high: Int): Int =
    (from + when {
        travel >= .55f -> 1
        travel <= -.55f -> -1
        else -> 0
    }).coerceIn(low, high)

// One stroke commits one stop. After the break point the spring owns the grip
// until the finger lifts, even if the user drags across the whole rail.
@Composable
internal fun Modifier.mechanicalDrag(axis: Axis, distance: Float, enabled: Boolean = true,
                                     commit: (Int) -> Unit): Modifier {
    val currentCommit by rememberUpdatedState(commit)
    return pointerInput(axis, distance, enabled) {
        if (!enabled || distance <= 0f) return@pointerInput
        var start = axis.target
        var travel = 0f
        var latched = false
        fun restore() {
            if (!latched) axis.settle(axis.target)
        }
        detectVerticalDragGestures(
            onDragStart = {
                start = axis.target
                travel = 0f
                latched = false
            },
            onDragCancel = ::restore,
            onDragEnd = ::restore
        ) { change, delta ->
            change.consume()
            if (!latched && axis.target == start) {
                travel = (travel + delta / distance).coerceIn(
                    maxOf(-1, axis.low - start).toFloat(), minOf(1, axis.high - start).toFloat())
                val next = adjacentStop(start, travel, axis.low, axis.high)
                if (next == start) axis.move(start + travel * .65f - axis.value)
                else {
                    latched = true
                    currentCommit(next)
                }
            }
        }
    }
}

@Composable
internal fun mechanicalClick(buzz: (Int) -> Unit): () -> Unit {
    val view = LocalView.current
    val settings = com.bloqade.app.ui.settings.LocalFeedback.current
    return remember(view, buzz, settings) {
        {
            if (settings?.sound != false) view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
            buzz(click)
        }
    }
}
