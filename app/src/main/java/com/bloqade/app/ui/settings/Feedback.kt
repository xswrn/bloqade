package com.bloqade.app.ui.settings

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.bloqade.app.ui.theme.*

internal class FeedbackPreferences(context: Context) {
    private val store = context.getSharedPreferences("feedback", Context.MODE_PRIVATE)
    var sound by mutableStateOf(store.getBoolean("sound", true))
        private set
    var haptics by mutableStateOf(store.getBoolean("haptics", true))
        private set
    fun changeSound(value: Boolean) {
        sound = value
        store.edit().putBoolean("sound", value).apply()
    }
    fun changeHaptics(value: Boolean) {
        haptics = value
        store.edit().putBoolean("haptics", value).apply()
    }
}

internal val LocalFeedback = compositionLocalOf<FeedbackPreferences?> { null }

@Composable
internal fun ProvideFeedback(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val settings = remember(context) { FeedbackPreferences(context) }
    val system = LocalHapticFeedback.current
    val gated = remember(system, settings) {
        object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                if (settings.haptics) system.performHapticFeedback(hapticFeedbackType)
            }
        }
    }
    CompositionLocalProvider(LocalFeedback provides settings, LocalHapticFeedback provides gated,
        content = content)
}

@Composable
internal fun Rocker(label: String, checked: Boolean, legends: Boolean = false, change: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Column(Modifier.widthIn(min = 48.dp).semantics { contentDescription = label }
        .toggleable(checked, role = Role.Switch, onValueChange = change),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.size(36.dp, 58.dp).border(1.dp,QuickGrey.muted,shape)
            .background(Color.Black,shape).padding(3.dp).clip(RoundedCornerShape(6.dp))) {
            for (on in listOf(true,false)) {
                Box(Modifier.fillMaxWidth().weight(1f)
                    .background(if (checked && on) bloqadeColors.accent else if (!checked && !on)
                        QuickGrey.muted else QuickGrey.tile), contentAlignment = Alignment.Center) {
                    if (legends) Caption(if (on) "I" else "O")
                }
            }
        }
        if (!legends) Caption(label, 11, QuickGrey.secondary, Modifier.padding(top = 6.dp))
    }
}
