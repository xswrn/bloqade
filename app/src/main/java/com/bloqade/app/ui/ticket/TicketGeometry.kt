package com.bloqade.app.ui.ticket

import android.graphics.Path
import android.graphics.RectF
import kotlin.random.Random

internal enum class TearSide { LEFT, RIGHT }

// Both pieces use the same unscaled paper coordinates and the same irregular boundary.
internal object TicketGeometry {
    const val WIDTH = 1000
    const val HEIGHT = 1540
    const val SEAM = 1005
    const val EDGE = 34f
    const val HOLE = 8.2f
    const val CORE = HOLE * .53f
    const val COUNT = 28

    fun punch(index: Int, side: TearSide = TearSide.LEFT): Float {
        require(index in 0 until COUNT)
        val i = if (side == TearSide.LEFT) index else COUNT - 1 - index
        return 50f + i * (900f / (COUNT - 1))
    }

    private val edge = FloatArray(WIDTH + 1).apply {
        val random = Random(317)
        for (x in indices) this[x] = SEAM + random.nextFloat() * 4 - 2
    }

    fun shape(stub: Boolean): Path {
        val seam = Path().apply {
            moveTo(0f, 0f)
            lineTo(WIDTH.toFloat(), 0f)
            for (x in WIDTH downTo 0) lineTo(x.toFloat(), edge[x])
            close()
        }
        return Path().apply {
            addRoundRect(RectF(0f,0f,WIDTH.toFloat(),HEIGHT.toFloat()), 69f,69f, Path.Direction.CW)
            op(seam, if (stub) Path.Op.DIFFERENCE else Path.Op.INTERSECT)
            val voids = Path().apply {
                addCircle(0f, SEAM.toFloat(), EDGE, Path.Direction.CW)
                addCircle(WIDTH.toFloat(), SEAM.toFloat(), EDGE, Path.Direction.CW)
                repeat(COUNT) { addCircle(punch(it), SEAM.toFloat(), CORE, Path.Direction.CW) }
            }
            op(voids, Path.Op.DIFFERENCE)
        }
    }
}
