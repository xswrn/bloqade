package com.bloqade.app.ui.idle

import androidx.compose.animation.core.animate
import androidx.compose.runtime.*
import com.bloqade.app.domain.Session
import com.bloqade.app.ui.focus.*
import kotlinx.coroutines.*
import kotlin.math.*

internal object WheelTuning {
    const val spacing = .026f
    const val precision = 95f   // dp per second
    const val fullSpeed = 1550f
    const val maxGain = 9f
    const val inertiaThreshold = 460f
    const val friction = 7.8f
    const val maxCoast = 115f   // minutes
    const val resistance = .17f
    const val limit = .33f
    const val slowTickMs = 42L
    const val fastTickMs = 115L
    const val snapFraction = .93f
    val snap = Motion.dnd

    fun gain(speed: Float): Float {
        val u = ((abs(speed) - precision) / (fullSpeed - precision)).coerceIn(0f,1f)
        return 1f + (maxGain - 1f) * u * u * (3 - 2 * u)
    }

    fun coast(speed: Float, spacingDp: Float): Float =
        speed.sign * ((abs(speed) - inertiaThreshold).coerceAtLeast(0f) *
            gain(speed) / spacingDp / friction).coerceAtMost(maxCoast)

    fun completes(fraction: Float, released: Boolean) = released && fraction >= snapFraction
}

// Only the fractional displacement is transient. QuickSelection owns all whole minutes.
@Stable
internal class Wheel(
    private val saved: MutableState<QuickSelection>,
    private val scope: CoroutineScope,
    private val feedback: (Int) -> Unit,
    val clockLabel: String?,
    private val onClockChange: (Int) -> Unit
) {
    constructor(saved: MutableState<QuickSelection>, scope: CoroutineScope, feedback: (Int) -> Unit) :
        this(saved, scope, feedback, null, {})

    val range = if (clockLabel == null) 1..Session.QUICK_MAX else 0..1439
    private fun setMinutes(minutes: Int) {
        saved.value = selection.copy(totalMinutes = minutes)
        onClockChange(minutes)
    }
    val selection get() = saved.value
    var fraction by mutableFloatStateOf(0f)
        private set
    private var motion: Job? = null
    private var lastTick = -1000L
    private var direction = 0f
    private var speed = 0f
    private var lastTime = 0L
    private var epoch = 0
    val generation get() = epoch

    fun touch(time: Long) {
        motion?.cancel()
        epoch++
        lastTime = time
        direction = 0f
        speed = 0f
    }

    fun stop() {
        touch(0)
        fraction = 0f
    }

    fun dismiss() {
        stop()
        saved.value = selection.dismiss()
    }

    fun select(preset: Preset) {
        stop()
        saved.value = selection.select(preset)
        feedback(click)
    }

    fun adjust(minutes: Int) {
        if (!selection.rulerVisible) return
        stop()
        setMinutes(minutes.coerceIn(range))
        feedback(tick)
    }

    fun drag(dp: Float, spacingDp: Float, time: Long) {
        if (!selection.rulerVisible || dp == 0f) return
        val dt = (time - lastTime).coerceAtLeast(1)
        val sample = dp * 1000f / dt
        // Drop velocity history on reversal, a pause, or a return to fine control.
        speed = if (dp.sign != direction || dt > 80 || abs(sample) < WheelTuning.precision)
            sample else .35f * speed + .65f * sample
        direction = dp.sign
        lastTime = time
        move(dp * WheelTuning.gain(speed) / spacingDp, time, abs(speed))
    }

    private fun move(delta: Float, time: Long, velocity: Float) {
        val old = selection.totalMinutes
        val raw = old + fraction + delta
        val bound = if (clockLabel != null) raw else raw.coerceIn(1f, Session.QUICK_MAX.toFloat())
        val rounded = bound.roundToInt()
        val next = if (clockLabel == null) rounded else Math.floorMod(rounded, 1440)
        fraction = bound - rounded + ((raw - bound) * WheelTuning.resistance)
            .coerceIn(-WheelTuning.limit, WheelTuning.limit)
        if (old == next) return
        setMinutes(next)
        val edge = clockLabel == null && (next == 1 || next == Session.QUICK_MAX)
        val hour = old / 60 != next / 60
        val interval = if (velocity > WheelTuning.inertiaThreshold) WheelTuning.fastTickMs
            else WheelTuning.slowTickMs
        if (edge || time - lastTick >= (if (hour) 35L else interval)) {
            feedback(if (hour && !edge) click else tick)
            lastTick = time
        }
    }

    fun release(spacingDp: Float, time: Long, cancelled: Boolean) {
        if (!selection.rulerVisible) return
        val v = if (cancelled || time - lastTime > 75) 0f else speed
        val travel = WheelTuning.coast(v, spacingDp)
        val moved = direction != 0f
        motion = scope.launch {
            if (abs(travel) > .5f && coroutineContext[androidx.compose.ui.MotionDurationScale]?.scaleFactor != 0f) {
                val start = withFrameNanos { it }
                var previous = 0f
                while (true) {
                    val frame = withFrameNanos { it }
                    val elapsed = (frame - start) / 1e9f
                    val residual = exp(-WheelTuning.friction * elapsed)
                    val distance = travel * (1f - residual)
                    move(distance - previous, frame / 1_000_000, abs(v) * residual)
                    previous = distance
                    if (abs(travel * residual) < .35f ||
                        (clockLabel == null && selection.totalMinutes == (if (v > 0) Session.QUICK_MAX else 1))) break
                }
            }
            animate(fraction, 0f, animationSpec = WheelTuning.snap) { value, _ -> fraction = value }
            fraction = 0f
            if (moved && !cancelled) feedback(tick)
        }
    }
}
