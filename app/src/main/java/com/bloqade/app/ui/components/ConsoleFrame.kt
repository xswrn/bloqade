package com.bloqade.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.unit.Dp
import com.bloqade.app.ui.theme.bloqadeColors

/** Both consoles keep the same perimeter. Read the dock offset only at draw time. */
@Composable
internal fun ConsoleFrame(dockHeight: Dp, reveal: () -> Float = { 1f }) {
    val colors = bloqadeColors
    val ring = remember { Path().apply { fillType = PathFillType.EvenOdd } }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val edge = w * .021f
        val r = minOf(w * .137f, h * .11f)
        ring.reset(); ring.fillType = PathFillType.EvenOdd
        ring.addRoundRect(RoundRect(Rect(Offset.Zero,size), CornerRadius(r)))
        ring.addRoundRect(RoundRect(Rect(edge,edge,w-edge,h-edge-dockHeight.toPx()*reveal()),
            CornerRadius(r-edge)))
        drawPath(ring, colors.surface)
    }
}
