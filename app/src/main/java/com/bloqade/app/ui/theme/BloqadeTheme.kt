package com.bloqade.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class BloqadeColors(
    val background: Color, val surface: Color, val text: Color,
    val secondary: Color, val grid: Color
) {
    val accent = Color(0xFFF47B20)
}


object QuickGrey {
    val tile = Color(0xFF1C1C1C)
    val track = Color(0xFF101010)
    val outline = Color(0xFF262626)
    val muted = Color(0xFF585858)
    val surface = Color(0xFF141414)
    val secondary = Color(0xFFAAAAA6)
}

private val dark = BloqadeColors(Color.Black, QuickGrey.surface, Color(0xFFFAF8F5),
    QuickGrey.secondary, Color.White.copy(alpha = .39f))
private val light = BloqadeColors(Color(0xFFF6F4EF), Color.Black, Color(0xFF171715),
    Color(0xFF62625E), Color.Black.copy(alpha = .17f))

private val LocalPalette = staticCompositionLocalOf { dark }
val bloqadeColors: BloqadeColors @Composable get() = LocalPalette.current

object BloqadeDimensions {
    val margin = 24.dp
    val gap = 12.dp
    val gridPitch = 21.5.dp
    val gridDiameter = .85.dp
    val minClockWidth = 176.dp
    val maxClockWidth = 310.dp
    const val dateLeft = .128f
    const val dateTop = .13f
    const val clockCenter = .38f
    const val clockWidth = .623f
    const val clockHeightLimit = .246f
    val capsule = RoundedCornerShape(50)
}

@Composable
fun BloqadeTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) dark else light
    val scheme = remember(colors) {
        val foundation = if (darkTheme) darkColorScheme() else lightColorScheme()
        foundation.copy(
            primary = colors.accent, onPrimary = Color.Black,
            background = colors.background, onBackground = colors.text,
            surface = colors.surface, onSurface = dark.text,
            onSurfaceVariant = colors.secondary, outline = QuickGrey.muted, outlineVariant = QuickGrey.outline,
            surfaceContainer = QuickGrey.tile, surfaceTint = Color.Transparent
        )
    }
    CompositionLocalProvider(LocalPalette provides colors) {
        MaterialTheme(colorScheme = scheme, typography = BloqadeType.material,
            shapes = Shapes(extraLarge = BloqadeDimensions.capsule)) {
            CompositionLocalProvider(LocalContentColor provides colors.text) {
                com.bloqade.app.ui.settings.ProvideFeedback(content)
            }
        }
    }
}
