package com.bloqade.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import com.bloqade.app.ui.theme.bloqadeColors

@Composable
fun RibbedThumb(color: Color, modifier: Modifier, ribs: Int = 7) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(color, cornerRadius = CornerRadius(w / 2))
        val step = h * .50f / (ribs - 1).coerceAtLeast(1)
        repeat(ribs) { index ->
            val y = h * .25f + step * index
            drawLine(Color.Black.copy(alpha = .13f), Offset(.25f * w, y), Offset(.75f * w, y),
                w * .035f, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = .105f), Offset(.25f * w, y + w * .026f),
                Offset(.75f * w, y + w * .026f), w * .012f, StrokeCap.Round)
        }
    }
}

@Composable
fun BloqadeMark(modifier: Modifier) {
    androidx.compose.foundation.Image(
        painter = androidx.compose.ui.res.painterResource(com.bloqade.app.R.drawable.bloqade_mark),
        contentDescription = null,
        modifier = modifier
    )
}

@Composable
fun BloqadeChevron(modifier: Modifier) {
    val ink = bloqadeColors.text
    Canvas(modifier) {
        val u = size.minDimension
        val peak = center - Offset(0f, .085f * u)
        val path = Path().apply {
            moveTo(peak.x - .245f * u, peak.y + .167f * u)
            lineTo(peak.x, peak.y)
            lineTo(peak.x + .245f * u, peak.y + .167f * u)
        }
        drawPath(path, ink, style = Stroke(.06f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
internal fun FocusIcon(widgets: Boolean, modifier: Modifier) {
    val ink = bloqadeColors.text
    Canvas(modifier) {
        val u = size.minDimension
        val outline = Stroke(u * .066f, join = StrokeJoin.Round)
        if (widgets) {
            for (i in 0..1) for (j in 0..1) {
                drawRoundRect(ink, Offset(.08f + i * .49f, .08f + j * .49f) * u,
                    Size(.35f * u, .35f * u), CornerRadius(.058f * u), style = outline)
            }
        } else {
            drawRoundRect(ink, Offset(.32f, .105f) * u, Size(u * .36f, u * .23f),
                CornerRadius(.065f * u), style = outline)
            drawRoundRect(ink, Offset(.045f, .29f) * u, Size(u * .91f, u * .59f),
                CornerRadius(.095f * u), style = outline)
            for (x in listOf(.28f, .72f)) drawLine(ink, Offset(x, .29f) * u,
                Offset(x, .88f) * u, outline.width * .8f)
        }
    }
}
