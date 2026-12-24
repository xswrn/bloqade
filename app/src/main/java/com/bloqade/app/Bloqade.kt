package com.bloqade.app

import android.app.Application
import android.content.*
import com.bloqade.app.blocking.engine.SessionEngine
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.*

@HiltAndroidApp
class Bloqade : Application() {
    @Inject lateinit var engine: SessionEngine
    @Inject lateinit var scope: CoroutineScope

    @Inject lateinit var dnd: com.bloqade.app.core.permissions.SessionDnd

    override fun onCreate() {
        super.onCreate()
        // These broadcasts are system-only. Recheck after sleep because coroutine
        // delays on Android may use uptime and pause while the device sleeps.
        registerReceiver(object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                scope.launch { engine.refresh() }
            }
        }, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_USER_PRESENT)
        })
        dnd.observe()
    }
}
