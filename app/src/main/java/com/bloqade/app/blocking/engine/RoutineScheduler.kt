package com.bloqade.app.blocking.engine

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.*
import android.os.Build
import com.bloqade.app.blocking.policy.Health
import com.bloqade.app.core.permissions.ProtectionMonitor
import com.bloqade.app.data.*
import com.bloqade.app.data.local.SessionDatabase
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val ROUTINE_WAKE = "com.bloqade.app.ROUTINE_WAKE"

@AndroidEntryPoint
class RoutineReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: RoutineScheduler
    @Inject lateinit var dnd: com.bloqade.app.core.permissions.SessionDnd
    @Inject lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ROUTINE_WAKE, "com.bloqade.app.DND_END", Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> Unit
            else -> if (Build.VERSION.SDK_INT < 31 ||
                intent.action != AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED) return
        }
        val pending = goAsync()
        scope.launch {
            try {
                dnd.reconcile()
                scheduler.refresh()
            } finally { pending.finish() }
        }
    }
}

class ScheduleError(message: String) : Exception(message)

@Singleton
class RoutineScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context, private val preferences: RoutinePreferences,
    private val allowed: AllowedPreferences, private val engine: SessionEngine,
    private val monitor: ProtectionMonitor, database: SessionDatabase
) {
    private val dao = database.sessions()
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private fun wake(code: Int) = PendingIntent.getBroadcast(context, code,
        Intent(context, RoutineReceiver::class.java).setAction(ROUTINE_WAKE), PendingIntent.FLAG_IMMUTABLE)
    private val exact = wake(1)
    private val backup = wake(2)
    private val mutex = Mutex()
    private var retryKey: String? = null
    private var retryDelay = 60_000L
    private var retryAt = 0L
    private fun retry(key: String, now: Long): Long {
        if (retryKey != key || retryAt - now > 300_000L) {
            retryKey = key
            retryDelay = 60_000L
        } else if (retryAt > now) return retryAt
        retryAt = now + retryDelay
        retryDelay = minOf(300_000L, retryDelay * 2)
        return retryAt
    }

    fun precise() = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()

    private fun arm(at: Long?) {
        if (at == null) {
            alarms.cancel(exact)
            alarms.cancel(backup)
            return
        }
        // Keep a separate fallback in case exact access is revoked after arming.
        // Stagger the revocation fallback. A successful exact delivery replaces it.
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, if (precise()) at + 15_000L else at, backup)
        if (precise()) try {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, exact)
        } catch (_: SecurityException) { /* Access changed between check and set. */ }
    }

    private suspend fun pending(list: List<RoutineDraft>, now: Long) =
        list.scheduledWindows(now)
            .filterNot { it.start <= now && dao.ran(it.key) }

    private fun ready(): Boolean {
        monitor.refresh()
        return monitor.status.value.health(false) == Health.READY
    }

    suspend fun refresh() = mutex.withLock {
        try {
            reconcile(preferences.load())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e("Routines", "Could not reconcile routines", e)
            arm(retry("storage", System.currentTimeMillis()))
        }
    }

    private suspend fun reconcile(list: List<RoutineDraft>) {
        engine.refresh()
        val now = System.currentTimeMillis()
        val windows = pending(list, now)
        var wake = windows.firstOrNull { it.start > now }?.start
        var waiting = false
        for (window in windows.takeWhile { it.start <= now }) {
            val packages = window.routine.suitcase?.let { allowed.folders.first().slots[it].packages }.orEmpty()
            if (!engine.startRoutine(window.key, window.end, packages, ::ready)) {
                waiting = true
                wake = minOf(wake ?: Long.MAX_VALUE, retry(window.key, now), window.end)
            }
        }
        if (!waiting) retryKey = null
        arm(wake)
    }

    suspend fun edit(index: Int, draft: RoutineDraft): List<RoutineDraft> = mutex.withLock {
        val list = preferences.load()
        val old = list[index]
        val now = System.currentTimeMillis()
        if (pending(list, now).any { it.slot == index && it.freeze <= now })
            throw ScheduleError("This routine is locked until its block ends.")
        val changed = !old.enabled || old.start != draft.start || old.days != draft.days || old.lock != draft.lock
        val updated = draft.copy(armedAt = if (changed) now else old.armedAt)
        if (updated.enabled) {
            if (updated.days == 0 || updated.duration == 0)
                throw ScheduleError("Select a weekday and a duration of 1 minute to 23 hours 59 minutes.")
            list.forEachIndexed { i, other ->
                if (i != index && updated.conflicts(other))
                    throw ScheduleError("This overlaps ${other.name}. Change the time or days.")
            }
            if (engine.refresh() != null) throw ScheduleError("A block has already started.")
        }
        val result = list.toMutableList().apply { set(index, updated) }
        withContext(NonCancellable) {
            preferences.save(result)
            reconcile(result)
        }
        result
    }

    suspend fun choose(index: Int, content: Suitcase?): Suitcases = mutex.withLock {
        if (content != null) {
            val now = System.currentTimeMillis()
            if (pending(preferences.load(), now).any { it.routine.suitcase == index && it.freeze <= now })
                throw ScheduleError("A locked routine uses this suitcase. You can edit it after the block.")
        }
        allowed.choose(index, content)
    }

    suspend fun quick(minutes: Int, packages: Set<String>, confirmed: Boolean): Boolean = mutex.withLock {
        val list = preferences.load()
        val windows = pending(list, System.currentTimeMillis())
        engine.startQuick(minutes, packages, confirmed) {
            val now = System.currentTimeMillis()
            val conflict = windows.firstOrNull { it.overlaps(now, now + minutes * 60_000L) }
            if (conflict != null) throw ScheduleError("Quick Block would overlap ${conflict.routine.name}. Choose a shorter block.")
            ready()
        }
    }
}
