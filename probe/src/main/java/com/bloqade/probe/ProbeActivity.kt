package com.bloqade.probe

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.widget.TextView

/** Test fixture only. No dependency on the blocking app. */
class ProbeActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        setContentView(TextView(this).apply {
            text = "Probe open"
            gravity = Gravity.CENTER
        })
    }

    override fun onResume() {
        super.onResume()
        Log.i("BloqBench", "target ${SystemClock.elapsedRealtime()}")
    }

    companion object {
        fun post(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)!!
            check(manager.areNotificationsEnabled())
            manager.createNotificationChannel(NotificationChannel("bench", "Tests",
                NotificationManager.IMPORTANCE_DEFAULT))
            val tap = PendingIntent.getActivity(context, 1,
                Intent(context, ProbeActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            manager.notify(1, Notification.Builder(context, "bench")
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .setContentTitle("Launch probe").setContentIntent(tap)
                .setOnlyAlertOnce(true).setAutoCancel(false).build())
        }
    }
}
