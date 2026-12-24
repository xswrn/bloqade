package com.bloqade.app.ui.components.clock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

private fun localMinute() = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)

/** One local reading feeds both date and clock. Android sends TIME_TICK at
 * minute boundaries to registered receivers, including after clock changes. */
@Composable
fun rememberLocalMinute(): LocalDateTime {
    val context = LocalContext.current
    var now by remember { mutableStateOf(localMinute()) }
    LifecycleResumeEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) { now = localMinute() }
        }
        // All actions in this filter are protected system broadcasts.
        context.registerReceiver(receiver, IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
        })
        now = localMinute()
        onPauseOrDispose { context.unregisterReceiver(receiver) }
    }
    return now
}
