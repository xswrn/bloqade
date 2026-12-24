package com.bloqade.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*

@Composable
internal fun SuitcaseIcon(slot: Int?, ink: Color, modifier: Modifier) {
    Canvas(modifier) { drawSuitcase(slot, ink) }
}

internal fun DrawScope.drawSuitcase(slot: Int?, ink: Color) {
    scale(size.width / 40f, pivot = Offset.Zero) {
        val outline = Stroke(1.8f)
        fun bar(x: Float, y: Float, u: Float, v: Float) =
            drawLine(ink, Offset(x, y), Offset(u, v), 1.8f, StrokeCap.Round)
        if (slot == null) {
            drawCircle(ink, 13f, Offset(20f,20f), style = outline)
            bar(11f,11f,29f,29f)
        } else {
            val tall = slot == 2
            val left = if (tall) 8f else 3f
            val top = if (tall) 8f else 12f
            bar(15f,top,15f,top-5)
            bar(15f,top-5,25f,top-5)
            bar(25f,top-5,25f,top)
            drawRoundRect(ink, Offset(left,top), Size(40-2*left,34-top),
                CornerRadius(if (slot == 0) 3f else 5f), style = outline)
            when (slot) {
                0 -> {
                    bar(3f,21f,37f,21f)
                    drawRoundRect(ink, Offset(17f,19f), Size(6f,5f), CornerRadius(1f))
                }
                1 -> for (x in listOf(11f,29f)) bar(x,12f,x,34f)
                2 -> {
                    for (x in listOf(15f,20f,25f)) bar(x,14f,x,28f)
                    for (x in listOf(13f,27f)) bar(x,34f,x,37f)
                }
            }
        }
    }
}
