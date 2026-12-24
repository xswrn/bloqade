package com.bloqade.app.core.permissions

import com.bloqade.app.blocking.engine.SessionEngine
import android.content.ComponentName
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.bloqade.app.blocking.policy.Protection
import com.bloqade.app.blocking.service.FocusService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.*

@Singleton
class ProtectionMonitor @Inject constructor(@ApplicationContext context: Context, private val engine: SessionEngine) {
    private val resolver = context.contentResolver
    private val component = ComponentName(context, FocusService::class.java)
    private val state = MutableStateFlow(Protection())
    val status = state.asStateFlow()
    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = refresh()
    }

    init {
        resolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
            false, observer
        )
        refresh()
    }

    fun refresh() {
        val enabled = try {
            Settings.Secure.getString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                ?.split(':')?.any { ComponentName.unflattenFromString(it) == component } == true
        } catch (_: SecurityException) { false }
        state.update { it.copy(enabled = enabled, connected = enabled && it.connected) }
    }

    fun connection(live: Boolean) {
        refresh()
        state.update { it.copy(connected = live, failed = false) }
    }

    // Main-thread acknowledgement. Intent delivery stops duplicate launches,
    // but only a focused window or matching activity event verifies success.
    private var waitingFor: String? = null
    var delivered = false
        private set

    fun awaitFocus(sessionId: String?) {
        waitingFor = sessionId
        delivered = false
    }

    // Window events from the outgoing app can arrive between resume and
    // the first focused frame, even after the original request was cleared.
    var focusResumed = false
        private set

    fun activityOpened() { delivered = true }

    fun activityResumed() {
        focusResumed = true
        activityOpened()
    }

    fun activityPaused() { focusResumed = false }

    fun focused() {
        val sessionId = engine.current()?.id
        if (waitingFor == null || sessionId != waitingFor) return
        waitingFor = null
        delivered = true
        state.update { it.copy(failed = false, verified = it.verified + 1) }
    }

    fun failed() = state.update { it.copy(failed = true) }
}
