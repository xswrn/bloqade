package com.bloqade.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.unit.sp

object BloqadeType {
    // Platform mono stays local. Keep this choice replaceable after review.
    private fun mono(size: Int, leading: Int, width: Float = 1f) = TextStyle(
        fontFamily = FontFamily.Monospace, fontSize = size.sp, lineHeight = leading.sp,
        textGeometricTransform = TextGeometricTransform(scaleX = width)
    )
    val date = mono(14, 16, .89f).copy(letterSpacing = .55.sp)
    val meridiem = mono(14, 16).copy(fontWeight = FontWeight.Medium)
    val control = mono(13, 16)
    val dnd = mono(10, 12).copy(fontWeight = FontWeight.Medium)
    val countdown = mono(30, 34)
    val secondary = mono(12, 16)
    val duration = mono(52, 56)
    val material = Typography(
        displayLarge = duration, headlineLarge = countdown,
        labelMedium = control, labelSmall = secondary, bodyMedium = date
    )
}
