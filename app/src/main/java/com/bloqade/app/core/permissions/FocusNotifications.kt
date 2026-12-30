package com.bloqade.app.core.permissions

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.bloqade.app.blocking.engine.SessionEngine
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

// In memory only, never retained beyond the active session or listener connection.
internal data class AllowedAlert(val key: String, val pkg: String, val title: String,
    val body: String, val time: Long)

internal object AlertFeed {
    val alerts = MutableStateFlow<List<AllowedAlert>>(emptyList())
}

@AndroidEntryPoint
class FocusNotifications : NotificationListenerService() {
    @Inject lateinit var engine: SessionEngine
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val prefs by lazy { getSharedPreferences("protection", MODE_PRIVATE) }
    private var connected = false
    private var refresh: Job? = null
    private val settingsChanged = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "allow") refreshAlerts()
    }

    override fun onListenerConnected() {
        if (connected) return
        connected = true
        prefs.registerOnSharedPreferenceChangeListener(settingsChanged)
        scope.launch {
            engine.refresh()
            engine.session.map { it?.id }.distinctUntilChanged().collect {
                if (connected) refreshAlerts()
            }
        }
    }

    private fun readAlert(item: StatusBarNotification): AllowedAlert? {
        if (item.user != android.os.Process.myUserHandle() ||
            item.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        return runCatching {
            val extras = item.notification.extras
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val body = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
            AllowedAlert(item.key,item.packageName,title,body,item.postTime)
                .takeIf { title.isNotBlank() || body.isNotBlank() }
        }.getOrNull()
    }

    private fun refreshAlerts() {
        refresh?.cancel()
        val allowed = prefs.getStringSet("allow", emptySet()).orEmpty().toSet()
        val id = engine.current()?.id
        AlertFeed.alerts.value = emptyList()
        if (!connected || id == null || allowed.isEmpty()) return
        refresh = scope.launch {
            val alerts = withContext(Dispatchers.IO) {
                runCatching { activeNotifications }.getOrNull().orEmpty().asSequence()
                    .filter { it.packageName in allowed }.mapNotNull(::readAlert)
                    .sortedByDescending { it.time }.toList()
            }
            if (connected && engine.current()?.id == id) AlertFeed.alerts.value = alerts
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (refresh?.isActive == true) refreshAlerts()
        AlertFeed.alerts.update { rows -> rows.filterNot { it.key == sbn.key } }
    }

    override fun onListenerDisconnected() {
        connected = false
        prefs.unregisterOnSharedPreferenceChangeListener(settingsChanged)
        AlertFeed.alerts.value = emptyList()
        scope.coroutineContext.cancelChildren()
    }
    override fun onDestroy() {
        onListenerDisconnected()
        scope.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (connected && sbn.packageName in prefs.getStringSet("allow",emptySet()).orEmpty()) {
            if (engine.current() == null) return
            if (refresh?.isActive == true) {
                refreshAlerts()
                return
            }
            val alert = readAlert(sbn)
            AlertFeed.alerts.update { rows ->
                val others = rows.filterNot { it.key == sbn.key }
                if (alert == null) others else (others + alert).sortedByDescending { it.time }
            }
            return
        }
        if (!connected || !prefs.getBoolean("filter", false) || sbn.isOngoing || !sbn.isClearable) return
        if (sbn.packageName in setOf(packageName, "android", "com.android.systemui",
                "com.android.phone", "com.android.server.telecom", "com.android.settings",
                "com.google.android.cellbroadcastreceiver", "com.android.cellbroadcastreceiver") ||
            sbn.packageName in prefs.getStringSet("allow", emptySet()).orEmpty()) return
        if (sbn.notification.category in setOf(Notification.CATEGORY_CALL, Notification.CATEGORY_ALARM,
                Notification.CATEGORY_SYSTEM, Notification.CATEGORY_SERVICE, "emergency", "safety")) return
        if (engine.knownIdle()) return
        scope.launch {
            val session = engine.current() ?: engine.refresh() ?: return@launch
            // Short snoozes limit lingering suppression after a ticket release.
            val left = engine.remaining(session)
            if (connected && left > 0 && engine.current()?.id == session.id) {
                runCatching { snoozeNotification(sbn.key, minOf(left, 60_000L)) }
            }
        }
    }
}
