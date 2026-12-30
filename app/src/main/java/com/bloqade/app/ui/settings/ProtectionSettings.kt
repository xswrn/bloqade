package com.bloqade.app.ui.settings

import android.app.NotificationManager
import android.content.*
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.bloqade.app.core.permissions.FocusNotifications
import com.bloqade.app.data.AllowedPreferences
import com.bloqade.app.ui.theme.*

@Composable
internal fun ProtectionOptions(page: String, navigate: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("protection",Context.MODE_PRIVATE) }
    val nm = context.getSystemService(NotificationManager::class.java)
    val component = ComponentName(context,FocusNotifications::class.java)
    var dnd by remember { mutableStateOf(false) }
    var access by remember { mutableStateOf(false) }
    var automatic by remember { mutableStateOf(prefs.getBoolean("automatic",false)) }
    var filter by remember { mutableStateOf(prefs.getBoolean("filter",false)) }
    var allowed by remember { mutableStateOf(prefs.getStringSet("allow",emptySet()).orEmpty().toSet()) }
    LifecycleResumeEffect(page) {
        dnd = nm.isNotificationPolicyAccessGranted
        access = nm.isNotificationListenerAccessGranted(component)
        onPauseOrDispose { }
    }
    fun open(intent: Intent) {
        runCatching { context.startActivity(intent) }.onFailure {
            android.widget.Toast.makeText(context,"Open Android Settings", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    when(page) {
        "Protection" -> {
            Box(Modifier.panel()) {
                SettingRow(Mark.Grid,"App permissions") {
                    open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:${context.packageName}")))
                }
            }
            Box(Modifier.panel()) {
                SettingRow(Mark.Bell,"Do Not Disturb",if (automatic && !dnd) "Needs access" else if (automatic) "Automatic" else "Manual") {
                    navigate("Do Not Disturb")
                }
            }
            Box(Modifier.panel()) {
                SettingRow(Mark.Sliders,"Notification allowlist",if (filter && !access) "Needs access" else
                    "${allowed.size} apps" + if (filter) "" else " · Off") { navigate("Allowlist") }
            }
        }
        "Do Not Disturb" -> {
            Row(Modifier.fillMaxWidth().panel().padding(20.dp),verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Glyph(Mark.Bell)
                    Caption("Automatic",17)
                    Caption("During blocks",12,QuickGrey.secondary)
                }
                Rocker("Automatic Do Not Disturb",automatic,true) {
                    automatic = it
                    prefs.edit().putBoolean("automatic",it).apply()
                }
            }
            Box(Modifier.panel()) {
                SettingRow(Mark.Grid,"Do Not Disturb access",if (dnd) "Granted" else "Open Android settings") {
                    open(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                }
            }
            Text("Use the moon switch during a block for manual control. Automatic mode requests priority interruptions when a block starts. Android’s other modes still apply.",color = QuickGrey.secondary)
        }
        "Allowlist" -> {
            Row(Modifier.fillMaxWidth().panel().padding(18.dp),verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Caption("Snooze alerts")
                    Caption("During blocks",12,QuickGrey.secondary)
                }
                Rocker("Snooze alerts",filter,true) {
                    filter = it
                    prefs.edit().putBoolean("filter",it).apply()
                }
            }
            Text("Allowed notification titles and messages appear during focus and stay in memory only. Allow alerts from checked apps. Calls, alarms and essential system alerts stay available. Android may play an alert before snoozing it. Do Not Disturb still applies.",color = QuickGrey.secondary)
            Box(Modifier.panel()) {
                SettingRow(Mark.Bell,"Notification access",if (access) "Granted" else "Required for snoozing") {
                    open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
            }
            var search by rememberSaveable { mutableStateOf("") }
            TextField(search,{ search = it },Modifier.fillMaxWidth(),placeholder = { Text("Search apps") },singleLine = true)
            val apps by produceState(initialValue = emptyList<com.bloqade.app.data.LauncherApp>()) {
                value = AllowedPreferences(context.applicationContext).apps()
            }
            Column(Modifier.panel()) {
                apps.filter { it.label.contains(search,ignoreCase = true) }.forEach { app ->
                    Row(Modifier.fillMaxWidth().clickable {
                        allowed = if (app.pkg in allowed) allowed-app.pkg else allowed+app.pkg
                        prefs.edit().putStringSet("allow",allowed).apply()
                    }.padding(16.dp),verticalAlignment = Alignment.CenterVertically) {
                        Caption(app.label,14,modifier = Modifier.weight(1f))
                        Checkbox(app.pkg in allowed,null)
                    }
                }
            }
        }
    }
}
