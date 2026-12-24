package com.bloqade.app.ui.focus

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import com.bloqade.app.ui.components.clock.BloqadeClock
import com.bloqade.app.ui.components.clock.Matrix
import com.bloqade.app.ui.components.date.BloqadeDate
import com.bloqade.app.ui.theme.BloqadeDimensions
import java.time.LocalDateTime
import kotlin.math.roundToInt

// Place against the full viewport. Insets constrain the artwork without
// shifting its anchors on devices with different status bar heights.
@Composable
fun FocusTimeLayer(now: LocalDateTime) {
    val safe = WindowInsets.safeDrawing
    val d = BloqadeDimensions
    Layout(content = {
        BloqadeDate(now.toLocalDate())
        BloqadeClock(now.toLocalTime())
    }, modifier = Modifier.fillMaxSize()) { children, constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val left = safe.getLeft(this, layoutDirection)
        val right = safe.getRight(this, layoutDirection)
        val top = safe.getTop(this)
        val bottom = h - safe.getBottom(this)
        val gap = d.gap.roundToPx()
        val available = (w - left - right).coerceAtLeast(1)
        val date = children[0].measure(Constraints(maxWidth = available))
        val dateX = (w * d.dateLeft).roundToInt().coerceIn(left, maxOf(left, w - right - date.width))
        val dateY = maxOf(top + gap, (h * d.dateTop).roundToInt())
        val firstY = dateY + date.height + gap
        val desired = (w * d.clockWidth).coerceIn(d.minClockWidth.toPx(), d.maxClockWidth.toPx())
        val width = minOf(desired, available.toFloat(),
            minOf(h * d.clockHeightLimit, (bottom - firstY).toFloat()) * Matrix.aspect)
            .roundToInt().coerceAtLeast(1)
        val clock = children[1].measure(Constraints.fixedWidth(width))
        val centerY = (h * d.clockCenter).roundToInt()
        val clockY = (centerY - clock.height / 2).coerceIn(firstY, maxOf(firstY, bottom - clock.height))
        layout(w, h) {
            date.place(dateX, dateY)
            clock.place(left + (available - clock.width) / 2, clockY)
        }
    }
}
