package com.bloqade.app.ui.ticket

import android.content.res.Resources
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily
import android.util.Base64
import com.bloqade.app.R
import java.nio.ByteBuffer

// A single variable typeface supplies the printed headline, copy and stub.
internal class TicketTypography(private val resources: Resources) {
    private fun buffer(resource: Int): ByteBuffer {
        val decoded = resources.openRawResource(resource).use { Base64.decode(it.readBytes(), Base64.DEFAULT) }
        return ByteBuffer.allocateDirect(decoded.size).apply { put(decoded); rewind() }
    }

    private fun face(bytes: ByteBuffer, weight: Int, variable: Boolean = true): Typeface {
        val font = Font.Builder(bytes.duplicate()).setWeight(weight).apply {
            if (variable) setFontVariationSettings("'wght' $weight")
        }.build()
        return Typeface.CustomFallbackBuilder(FontFamily.Builder(font).build()).setStyle(font.style).build()
    }

    private val outfit = buffer(R.raw.ticket_outfit)
    val headline = face(outfit, 850)
    val statement = face(outfit, 720)
    val rows = face(outfit, 610)
    val support = face(outfit, 530)
    val label = face(buffer(R.raw.ticket_ibmplexmono), 600, false)
}
