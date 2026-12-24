package com.bloqade.app.blocking.service

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.*
import android.os.PowerManager
import android.util.Log
import com.bloqade.app.BuildConfig
import android.os.SystemClock
import android.provider.Settings
import android.telecom.TelecomManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import com.bloqade.app.blocking.engine.SessionEngine
import com.bloqade.app.blocking.policy.*
import com.bloqade.app.core.permissions.ProtectionMonitor
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

@AndroidEntryPoint
class FocusService : AccessibilityService() {
    @Inject lateinit var engine: SessionEngine
    @Inject lateinit var monitor: ProtectionMonitor
    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private var pending: Job? = null
    private var foreground: String? = null
    private var attempted: String? = null
    private var focusIntent: Intent? = null
    private var lastEvent = 0L
    private lateinit var policy: BlockingPolicy
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private val keyguard by lazy { getSystemService(KeyguardManager::class.java) }

    override fun onServiceConnected() {
        super.onServiceConnected()
        scope.coroutineContext.cancelChildren()
        clear()
        policy = BlockingPolicy(essentials())
        // Resolve our fixed destination once per binding. Keep checking the
        // other package at launch time in case it has changed or disappeared.
        focusIntent = packageManager.getLaunchIntentForPackage(packageName)?.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_NO_ANIMATION
        )
        monitor.connection(true)
        if (focusIntent == null) monitor.failed()
        scope.launch {
            engine.refresh()
            engine.session.map { it?.id }.distinctUntilChanged().collect {
                if (it == null) clear()
            }
        }
        scope.launch {
            monitor.status.collect { if (!it.enabled || !it.connected) clear() }
        }
    }

    private fun essentials(): Set<String> = buildSet {
        add(packageName)
        addAll(listOf("android", "com.android.systemui", "com.android.settings",
            "com.android.phone", "com.android.server.telecom", "com.android.emergency",
            "com.android.incallui", "com.android.dialer", "com.google.android.dialer",
            "com.android.permissioncontroller", "com.google.android.permissioncontroller",
            "com.android.packageinstaller", "com.google.android.packageinstaller"))
        getSystemService(TelecomManager::class.java)?.defaultDialerPackage?.let { add(it) }
        getSystemService(InputMethodManager::class.java)?.enabledInputMethodList?.forEach {
            add(it.packageName)
        }
        listOf(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            Intent(Intent.ACTION_DIAL), Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)).forEach { intent ->
            intent.resolveActivity(packageManager)?.let { add(it.packageName) }
        }
    }

    private fun clear() {
        monitor.awaitFocus(null)
        pending?.cancel()
        pending = null
        attempted = null
        foreground = null
    }

    private fun unlocked() = power?.isInteractive == true && keyguard?.isKeyguardLocked == false

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val arrival = if (BuildConfig.DEBUG) SystemClock.elapsedRealtime() else 0L
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            !::policy.isInitialized || event.eventTime < lastEvent) return
        lastEvent = event.eventTime
        val pkg = event.packageName?.toString()
        val probe = BuildConfig.DEBUG && pkg == "com.bloqade.probe"
        if (probe) Log.i("BloqBench", "event $arrival")
        val name = event.className?.toString()
        if (pkg == packageName) {
            if (attempted != null && engine.current() != null &&
                name != null && name == focusIntent?.component?.className) {
                monitor.focused()
            }
            clear()
            return
        }
        // Ignore outgoing window events while our destination is already
        // resumed. A real switch can be handled immediately after onPause.
        if (monitor.focusResumed) return
        if (pkg.isNullOrBlank() || name.isNullOrBlank() || !unlocked() ||
            name.startsWith("android.widget.") || name.startsWith("android.view.") ||
            name.endsWith("Dialog") || SystemClock.uptimeMillis() - lastEvent > 1500) {
            clear()
            return
        }
        if (pkg == foreground && pending?.isActive == true) return
        if (pkg != foreground) clear()
        foreground = pkg
        pending = scope.launch {
            val session = engine.refresh() ?: return@launch
            ensureActive()
            if (attempted == session.id || !policy.blocks(session, pkg)) return@launch
            // Unknown system surfaces without a launcher entry are never redirected.
            if (packageManager.getLaunchIntentForPackage(pkg) == null) return@launch
            val launchIntent = focusIntent ?: return@launch monitor.failed()
            val target = if (BuildConfig.DEBUG && session.source == com.bloqade.app.domain.Source.TEST) {
                Intent(launchIntent).setClassName(packageName, "$packageName.ui.debug.DebugActivity")
            } else launchIntent
            attempted = session.id
            monitor.awaitFocus(session.id)
            val exhausted = redirect(stillBlocked = {
                monitor.refresh()
                val health = monitor.status.value
                val live = engine.current()
                !monitor.focusResumed && !monitor.delivered && foreground == pkg && unlocked() && health.enabled && health.connected &&
                    live?.id == session.id && policy.blocks(live, pkg) &&
                    engine.current()?.id == session.id
            }, launch = {
                if (SystemClock.uptimeMillis() - lastEvent > 1500) {
                    monitor.failed()
                    return@redirect
                }
                try {
                    if (probe) Log.i("BloqBench", "request ${SystemClock.elapsedRealtime()} $arrival")
                    startActivity(target)
                } catch (_: ActivityNotFoundException) {
                    monitor.failed()
                } catch (_: SecurityException) {
                    monitor.failed()
                }
            })
            if (exhausted) monitor.failed()
        }
    }

    override fun onInterrupt() = clear()

    override fun onUnbind(intent: Intent): Boolean {
        disconnect()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        disconnect()
        scope.cancel()
        super.onDestroy()
    }

    private fun disconnect() {
        clear()
        scope.coroutineContext.cancelChildren()
        monitor.connection(false)
    }
}
