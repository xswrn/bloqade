package com.bloqade.app.core.permissions

import android.app.*
import android.app.NotificationManager.*
import android.content.*
import android.net.Uri
import android.os.Bundle
import android.service.notification.Condition
import android.widget.TextView
import com.bloqade.app.blocking.engine.SessionEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class RuleInfoActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply {
            setPadding(64, 160, 64, 64)
            text = "bloqade focus\n\nDrag the moon control during a session to request priority interruptions. This rule ends with the session. Other Android modes may still apply."
        })
    }
}

data class DndReading(val access: Boolean = false, val filter: Int = INTERRUPTION_FILTER_UNKNOWN,
                      val owned: Boolean = false) {
    val enabled get() = filter != INTERRUPTION_FILTER_ALL && filter != INTERRUPTION_FILTER_UNKNOWN
}

fun shouldRelease(owner: String?, active: String?, manualOff: Boolean) =
    owner != null && (owner != active || manualOff)

@Singleton
class SessionDnd @Inject constructor(
    @param:ApplicationContext private val app: Context,
    private val engine: SessionEngine,
    private val scope: CoroutineScope
) {
    private val nm = requireNotNull(app.getSystemService(NotificationManager::class.java))
    private val saved = app.getSharedPreferences("focus_mode", Context.MODE_PRIVATE)
    private val lock = Mutex()
    private val reading = MutableStateFlow(DndReading())
    val state = reading.asStateFlow()
    private val feedback = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val notices = feedback.asSharedFlow()

    private val alarms = app.getSystemService(AlarmManager::class.java)
    private val expiry = PendingIntent.getBroadcast(app, 3,
        Intent(app, com.bloqade.app.blocking.engine.RoutineReceiver::class.java)
            .setAction("com.bloqade.app.DND_END"), PendingIntent.FLAG_IMMUTABLE)
    private var armed = -1L

    private fun scheduleCleanup(owner: String?, access: Boolean) {
        if (owner == null || !access) {
            if (armed != 0L) alarms.cancel(expiry)
            armed = 0L
            return
        }
        val session = engine.current()?.takeIf { it.id == owner }
        val now = android.os.SystemClock.elapsedRealtime()
        val at = now + (session?.let { engine.remaining(it) } ?: 60_000L)
        if (armed > now && kotlin.math.abs(armed - at) < 1000L) return
        if (android.os.Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, expiry)
                armed = at
                return
            } catch (_: SecurityException) { /* permission changed */ }
        }
        alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, expiry)
        armed = at
    }

    suspend fun reconcile() = sync(null, null)

    fun observe() {
        androidx.core.content.ContextCompat.registerReceiver(app, object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = refresh()
        }, IntentFilter().apply {
            addAction(ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED)
            if (android.os.Build.VERSION.SDK_INT >= 30) addAction(ACTION_AUTOMATIC_ZEN_RULE_STATUS_CHANGED)
        }, androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
        scope.launch {
            engine.refresh()
            engine.session.map { it?.id }.distinctUntilChanged().collect { session ->
                sync(null, null)
                val prefs = app.getSharedPreferences("protection", Context.MODE_PRIVATE)
                if (session != null && prefs.getBoolean("automatic", false) &&
                    prefs.getString("attempted", null) != session && nm.isNotificationPolicyAccessGranted) {
                    prefs.edit().putString("attempted", session).apply()
                    sync(session, true)
                }
            }
        }
    }

    fun refresh() { scope.launch { sync(null, null) } }
    fun request(id: String, enable: Boolean) {
        scope.launch {
            sync(id, enable)
            delay(650)
            sync(null, null)
            if (engine.current()?.id == id && reading.value.enabled != enable)
                feedback.tryEmit(if (enable) "Android did not enable DND" else "Another Android mode is active")
        }
    }

    private fun uri(id: String) = Uri.parse("condition://${app.packageName}/focus/$id")

    // Only withdraw our own condition. Never write the global interruption filter.
    private suspend fun sync(id: String?, enable: Boolean?) = withContext(Dispatchers.IO) {
        lock.withLock {
            try {
                val active = engine.refresh()?.id
                val access = nm.isNotificationPolicyAccessGranted
                var owner = saved.getString("session", null)
                val manual = id != null && active == id
                if (access && !engine.storageFailed.value) {
                    if (owner != null && shouldRelease(owner, active, manual && enable == false)) {
                        val key = uri(owner)
                        nm.automaticZenRules.filterValues { it.conditionId == key }.forEach { (rule, _) ->
                            nm.setAutomaticZenRuleState(rule, Condition(key, "Focus", Condition.STATE_FALSE))
                            check(nm.removeAutomaticZenRule(rule))
                        }
                        check(saved.edit().clear().commit())
                        owner = null
                    }
                    if (manual && enable == true && engine.current()?.id == id &&
                        nm.currentInterruptionFilter == INTERRUPTION_FILTER_ALL) {
                        val key = uri(id)
                        if (owner == null) {
                            check(saved.edit().putString("session", id)
                                .putInt("previous", nm.currentInterruptionFilter).commit())
                            owner = id
                        }
                        val rule = nm.automaticZenRules.entries.firstOrNull { it.value.conditionId == key }?.key
                            ?: nm.addAutomaticZenRule(AutomaticZenRule("bloqade focus", null,
                                ComponentName(app, RuleInfoActivity::class.java), key, null,
                                INTERRUPTION_FILTER_PRIORITY, true))
                        if (engine.current()?.id == id)
                            nm.setAutomaticZenRuleState(rule, Condition(key, "Focus", Condition.STATE_TRUE))
                    }
                }
                scheduleCleanup(owner, access)
                reading.value = DndReading(access, nm.currentInterruptionFilter, access && owner != null)
            } catch (e: RuntimeException) {
                reading.value = DndReading(false, runCatching { nm.currentInterruptionFilter }
                    .getOrDefault(INTERRUPTION_FILTER_UNKNOWN))
                runCatching { scheduleCleanup(saved.getString("session", null), nm.isNotificationPolicyAccessGranted) }
                feedback.tryEmit("Check Do Not Disturb access in Settings")
            }
        }
    }
}
