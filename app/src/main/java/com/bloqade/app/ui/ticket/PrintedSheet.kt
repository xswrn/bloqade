package com.bloqade.app.ui.ticket

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import java.util.Locale

/** Rasterize the session-specific print once. The stamp remains a separate impression. */
internal class PrintedSheet(stock: TicketStock, data: TicketData) {
    private val ink = TicketContent(stock,data,Locale.getDefault())
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG)
    private fun layer(h: Int, draw: Canvas.()->Unit) =
        Bitmap.createBitmap(1000,h,Bitmap.Config.ARGB_8888).also {
            draw(Canvas(it))
            it.prepareToDraw()
        }

    val top = layer(1020) {
        clipPath(stock.top)
        drawBitmap(stock.sheet,0f,0f,brush)
        stock.printMark(this, brush)
        ink.body(this,0,0,false)
    }
    val stub = if (data.state != PaperState.UNUSED) null else layer(538) {
        translate(0f,-1002f)
        clipPath(stock.stub)
        drawBitmap(stock.sheet,0f,0f,brush)
        ink.stub(this)
    }
    val stamp = if (data.state != PaperState.USED) null else layer(154) {
        translate(0f,-830f)
        ink.impression(this)
    }
}
