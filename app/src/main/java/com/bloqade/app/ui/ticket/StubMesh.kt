package com.bloqade.app.ui.ticket

import android.graphics.*
import kotlin.math.*

/** Columns run from the grabbed edge. The top row stays registered on the intact side. */
internal class StubMesh {
    private val cols = 60
    private val rows = 10
    private val points = FloatArray((cols+1)*(rows+1)*2)
    private val colors = IntArray(points.size/2)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val shadow = Paint().apply { colorFilter = PorterDuffColorFilter(0x77000000,PorterDuff.Mode.SRC_IN) }
    private val strand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 1.5f
        color = 0xffedd6b5.toInt()
    }

    fun draw(c: Canvas, bitmap: Bitmap, front: Float, side: TearSide, pull: Float, flight: Float, speed: Float) {
        val dir = if (side == TearSide.LEFT) 1f else -1f
        val fall = flight*flight
        val curl = (1f-flight).pow(2)
        val wobble = sin(flight*10f)*flight
        for (i in 0..cols) {
            val x = i.toFloat()/cols
            val d = (front - if (dir>0) x else 1f-x).coerceAtLeast(0f)
            val bend = d*(.76f+.24f*d)*curl
            val wave = sin(d*7f)
            for (j in 0..rows) {
                val y = j.toFloat()/rows
                val p = j*(cols+1)+i
                val flex = bend*(1-.54f*y)
                points[p*2] = x*1000 + dir*(flex*114f - bend*y*58f + wobble*y*32f)
                points[p*2+1] = 1002 + y*538 + bend*(245+pull*85f + wave*24f - y*49f) + wobble*47f*sin(x*5f)
                val shade = (255-flex*(51+wave*29f)).toInt().coerceIn(0,255)
                colors[p] = Color.rgb(shade,shade,shade)
            }
        }
        c.save()
        c.clipRect(if(dir>0) 0f else 1000*(1-front),990f,if(dir>0) 1000*front else 1000f,1040f)
        for (i in 0..160) {
            val x = 35f+i*5.8f
            c.drawLine(x,1004f,x+i%7-3,1007f+i*13%9,strand)
        }
        c.restore()
        if (flight >= 1f) return
        c.save()
        c.translate(dir*flight*(45+speed*50),fall*2400)
        c.rotate(-dir*flight*(14+speed*7),500f,1210f)
        if (front>0) {
            c.save()
            c.translate(0f,7f)

            c.drawBitmapMesh(bitmap,cols,rows,points,0,null,0,shadow)
            paint.alpha = 255
            c.restore()
        }
        c.drawBitmapMesh(bitmap,cols,rows,points,0,colors,0,paint)
        c.restore()
    }
}
