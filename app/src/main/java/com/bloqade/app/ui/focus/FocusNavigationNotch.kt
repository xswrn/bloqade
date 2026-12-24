package com.bloqade.app.ui.focus

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.bloqade.app.ui.components.FocusIcon
import com.bloqade.app.ui.components.RibbedThumb
import com.bloqade.app.ui.theme.bloqadeColors
import kotlin.math.abs
import kotlin.math.roundToInt

// Relative measurements of the supplied rail, excluding the physical bezel.
// The wider inner margin and narrower outer lip share the same scale.
internal class NotchGeometry(scale: Dp, screenHeight: Dp) {
    private val unit = minOf((scale * .085f).coerceIn(30.dp, 39.dp) / 35, screenHeight / 550)
    val width = unit * 52
    val thumbWidth = unit * 35
    val thumbHeight = unit * 69
    val outerLip = unit * 4.5f
    val travel = unit * 62
    val icon = unit * 21
    val dot = unit * 10
    val indicatorGap = unit * 3
    val shoulder = unit * 74
    val restingReach = unit * 59
    val capReach = travel + (thumbHeight - thumbWidth) / 2
    val height = (capReach + shoulder) * 2
}

@Composable
internal fun FocusNavigationNotch(
    notch: NotchGeometry, frame: Dp, inset: Dp, nav: Axis, dock: Axis,
    tickNow: () -> Unit, modifier: Modifier
) {
    val colors = bloqadeColors
    val travel = notch.travel
    val height = notch.height
    val px = with(LocalDensity.current) { travel.toPx() }
    val hitWidth = maxOf(48.dp, notch.width)
    val hitHeight = maxOf(48.dp, notch.thumbHeight)
    val axis = hitWidth - notch.outerLip - notch.thumbWidth / 2

    fun choose(request: Int) {
        val next = request.coerceIn(nav.target - 1, nav.target + 1).coerceIn(-1, 1)
        if (nav.target != next) {
            nav.settle(next)
            tickNow()
        }
    }

    Box(modifier.size(hitWidth + inset, height).drawWithCache {
        val left = (hitWidth - notch.width).toPx()
        val join = (size.width - frame.toPx() + 1f).coerceAtLeast(left)
        val span = join - left
        val middle = left + span * .5f
        val half = notch.shoulder.toPx() / 2
        val reach = notch.restingReach.toPx()
        val extra = notch.capReach.toPx() - reach
        val outline = Path()
        onDrawBehind {
            // Follow the same spring as the grip. Only the occupied end extends.
            val position = nav.value.coerceIn(-1f, 1f)
            val top = center.y - reach - extra * maxOf(0f, -position)
            val bottom = center.y + reach + extra * maxOf(0f, position)
            // Matched tangents at the inflections keep the shoulder flowing
            // into both the straight rail and the perimeter.
            with(outline) {
                reset()
                moveTo(join, top - 2 * half)
                cubicTo(join, top - 1.47f * half, middle + span * .32f, top - 1.17f * half,
                    middle, top - half)
                cubicTo(middle - span * .32f, top - .83f * half, left, top - .53f * half,
                    left, top)
                lineTo(left, bottom)
                cubicTo(left, bottom + .53f * half, middle - span * .32f, bottom + .83f * half,
                    middle, bottom + half)
                cubicTo(middle + span * .32f, bottom + 1.17f * half, join, bottom + 1.47f * half,
                    join, bottom + 2 * half)
                lineTo(size.width, bottom + 2 * half)
                lineTo(size.width, top - 2 * half)
                close()
            }
            drawPath(outline, colors.surface)
        }
    }) {
        val icon = notch.icon
        for (i in listOf(-1, 1)) {
            FocusIcon(i < 0, Modifier.offset(axis - icon / 2, (height - icon) / 2 + travel * i)
                .size(icon).graphicsLayer { alpha = abs(nav.value - i).segment(.18f, .82f) })
        }
        // Keep the invisible drag target wide even on a narrow rail.
        Box(Modifier.offset {
            IntOffset(0, ((height - hitHeight) / 2 + travel * nav.value).roundToPx())
        }.size(hitWidth, hitHeight)
            .semantics {
                contentDescription = "Focus destination"
                stateDescription = listOf("Widgets", "Active Home", "Allowed Apps")[nav.target + 1]
                progressBarRangeInfo = ProgressBarRangeInfo(nav.target + 1f, 0f..2f, 1)
                setProgress { choose(it.roundToInt().coerceIn(0, 2) - 1); true }
            }.mechanicalDrag(nav, px, dock.target == 0, ::choose),
            contentAlignment = Alignment.CenterEnd) {
            RibbedThumb(colors.accent, Modifier.offset(x = -notch.outerLip)
                .size(notch.thumbWidth, notch.thumbHeight), ribs = 6)
        }
    }
}
