package com.bloqade.app.ui.ticket

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Baselines in the same 1000-unit coordinate system as the physical stock.
internal class TicketContent(private val paper: TicketStock, private val data: TicketData, locale: Locale) {
    private val type = paper.type
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    private val black = if (data.state == PaperState.EMPTY) 0xFF4A4239.toInt() else 0xF417120F.toInt()
    private val stamp = 0xEFC13914.toInt()
    private val cost = data.issue?.cost(locale).orEmpty()
    private val imprint = data.issue?.takeIf { it.redeemedAt != null }?.stamp()
    private val timeFormat = DateTimeFormatter.ofPattern("EEE h:mm a", locale)
    private var printedSecond = -1L
    private var finishMinute = -1L
    private var remaining = ""
    private var finish = ""

    private fun Canvas.print(text: String, x: Float, y: Float, face: Typeface, size: Float,
                             width: Float, right: Boolean = false, color: Int = black,
                             tracking: Float = 0f) {
        ink.typeface = face
        ink.style = Paint.Style.FILL
        ink.color = color
        ink.textAlign = if (right) Paint.Align.RIGHT else Paint.Align.LEFT
        ink.textSize = size
        ink.letterSpacing = tracking
        ink.textScaleX = when (face) {
            type.statement -> 1.095f
            type.headline -> 1.065f
            type.rows, type.support -> 1.08f
            else -> 1.028f
        }
        val measured = ink.measureText(text)
        if (measured > width) ink.textScaleX *= width / measured
        drawText(text, x, y, ink)
    }

    private fun Canvas.row(y: Float, title: String, value: String, line: Boolean = true) {
        print(title,76f,y,type.rows,43f,324f)
        print(value,924f,y,type.rows,43f,534f,true)
        if (line) {
            ink.strokeWidth = 2.7f
            drawLine(76f,y+29,924f,y+29,ink)
        }
    }

    fun body(canvas: Canvas, leftMs: Long, finishMs: Long, stampVisible: Boolean = true) = with(canvas) {
        print("BLOCKING SESSION",70f,202f,type.label,39f,760f,tracking=.075f)
        when (data.state) {
            PaperState.EMPTY -> {
                print("NO TICKETS",70f,354f,type.headline,114f,665f,tracking=-.005f)
                print("LEFT",70f,472f,type.headline,129f,650f,tracking=-.005f)
                print("Your focus block is still active.",76f,550f,type.support,43f,848f)
                val second = (leftMs+999)/1000
                if (printedSecond != second || finishMinute != finishMs / 60000L) {
                    printedSecond = second
                    finishMinute = finishMs / 60000L
                    remaining = remainingText(leftMs)
                    finish = timeFormat.format(Instant.ofEpochMilli(finishMs).atZone(ZoneId.systemDefault()))
                }
                row(667f,"Session",data.sessionName)
                row(752f,"Remaining",remaining)
                row(837f,"Ends",finish,false)
            }
            PaperState.USED -> {
                print("Block ended",69f,350f,type.headline,119f,671f,tracking=-.005f)
                print("early.",69f,459f,type.headline,132f,664f,tracking=-.005f)
                print("You ended this focus session before completion.",76f,548f,type.support,39f,848f)
                details()
                if (stampVisible) usedStamp(requireNotNull(imprint))
            }
            PaperState.UNUSED -> {
                print("End the",69f,351f,type.headline,136f,610f,tracking=-.012f)
                print("block?",69f,478f,type.headline,136f,610f,tracking=-.012f)
                print("Your focus block is still active.",76f,542f,type.support,43f,848f)
                details()
            }
        }
        ink.color = 0x51F1DBBB
        drawBitmap(paper.blackWear,0f,0f,ink)
        ink.color = 0xDBF3E2CD.toInt()
        drawPath(paper.inkWear,ink)
    }

    private fun Canvas.details() {
        val name = data.sessionName
        if (name.length <= 26) row(643f, "Session", name)
        else {
            val point = name.length / 2
            val split = name.indices.filter { name[it] == ' ' }.minByOrNull { kotlin.math.abs(it-point) } ?: point
            row(643f, "Session", "")
            print(name.take(split),924f,616f,type.rows,33f,565f,true)
            print(name.drop(split).trimStart(),924f,652f,type.rows,33f,565f,true)
        }
        row(728f, "Duration", data.duration)
        row(813f, "Ticket cost", cost, false)
    }

    fun impression(canvas: Canvas) = canvas.usedStamp(requireNotNull(imprint))

    private fun Canvas.usedStamp(value: String) {
        save()
        rotate(-.38f,500f,901f)
        ink.color = stamp
        ink.style = Paint.Style.STROKE
        ink.strokeWidth = 8f
        drawRoundRect(73f,849f,930f,958f,6f,6f,ink)
        print("USED",96f,934f,type.headline,89f,216f,color=stamp)
        print(value,901f,925f,type.label,58f,551f,true,stamp)
        ink.color = 0xEBF4E5D2.toInt()
        drawPath(paper.stampWear,ink)
        restore()
    }

    fun stub(canvas: Canvas) = with(canvas) {
        print("MY DECISION",76f,1106f,type.label,39f,770f,tracking=.075f)
        print("I've decided to end the",76f,1203f,type.statement,69f,850f,tracking=.001f)
        print("block early, and I accept",76f,1275f,type.statement,69f,850f,tracking=.001f)
        print("the consequences of",76f,1347f,type.statement,69f,850f,tracking=.001f)
        print("that choice.",76f,1419f,type.statement,69f,850f,tracking=.001f)
        ink.color = 0x39F1DBBB
        drawBitmap(paper.blackWear,0f,0f,ink)
    }

    fun description(leftMs: Long, finishMs: Long): String = when(data.state) {
        PaperState.EMPTY -> "No tickets left. ${data.sessionName}. ${remainingText(leftMs)} remaining. Ends " +
            timeFormat.format(Instant.ofEpochMilli(finishMs).atZone(ZoneId.systemDefault()))
        PaperState.USED -> "Block ended early. ${data.sessionName}. ${data.duration}. Ticket cost $cost. Used $imprint"
        PaperState.UNUSED -> "End the block? Your focus block is still active. ${data.sessionName}. " +
            "${data.duration}. Ticket cost $cost. My decision. I've decided to end the block early, " +
            "and I accept the consequences of that choice."
    }
}
