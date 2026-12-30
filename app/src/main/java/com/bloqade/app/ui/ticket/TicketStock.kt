package com.bloqade.app.ui.ticket

import android.content.res.Resources
import android.graphics.*
import com.bloqade.app.ui.ticket.TicketGeometry.COUNT
import com.bloqade.app.ui.ticket.TicketGeometry.EDGE
import com.bloqade.app.ui.ticket.TicketGeometry.HEIGHT
import com.bloqade.app.ui.ticket.TicketGeometry.HOLE
import com.bloqade.app.ui.ticket.TicketGeometry.SEAM
import com.bloqade.app.ui.ticket.TicketGeometry.WIDTH
import com.bloqade.app.ui.ticket.TicketGeometry.punch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.*
import kotlin.random.Random

internal class TicketStock private constructor(resources: Resources) {
    val type = TicketTypography(resources)
    val sheet = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
    // Rasterize once at print resolution, independently of the sheet and variable text.
    private val mark = Bitmap.createBitmap(158, 158, Bitmap.Config.ARGB_8888).also { bitmap ->
        resources.getDrawable(com.bloqade.app.R.drawable.bloqade_mark, null).apply {
            setBounds(0, 0, bitmap.width, bitmap.height)
            draw(Canvas(bitmap))
        }
    }

    fun printMark(canvas: Canvas, paint: Paint) {
        canvas.drawBitmap(mark, 772f, 217f, paint)
    }

    val top = TicketGeometry.shape(false)
    val stub = TicketGeometry.shape(true)
    val fold: Bitmap
    val blackWear = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ALPHA_8)
    val inkWear = Path()
    val stampWear = Path()
    val fray = Path()

    init {
        val rng = Random(731)
        fun jitter() = rng.nextFloat() - .5f
        val line = IntArray(WIDTH)
        val field = IntArray(66 * 99) { rng.nextInt(-5,6) }
        for (y in 0 until HEIGHT) {
            val row = (y / 16) * 66
            val fy = y % 16
            for (x in 0 until WIDTH) {
                val pos = row + x / 16
                val fx = x % 16
                val a = field[pos] * (16-fx) + field[pos+1] * fx
                val b = field[pos+66] * (16-fx) + field[pos+67] * fx
                val grain = (a * (16-fy) + b * fy) / 256 + rng.nextInt(9) - rng.nextInt(9)
                line[x] = Color.rgb(min(255,243+grain),226+grain,207+grain)
            }
            sheet.setPixels(line, 0, WIDTH, 0, y, WIDTH, 1)
        }
        val canvas = Canvas(sheet)
        val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val fiber = Path()
        repeat(53000) { i ->
            val x = rng.nextFloat()*WIDTH
            val y = rng.nextFloat()*HEIGHT
            val dx = jitter()*24
            val dy = jitter()*17
            fiber.rewind()
            fiber.moveTo(x,y)
            fiber.quadTo(x+dx*.5f+jitter()*6,y+dy*.5f+jitter()*8,x+dx,y+dy)
            pen.strokeWidth = .4f + rng.nextFloat()*1.15f
            pen.color = when {
                i % 307 == 0 -> 0x4F96512D
                i % 359 == 0 -> 0x47465D65
                else -> 0x18734826
            }
            canvas.drawPath(fiber,pen)
            fiber.offset(.4f,1.15f)
            pen.color = 0x48FFFFFF
            canvas.drawPath(fiber,pen)
        }

        // Shallow compressed rim where the blade met the corners.
        pen.strokeWidth = 12f
        pen.color = 0x326E431B
        canvas.drawRoundRect(0f,0f,WIDTH.toFloat(),HEIGHT.toFloat(),69f,69f,pen)
        pen.strokeWidth = 4.8f
        pen.color = 0xBCFFFEF9.toInt()
        canvas.drawRoundRect(1f,0f,WIDTH-1f,HEIGHT-3f,68f,68f,pen)
        repeat(1600) {
            val x = rng.nextFloat()*WIDTH
            val y = if (it % 2 == 0) 0f else HEIGHT.toFloat()
            pen.color = if (it % 3 == 0) 0x39A0652E else 0x74FFFFFC
            pen.strokeWidth = rng.nextFloat()*1.4f
            canvas.drawLine(x,y,x+jitter()*17,y+(if (y==0f) 1 else -1)*rng.nextFloat()*11,pen)
        }

        // Emboss the inner lip of each hole, then punch through to transparency.
        pen.strokeWidth = 2.5f
        pen.color = 0x53744C28
        canvas.drawLine(0f,SEAM-1f,WIDTH.toFloat(),SEAM-1f,pen)
        pen.color = 0xBAFFF9ED.toInt()
        canvas.drawLine(0f,SEAM+1.6f,WIDTH.toFloat(),SEAM+1.6f,pen)
        val cutter = Paint(Paint.ANTI_ALIAS_FLAG).apply { blendMode = BlendMode.CLEAR }
        for (i in -1..COUNT) {
            val x = when(i) { -1 -> 0f; COUNT -> WIDTH.toFloat(); else -> punch(i) }
            val r = if (i in 0 until COUNT) HOLE else EDGE
            pen.strokeWidth = 4.2f
            pen.color = 0x52603816
            canvas.drawCircle(x, SEAM-1.6f, r, pen)
            pen.color = 0xDBFFFDF6.toInt()
            canvas.drawArc(x-r,SEAM-r+1.8f,x+r,SEAM+r+1.8f,0f,180f,false,pen)
            if (r == HOLE) {
                pen.style = Paint.Style.FILL
                pen.shader = LinearGradient(x,SEAM-r,x,SEAM+r,0xFF98724F.toInt(),
                    0xFFFFF8ED.toInt(),Shader.TileMode.CLAMP)
                canvas.drawCircle(x,SEAM.toFloat(),r,pen)
                pen.shader = null
                pen.style = Paint.Style.STROKE
            }
            canvas.drawCircle(x, SEAM.toFloat(), if (r == HOLE) TicketGeometry.CORE else r, cutter)
            repeat(11) {
                val angle = rng.nextDouble() * 2 * PI
                val sx = x + cos(angle).toFloat() * (r+1)
                val sy = SEAM + sin(angle).toFloat() * (r+1)
                pen.color = 0xBFF6E7D0.toInt()
                pen.strokeWidth = .6f
                canvas.drawLine(sx,sy,sx+jitter()*6,sy+jitter()*6,pen)
            }
        }
        fold = Bitmap.createBitmap(sheet, 0, SEAM-95, 205, 190)
        repeat(440) {
            val x = rng.nextFloat() * WIDTH
            if (x in EDGE..(WIDTH-EDGE) && (0 until COUNT).none { abs(x-punch(it)) < HOLE }) {
                fray.moveTo(x,SEAM-2f)
                fray.lineTo(x+jitter()*9, SEAM+1f+rng.nextFloat().pow(3)*9f)
            }
        }
        fun wear(path: Path, n: Int, x: Int, y: Int, width: Int, height: Int) {
            repeat(n) {
                val a = x + rng.nextFloat()*width
                val b = y + rng.nextFloat()*height
                val radius = .35f + rng.nextFloat().pow(4)*2.3f
                path.addOval(a-radius,b-radius*.67f,a+radius,b+radius*.67f,Path.Direction.CW)
            }
        }
        val worn = Path()
        wear(worn, 4300, 65, 231, 655, 260)
        wear(worn, 4000, 66, 1130, 854, 306)
        Canvas(blackWear).drawPath(worn, Paint(Paint.ANTI_ALIAS_FLAG))
        blackWear.prepareToDraw()
        wear(inkWear, 1300, 770, 220, 170, 155)
        wear(stampWear, 4400, 65, 841, 880, 128)
        wear(stampWear, 1000, 69, 842, 862, 13)
        wear(stampWear, 1000, 69, 951, 862, 14)
        wear(stampWear, 180, 68, 844, 12, 112)
        wear(stampWear, 180, 924, 844, 12, 112)
        sheet.prepareToDraw()
    }

    companion object {
        private val mutex = Mutex()
        @Volatile private var reference = java.lang.ref.WeakReference<TicketStock>(null)
        val cached: TicketStock? get() = reference.get()

        suspend fun obtain(resources: Resources): TicketStock = withContext(Dispatchers.Default) {
            mutex.withLock { cached ?: TicketStock(resources).also { reference = java.lang.ref.WeakReference(it) } }
        }
    }
}
