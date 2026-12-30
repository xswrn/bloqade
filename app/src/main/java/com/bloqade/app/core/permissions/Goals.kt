package com.bloqade.app.core.permissions

import android.app.*
import android.content.*
import android.os.Build
import com.bloqade.app.blocking.engine.SessionEngine
import com.bloqade.app.data.local.*
import com.bloqade.app.domain.FocusHistory
import com.bloqade.app.ui.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.*
import javax.inject.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal fun focusedMillis(rows: List<FocusInterval>, date: LocalDate, zone: ZoneId): Long {
    val from = date.atStartOfDay(zone).toInstant().toEpochMilli()
    val until = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return rows.sumOf { (minOf(until, it.finished) - maxOf(from, it.started)).coerceAtLeast(0L) }
}

@Singleton
class Goals @Inject constructor(@param:ApplicationContext private val context: Context,
    private val db: SessionDatabase, private val engine: SessionEngine) {
    val prefs = context.getSharedPreferences("goal", Context.MODE_PRIVATE)
    val minutes get() = prefs.getInt("minutes",120)
    val time get() = prefs.getInt("time",1200)
    val enabled get() = prefs.getBoolean("enabled",false)
    private val alarm = context.getSystemService(AlarmManager::class.java)
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val reminderLock = Mutex()
    private val wake = PendingIntent.getBroadcast(context, 0,
        Intent(context, GoalReceiver::class.java).setAction("com.bloqade.app.GOAL"), PendingIntent.FLAG_IMMUTABLE)

    fun schedule() {
        if (!enabled || minutes <= 0) return alarm.cancel(wake)
        val now = ZonedDateTime.now()
        val local = LocalTime.of(time / 60, time % 60)
        var next = now.toLocalDate().atTime(local).atZone(now.zone)
        if (!next.isAfter(now)) next = next.toLocalDate().plusDays(1).atTime(local).atZone(now.zone)
        val at = next.toInstant().toEpochMilli()
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, wake)
    }

    suspend fun progress(): Pair<Int, Int> {
        val active = engine.refresh()
        val now = ZonedDateTime.now()
        val today = now.toLocalDate()
        val rows = db.sessions().analytics().first()
        val history = FocusHistory(rows, now.zone)
        var elapsed = history.total(today)
        if (active != null && active.source != com.bloqade.app.domain.Source.TEST && rows.none { it.id == active.id }) {
            val focused = active.duration - engine.remaining(active)
            val current = com.bloqade.app.domain.AnalyticsRecord(active.id, active.start, active.start + focused,
                false, active.corrections)
            elapsed += FocusHistory(listOf(current), now.zone).total(today)
        }
        val done = (elapsed / 60000).toInt()
        return done to history.streaks(today).current
    }

    suspend fun remind(): Unit = reminderLock.withLock {
        if (!enabled || minutes <= 0 || !manager.areNotificationsEnabled()) return
        // Flush a session that expired during sleep. Running and ticket-ended
        // sessions may count toward the daily goal, never toward this reminder.
        engine.refresh()
        val records = db.sessions().analytics().first()
        val now = ZonedDateTime.now()
        val today = now.toLocalDate()
        if (!enabled || minutes <= 0 || prefs.getString("sent",null) == today.toString()) return
        val left = FocusHistory(records, now.zone).streakMinutesLeft(today)
        if (left == 0) return
        manager.createNotificationChannel(NotificationChannel("streak", "Streak reminders", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context,0,Intent(context,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(context,"streak")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("Streak reminder")
            .setContentText("Complete $left more min of focus for today’s streak.").setContentIntent(open).setAutoCancel(true).build()
        try {
            manager.notify(314,notification)
            prefs.edit().putString("sent",today.toString()).apply()
        } catch (_: SecurityException) { /* notifications were disabled */ }
    }
}

@AndroidEntryPoint
class GoalReceiver : BroadcastReceiver() {
    @Inject lateinit var goals: Goals
    @Inject lateinit var scope: CoroutineScope
    override fun onReceive(context: Context, intent: Intent) {
        goals.schedule()
        if (intent.action != "com.bloqade.app.GOAL") return
        val pending = goAsync()
        scope.launch {
            try { goals.remind() }
            catch (e: Exception) { android.util.Log.w("Goals","Reminder unavailable",e) }
            finally { pending.finish() }
        }
    }
}
