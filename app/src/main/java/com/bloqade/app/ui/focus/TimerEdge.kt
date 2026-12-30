package com.bloqade.app.ui.focus

import com.bloqade.app.ui.theme.QuickGrey

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import com.bloqade.app.ui.theme.*
import java.util.Locale

fun completion(left: Long, duration: Long): Float =
    if (duration <= 0) 0f else (1.0 - left.toDouble() / duration).coerceIn(0.0, 1.0).toFloat()

fun timeLeft(left: Long): String {
    val minutes = if (left <= 0) 0 else 1 + (left - 1) / 60000
    return String.format(Locale.ROOT, "%02d:%02d", minutes / 60, minutes % 60)
}

internal fun Float.segment(start: Float, end: Float) = ((this-start)/(end-start)).coerceIn(0f,1f)

@Composable
private fun mono() = remember {
    Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.MONOSPACE }
}

@Composable
internal fun TimerEdge(modifier: Modifier, fraction: Float, left: Long, unfold: State<Float>) {
    val colors = bloqadeColors
    val path = remember { Path() }
    val pill = remember { Path() }
    val paint = mono()
    val label = remember(left / 60000, left % 60000 == 0L) { timeLeft(left) }
    Canvas(modifier) {
        val w = size.width
        val e = w * .021f
        val y = center.y
        val t = unfold.value
        val x = w * (.083f + .393f * t.segment(0f,.64f))
        val half = w * (.089f + .009f * t.segment(.27f,.85f))
        val shoulder = w * (.053f + .019f*t)
        val radius = minOf(half*.85f,(x-e)*.48f)
        val a = y-half
        val b = y+half
        path.reset()
        path.moveTo(e-1,a-shoulder)
        path.cubicTo(e,a-shoulder*.32f,e+shoulder*.22f,a,e+minOf(shoulder,(x-e)*.5f),a)
        path.lineTo(x-radius,a)
        path.cubicTo(x-radius*.45f,a,x,a+radius*.45f,x,a+radius)
        path.lineTo(x,b-radius)
        path.cubicTo(x,b-radius*.45f,x-radius*.45f,b,x-radius,b)
        path.lineTo(e+minOf(shoulder,(x-e)*.5f),b)
        path.cubicTo(e+shoulder*.22f,b,e,b+shoulder*.32f,e-1,b+shoulder)
        path.close()
        drawPath(path, colors.surface)
        val morph = t.segment(.04f,.69f)
        val boundary = x - (x-e)*fraction
        val opacity = t.segment(.64f,.89f)
        fun lettering(ink: Color) {
            paint.color = ink.copy(alpha = opacity).toArgb()
            paint.textSize = w*.078f
            drawContext.canvas.nativeCanvas.drawText(label,w*.09f,y+w*.012f,paint)
            paint.textSize = w*.037f
            drawContext.canvas.nativeCanvas.drawText("LEFT",w*.092f,y+w*.065f,paint)
        }
        clipPath(path) {
            if (morph < 1f) {
                val l = w*.035f*(1-morph)+e*morph
                val right = w*.065f*(1-morph)+x*morph
                val r = (right-l)/2
                pill.reset()
                pill.addRoundRect(RoundRect(Rect(l,y-w*.07f,right,y+w*.07f), CornerRadius(r)))
                drawPath(pill,QuickGrey.muted.copy(alpha=1-morph))
                clipPath(pill) {
                    drawRect(colors.accent.copy(alpha=1-morph),Offset(l,y+w*.07f*(1-2*fraction)))
                }
            }
            if (opacity > 0) lettering(colors.text)
            if (fraction > 0) clipRect(left=boundary) {
                drawRect(colors.accent.copy(alpha=morph))
                if (opacity > 0) lettering(colors.background)
            }
        }
    }
}

@Composable
internal fun Ticket(count: Int, modifier: Modifier) {
    val colors = bloqadeColors
    val shape = remember { Path().apply { fillType = PathFillType.EvenOdd } }
    val paint = mono()
    Canvas(modifier) {
        val w = size.minDimension
        drawCircle(colors.surface)
        shape.reset(); shape.fillType = PathFillType.EvenOdd
        val body = Rect(center, w*.32f).let { Rect(it.left,center.y-w*.205f,it.right,center.y+w*.205f) }
        shape.addRoundRect(RoundRect(body, CornerRadius(.013f*w)))
        for (x in listOf(body.left,body.right)) shape.addOval(Rect(Offset(x,center.y),w*.07f))
        clipRect(body.left,body.top,body.right,body.bottom) { drawPath(shape, colors.accent) }
        paint.color = colors.background.toArgb()
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = w * when { count >= 100 -> .235f; count >= 10 -> .27f; else -> .32f }
        val measured = paint.measureText(count.toString())
        if (measured > w * .47f) paint.textSize *= w * .47f / measured
        drawContext.canvas.nativeCanvas.drawText(count.toString(),center.x,
            center.y-(paint.ascent()+paint.descent())/2,paint)
    }
}
