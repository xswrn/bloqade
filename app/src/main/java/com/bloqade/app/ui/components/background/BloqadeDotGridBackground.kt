package com.bloqade.app.ui.components.background

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import com.bloqade.app.ui.theme.BloqadeDimensions
import com.bloqade.app.ui.theme.bloqadeColors

@Composable
fun BloqadeDotGridBackground(
    modifier: Modifier = Modifier,
    dotOpacity: Float = 1f,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = bloqadeColors
    Box(modifier.drawWithCache {
        val step = BloqadeDimensions.gridPitch.toPx()
        val diameter = BloqadeDimensions.gridDiameter.toPx()
        // Anchor to the canvas origin, independently of content and insets.
        val rows = (size.height / step).toInt()
        val columns = (size.width / step).toInt()
        val dots = Path().apply {
            for (row in 0..rows) {
                for (column in 0..columns) {
                    val center = Offset((column + .5f) * step, (row + .5f) * step)
                    addOval(Rect(center, diameter / 2f))
                }
            }
        }
        onDrawBehind {
            drawRect(colors.background)
            drawPath(dots, colors.grid, alpha = dotOpacity * .55f)
        }
    }, content = content)
}
