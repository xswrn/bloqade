package com.bloqade.app

import android.app.Application
import android.content.*
import com.bloqade.app.blocking.engine.RoutineScheduler
import kotlinx.coroutines.flow.*
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.*

@HiltAndroidApp
class Bloqade : Application() {
    @Inject lateinit var goals: com.bloqade.app.core.permissions.Goals
    @Inject lateinit var engine: com.bloqade.app.blocking.engine.SessionEngine
    @Inject lateinit var scheduler: RoutineScheduler
    @Inject lateinit var monitor: com.bloqade.app.core.permissions.ProtectionMonitor
    @Inject lateinit var scope: CoroutineScope

    @Inject lateinit var dnd: com.bloqade.app.core.permissions.SessionDnd

    override fun onCreate() {
        super.onCreate()
        // These broadcasts are system-only. Recheck after sleep because coroutine
        // delays on Android may use uptime and pause while the device sleeps.
        registerReceiver(object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                scope.launch { scheduler.refresh() }
            }
        }, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        })
        scope.launch {
            monitor.status.map { it.enabled && it.connected && !it.failed }
                .distinctUntilChanged().collect { scheduler.refresh() }
        }
        scope.launch {
            engine.session.map { it?.id }.distinctUntilChanged().drop(1)
                .filter { it == null }.collect { scheduler.refresh() }
        }
        goals.schedule()
        dnd.observe()
    }
}
