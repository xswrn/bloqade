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
    private var departure = -1L
    private var focusIntent: Intent? = null
    private var lastEvent = 0L
    private var receivedAt = 0L
    private lateinit var policy: BlockingPolicy
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private val keyguard by lazy { getSystemService(KeyguardManager::class.java) }

    override fun onServiceConnected() {
        super.onServiceConnected()
        scope.coroutineContext.cancelChildren()
        clear()
        lastEvent = 0L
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
                if (it == null) {
                    clear()
                    monitor.retryWhenIdle()
                }
                else if (engine.current()?.source == com.bloqade.app.domain.Source.ROUTINE &&
                    unlocked() && !monitor.focusResumed && monitor.status.value.connected) {
                    focusIntent?.let { target ->
                        monitor.awaitFocus(it)
                        runCatching { startActivity(target) }.onFailure { monitor.failed() }
                    }
                }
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
        foreground = null
    }

    private fun unlocked() = power?.isInteractive == true && keyguard?.isKeyguardLocked == false

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            !::policy.isInitialized || event.eventTime < lastEvent) return
        handleWindow(event.packageName?.toString(), event.className?.toString(), event.eventTime)
    }

    private fun handleWindow(pkg: String?, name: String?, timestamp: Long) {
        val arrival = if (BuildConfig.DEBUG) SystemClock.elapsedRealtime() else 0L
        val received = SystemClock.uptimeMillis()
        val age = received - timestamp
        val probe = BuildConfig.DEBUG && pkg == "com.bloqade.probe"
        if (probe) Log.i("BloqBench", "event $arrival")
        if (!unlocked()) {
            clear()
            // A new activity can arrive just before keyguard reports unlocked.
            // Retain only the current event, briefly, never a pre-lock package.
            if (!pkg.isNullOrBlank() && power?.isInteractive == true && age in 0..300 &&
                engine.current() != null && !name.isNullOrBlank() && !name.startsWith("android.") &&
                !name.endsWith("Dialog") && policy.blocks(engine.current(), pkg)) {
                lastEvent = timestamp
                pending = scope.launch {
                    repeat(8) {
                        delay(50)
                        if (unlocked()) {
                            if (SystemClock.uptimeMillis() - received < 650) {
                                pending = null
                                handleWindow(pkg, name, lastEvent)
                            }
                            return@launch
                        }
                    }
                }
            }
            return
        }
        // Popups and transient views aren't app changes. They must not cancel
        // a pending redirect or refresh the lifetime of the last app event.
        if (pkg.isNullOrBlank()) return
        val active = engine.current()
        if (active == null && engine.knownIdle()) return
        if (active != null && pkg != foreground && pkg != packageName && !policy.blocks(active, pkg)) {
            lastEvent = timestamp
            clear()
            return
        }
        if (name.isNullOrBlank() ||
            name.startsWith("android.widget.") || name.startsWith("android.view.") ||
            name.endsWith("Dialog")) return
        lastEvent = timestamp
        receivedAt = received
        if (age > 5000L) {
            clear()
            if (policy.blocks(active, pkg)) monitor.failed()
            return
        }
        if (pkg == packageName) {
            // An activity event is not proof of window focus. Preserve the
            // verification deadline until onWindowFocusChanged acknowledges it.
            pending?.cancel()
            pending = null
            foreground = null
            return
        }
        // Never carry an acknowledgement across a new departure, even if
        // Android did not emit a window event for our own activity.
        if (pkg == foreground && pending?.isActive == true &&
            departure == monitor.departure && !monitor.delivered) return
        clear()
        foreground = pkg
        departure = monitor.departure
        pending = scope.launch {
            // Under load, the main thread can receive a batch of delayed events.
            // Let a newer foreground or allowlisted app supersede this one.
            if (age > 1500L) delay(100)
            val session = engine.current() ?: engine.refresh() ?: return@launch
            ensureActive()
            if (!policy.blocks(session, pkg)) return@launch
            // Unknown system surfaces without a launcher entry are never redirected.
            val launchable = withContext(Dispatchers.IO) {
                try { packageManager.getLaunchIntentForPackage(pkg) != null }
                catch (_: SecurityException) { false }
            }
            if (!launchable || foreground != pkg || !unlocked()) return@launch
            if (!awaitDeparture({ monitor.focusResumed }, {
                foreground == pkg && engine.current()?.id == session.id &&
                    SystemClock.uptimeMillis() - receivedAt <= 1500 && unlocked()
            })) return@launch
            departure = monitor.departure
            val launchIntent = focusIntent ?: return@launch monitor.failed()
            val target = if (BuildConfig.DEBUG && session.source == com.bloqade.app.domain.Source.TEST) {
                Intent(launchIntent).setClassName(packageName, "$packageName.ui.debug.DebugActivity")
            } else launchIntent
            monitor.awaitFocus(session.id)
            val exhausted = redirect(stillBlocked = {
                monitor.refresh()
                val health = monitor.status.value
                val live = engine.current()
                departure == monitor.departure && !monitor.focusResumed && !monitor.delivered &&
                    foreground == pkg && unlocked() && health.enabled && health.connected &&
                    live?.id == session.id && policy.blocks(live, pkg) &&
                    engine.current()?.id == session.id
            }, launch = {
                if (SystemClock.uptimeMillis() - receivedAt > 1500) {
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
