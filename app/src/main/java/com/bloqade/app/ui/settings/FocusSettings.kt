package com.bloqade.app.ui.settings

import android.app.NotificationManager
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.bloqade.app.Bloqade
import com.bloqade.app.ui.theme.*
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

@Composable
internal fun FocusSettings() {
    val context = LocalContext.current
    val goals = (context.applicationContext as Bloqade).goals
    var minutes by remember { mutableIntStateOf(goals.minutes) }
    var time by remember { mutableIntStateOf(goals.time) }
    var enabled by remember { mutableStateOf(goals.enabled) }
    var status by remember { mutableStateOf("") }
    var denied by remember { mutableStateOf(false) }
    LaunchedEffect(minutes == 0) {
        if (minutes == 0) status = "Goal off"
        else try {
            val (done, streak) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                goals.progress()
            }
            status = "$done min today · $streak day streak"
        } catch (_: android.database.sqlite.SQLiteException) {
            status = "Progress unavailable"
        }
    }
    fun enable(on: Boolean) {
        enabled = on
        goals.prefs.edit().putBoolean("enabled",on).apply()
        goals.schedule()
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        denied = !it
        enable(it)
    }
    val orange = bloqadeColors.accent
    val buzz = com.bloqade.app.ui.focus.feedback(true)
    fun choose(value: Float) {
        val next = (value / 5).roundToInt().coerceIn(0,144) * 5
        if (minutes == next) return
        minutes = next
        buzz(com.bloqade.app.ui.focus.tick)
        goals.prefs.edit().putInt("minutes",minutes).apply()
        if (minutes == 0) enable(false)
    }
    Column(Modifier.fillMaxWidth().panel().padding(22.dp)) {
        Glyph(Mark.Target,31)
        Spacer(Modifier.height(9.dp))
        Caption("Daily goal",18)
        Text("%02d h %02d m".format(Locale.ROOT,minutes/60,minutes%60),
            Modifier.align(Alignment.CenterHorizontally).padding(vertical = 14.dp), fontSize = 40.sp,
            color = bloqadeColors.text, letterSpacing = 2.sp)
        val base = (minutes / 60 - 2).coerceIn(0,8)*60
        Canvas(Modifier.fillMaxWidth().height(66.dp).semantics {
            contentDescription = "Daily goal in minutes"
            progressBarRangeInfo = ProgressBarRangeInfo(minutes.toFloat(),0f..720f,143)
            setProgress { choose(it); true }
        }.pointerInput(Unit) {
            detectTapGestures { choose((minutes/60-2).coerceIn(0,8)*60 + (it.x/size.width-.06f)*240/.88f) }
        }.pointerInput(Unit) {
            var value = 0f
            detectHorizontalDragGestures(onDragStart = { value = minutes.toFloat() }) { change, dx ->
                change.consume()
                value = (value + dx * 240 / (.88f*size.width)).coerceIn(0f,720f)
                choose(value)
            }
        }) {
            val paint = android.graphics.Paint(1).apply {
                color = QuickGrey.secondary.toArgb()
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = 12.sp.toPx()
                typeface = android.graphics.Typeface.MONOSPACE
            }
            fun x(i: Int) = size.width*(.06f + .88f*i/240f)
            for (i in 0..240 step 5) {
                val major = i%60 == 0
                val height = if (major) 22.dp.toPx() else 8.dp.toPx()
                val y = 17.dp.toPx()
                drawLine(QuickGrey.muted,Offset(x(i),y-height/2),Offset(x(i),y+height/2),1.dp.toPx())
                if (major) drawContext.canvas.nativeCanvas.drawText("${(base+i)/60} h",x(i),49.dp.toPx(),paint)
            }
            val at = x(minutes-base)
            drawLine(orange,Offset(at,0f),Offset(at,34.dp.toPx()),2.dp.toPx())
        }
        Caption(status,11,QuickGrey.secondary)
    }
    Row(Modifier.fillMaxWidth().panel().padding(22.dp),verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Glyph(Mark.Fire,30); Spacer(Modifier.height(8.dp)); Caption("Streak reminders",17) }
        Rocker("Streak reminders",enabled,true) {
            denied = false
            when {
                !it -> enable(false)
                minutes == 0 -> android.widget.Toast.makeText(context,"Set a daily goal first", android.widget.Toast.LENGTH_SHORT).show()
                context.getSystemService(NotificationManager::class.java).areNotificationsEnabled() -> enable(true)
                Build.VERSION.SDK_INT >= 33 -> permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                else -> denied = true
            }
        }
    }
    Box(Modifier.panel()) {
        val formatted = LocalTime.of(time/60,time%60).format(DateTimeFormatter.ofPattern("h:mm a", Locale.US))
        SettingRow(Mark.Bell,"Remind me at   $formatted") {
            TimePickerDialog(context,{ _,hour,minute ->
                time = hour*60+minute
                goals.prefs.edit().putInt("time",time).apply()
                goals.schedule()
            },time/60,time%60,false).show()
        }
    }
    if (denied || enabled && !context.getSystemService(NotificationManager::class.java).areNotificationsEnabled())
        SettingRow(Mark.Bell,"Enable notifications") {
            context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,context.packageName))
        }
}
