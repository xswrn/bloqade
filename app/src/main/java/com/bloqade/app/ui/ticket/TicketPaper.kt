package com.bloqade.app.ui.ticket

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bloqade.app.ui.ticket.TicketGeometry.SEAM
import java.util.Locale
import kotlin.math.*

// Only the blank margin beside the left punch moves. The same fold is applied
// above and below the perforation, with fixed outer limits and no displacement gap.
private class EdgeLift {
    private val cols = 14
    private val rows = 14
    private val vertices = FloatArray((rows+1)*(cols+1)*2)
    private val shading = IntArray(vertices.size/2)

    fun draw(canvas: android.graphics.Canvas, stock: TicketStock, amount: Float, paint: Paint) {
        val patch = stock.fold
        var index = 0
        for (j in 0..rows) {
            val v = j.toFloat()/rows
            val envelope = (4f*v*(1-v)).pow(2)
            for (i in 0..cols) {
                val u = i.toFloat()/cols
                val bend = amount * (1-u).pow(2) * envelope
                vertices[index*2] = patch.width*u + 12f*bend
                vertices[index*2+1] = SEAM + (v-.5f)*patch.height - 22f*bend
                val shade = (255 - bend*80f*(1f-u*2f)).roundToInt().coerceIn(0,255)
                shading[index++] = android.graphics.Color.rgb(shade,shade,shade)
            }
        }
        canvas.drawBitmapMesh(patch,cols,rows,vertices,0,shading,0,paint)
    }
}

@Composable
internal fun TicketPaper(
    paper: TicketStock, data: TicketData, leftMs: Long, finishMs: Long,
    lift: State<Float>, modifier: Modifier
) {
    val locale = Locale.getDefault()
    val ink = remember(paper, data, locale) { TicketContent(paper,data,locale) }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val warp = remember { EdgeLift() }
    val full = data.state == PaperState.UNUSED
    val print by produceState<PrintedSheet?>(null,paper,data,locale) {
        value = if (full) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            PrintedSheet(paper,data)
        } else null
    }
    Canvas(modifier.semantics { contentDescription = ink.description(leftMs,finishMs) }) {
        val canvas = drawContext.canvas.nativeCanvas
        val unit = size.width / TicketGeometry.WIDTH
        val amount = if (full) lift.value else 0f
        canvas.save()
        canvas.scale(unit,unit)
        canvas.save()
        if (amount > 0f) canvas.clipOutRect(0f,SEAM-95f,205f,SEAM+95f)
        paint.alpha = 255
        paint.style = Paint.Style.FILL
        val printed = print
        if (full && printed != null) {
            canvas.drawBitmap(printed.top,0f,0f,paint)
            canvas.drawBitmap(requireNotNull(printed.stub),0f,1002f,paint)
        } else {
        canvas.save()
        canvas.clipPath(paper.top)
        canvas.drawBitmap(paper.sheet,0f,0f,paint)
        paper.printMark(canvas, paint)
        ink.body(canvas,leftMs,finishMs)
        canvas.restore()
        if (full) {
            canvas.save()
            canvas.clipPath(paper.stub)
            canvas.drawBitmap(paper.sheet,0f,0f,paint)
            ink.stub(canvas)
            canvas.restore()
        } else {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.35f
            paint.color = 0xCFECD5B2.toInt()
            canvas.drawPath(paper.fray,paint)
        }
        }
        canvas.restore()
        if (amount > 0f) warp.draw(canvas,paper,amount,paint)
        canvas.restore()
    }
}
