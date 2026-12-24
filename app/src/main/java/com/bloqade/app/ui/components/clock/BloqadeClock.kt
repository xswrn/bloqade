package com.bloqade.app.ui.components.clock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import com.bloqade.app.ui.theme.BloqadeType
import com.bloqade.app.ui.theme.bloqadeColors
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timeFormat = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
internal fun clockText(time: LocalTime): String = time.format(timeFormat)

internal object Matrix {
    const val width = 22f
    const val height = 18f
    const val aspect = width / height
    const val pitchY = 1.05f
    const val radius = .405f
    const val separatorRadius = .48f
    const val hourTop = .85f
    const val minuteTop = 10.95f
    const val separatorY = 8.42f
    const val labelX = 17.52f
    const val labelY = 10.25f
}

internal fun DrawScope.drawNumeral(
    dots: List<Dot>, origin: Offset, pitch: Float, color: Color
) {
    for (dot in dots) {
        drawCircle(color, Matrix.radius * pitch * dot.scale,
            origin + Offset(dot.x * pitch, dot.y * Matrix.pitchY * pitch))
    }
}

/** Two fixed cells per row. The suffix has its own gutter on the right. */
@Composable
fun BloqadeClock(time: LocalTime, modifier: Modifier = Modifier) {
    val label = clockText(time)
    val colors = bloqadeColors
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier.aspectRatio(Matrix.aspect).clearAndSetSemantics {
            contentDescription = label
        }) {
            val unit = maxWidth / Matrix.width
            Canvas(Modifier.fillMaxSize()) {
                val p = size.width / Matrix.width
                fun digit(i: Int, x: Float, y: Float, glyphs: List<List<Dot>>) {
                    drawNumeral(glyphs[label[i].digitToInt()], Offset(x * p, y * p), p, colors.text)
                }
                digit(0, 5.98f, Matrix.hourTop, hours)
                digit(1, 11.85f, Matrix.hourTop, hours)
                digit(3, 5.85f, Matrix.minuteTop, minutes)
                digit(4, 12.15f, Matrix.minuteTop, minutes)
                drawCircle(colors.accent, Matrix.separatorRadius * p, Offset(9.95f, Matrix.separatorY) * p)
                drawCircle(colors.accent, Matrix.separatorRadius * p, Offset(12.85f, Matrix.separatorY) * p)
            }
            Text(label.takeLast(2), Modifier.offset(unit * Matrix.labelX, unit * Matrix.labelY),
                style = BloqadeType.meridiem.copy(textDirection = TextDirection.Ltr),
                color = colors.text, maxLines = 1, softWrap = false)
        }
    }
}
