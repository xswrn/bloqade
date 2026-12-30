package com.bloqade.app.ui.settings

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.bloqade.app.ui.theme.*

internal enum class Mark { Shield, Wave, Target, Grid, Sliders, Bell, Person, Login, Fire, Calendar, Back, Next, Edit }

@Composable
internal fun Glyph(mark: Mark, sizeDp: Int = 26, color: Color = bloqadeColors.accent) {
    Canvas(Modifier.size(sizeDp.dp)) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            val pen = Stroke(1.55f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            fun line(vararg p: Int) = drawPath(Path().apply {
                moveTo(p[0].toFloat(), p[1].toFloat())
                for (i in 2 until p.size step 2) lineTo(p[i].toFloat(), p[i+1].toFloat())
            }, color, style = pen)
            fun ring(x: Int, y: Int, r: Float) =
                drawCircle(color, r, Offset(x.toFloat(), y.toFloat()), style = pen)
            when (mark) {
                Mark.Shield -> drawPath(Path().apply {
                    moveTo(12f,2f); lineTo(21f,5f); lineTo(21f,11f)
                    quadraticTo(21f,18f,12f,22f); quadraticTo(3f,18f,3f,11f)
                    lineTo(3f,5f); close()
                }, color, style = pen)
                Mark.Wave -> line(1,13,5,13,7,9,10,19,14,3,18,17,20,13,23,13)
                Mark.Target -> {
                    ring(12,12,8.5f); ring(12,12,3f)
                    line(12,1,12,3); line(12,21,12,23); line(1,12,3,12); line(21,12,23,12)
                }
                Mark.Grid -> for (x in listOf(3f,14f)) for (y in listOf(3f,14f))
                    drawRoundRect(color, Offset(x,y), Size(7f,7f), CornerRadius(2f),style=pen)
                Mark.Sliders -> for ((y,x) in listOf(5 to 10,12 to 17,19 to 9)) {
                    line(2,y,x-2,y); ring(x,y,2f); line(x+2,y,22,y)
                }
                Mark.Person -> {
                    ring(12,7,5f)
                    drawPath(Path().apply {
                        moveTo(3f,21f); cubicTo(3f,11f,21f,11f,21f,21f); close()
                    },color,style=pen)
                }
                Mark.Bell -> {
                    drawPath(Path().apply {
                        moveTo(3f,18f); cubicTo(9f,13f,3f,3f,12f,3f)
                        cubicTo(21f,3f,15f,13f,21f,18f); close()
                    },color,style=pen)
                    line(12,1,12,3); line(10,21,12,22,14,21)
                }
                Mark.Login -> { line(7,6,7,3,21,3,21,21,7,21,7,18); line(1,12,14,12); line(10,8,14,12,10,16) }
                Mark.Fire -> drawPath(Path().apply {
                    moveTo(10f,22f); cubicTo(0f,18f,4f,10f,7f,7f)
                    lineTo(9f,11f); quadraticTo(14f,6f,11f,1f)
                    quadraticTo(17f,4f,17f,10f); lineTo(19f,8f)
                    cubicTo(24f,14f,19f,22f,14f,22f)
                    cubicTo(8f,22f,12f,15f,14f,14f); quadraticTo(18f,19f,14f,22f)
                },color,style=pen)
                Mark.Calendar -> {
                    drawRoundRect(color,Offset(3f,5f),Size(18f,16f),CornerRadius(3f),style=pen)
                    line(3,10,21,10); line(7,2,7,7); line(17,2,17,7)
                    for (x in listOf(8,12,16)) ring(x,15,.3f)
                }
                Mark.Edit -> line(3,21,4,16,17,3,21,7,8,20,3,21)
                Mark.Back -> line(15,4,7,12,15,20)
                Mark.Next -> line(8,4,16,12,8,20)
            }
        }
    }
}

@Composable
internal fun Caption(value: String, size: Int = 16, color: Color = bloqadeColors.text,
                     modifier: Modifier = Modifier) {
    Text(value, modifier, color, fontSize = size.sp, fontFamily = FontFamily.Monospace,
        maxLines = 1, overflow = TextOverflow.Ellipsis)
}

internal fun Modifier.panel() = this.background(QuickGrey.tile, RoundedCornerShape(20.dp))

@Composable
internal fun SettingRow(mark: Mark, title: String, subtitle: String = "", action: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = action).heightIn(min = 68.dp)
        .padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Glyph(mark, 23)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Caption(title, 15)
            if (subtitle.isNotBlank()) Caption(subtitle, 12, QuickGrey.secondary)
        }
        Glyph(Mark.Next, 17, bloqadeColors.text)
    }
}
