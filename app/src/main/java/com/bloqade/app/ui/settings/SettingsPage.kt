package com.bloqade.app.ui.settings

import android.appwidget.AppWidgetHost
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.TextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bloqade.app.blocking.policy.Health
import com.bloqade.app.ui.*
import com.bloqade.app.ui.focus.*
import com.bloqade.app.ui.theme.*

@Composable
private fun Tile(mark: Mark, title: String, subtitle: String, modifier: Modifier,
                 open: (() -> Unit)? = null, extra: @Composable ColumnScope.() -> Unit = {}) {
    Column(modifier.fillMaxWidth().panel().then(if (open != null) Modifier.clickable(onClick = open)
        else Modifier).padding(18.dp)) {
        Glyph(mark, 29)
        Spacer(Modifier.height(9.dp))
        Caption(title, 17)
        Spacer(Modifier.height(5.dp))
        subtitle.lines().forEach { Caption(it,12,QuickGrey.secondary) }
        extra()
    }
}

@Composable
internal fun SettingsPage(health: Health, requestProtection: () -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    val profile = remember { context.getSharedPreferences("profile",Context.MODE_PRIVATE) }
    var name by remember { mutableStateOf(profile.getString("name", "").orEmpty()) }
    var editing by rememberSaveable { mutableStateOf(false) }
    val feedback = LocalFeedback.current ?: return
    var page by rememberSaveable { mutableStateOf("Settings") }
    fun home() { page = if (page == "Allowlist" || page == "Do Not Disturb") "Protection" else "Settings" }
    BackHandler(page != "Settings") { home() }
    val ready = health == Health.READY
    Column(modifier.padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
            if (page != "Settings") Box(Modifier.size(44.dp).clickable { home() }, contentAlignment = Alignment.Center) {
                Glyph(Mark.Back,21,bloqadeColors.text)
            } else Spacer(Modifier.width(14.dp))
            Caption(page.uppercase(),21)
        }
        if (page == "Widgets") {
            WidgetSelection(Modifier.fillMaxSize())
            return@Column
        }
        key(page) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (page) {
                    "Settings" -> {
                        val count = remember { WidgetLayout(context).ordered(AppWidgetHost(context, FOCUS_WIDGET_HOST).appWidgetIds).size }
                        Row(Modifier.fillMaxWidth().clickable { page = "Profile" }.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Avatar(54)
                            Column(Modifier.weight(1f)) {
                                Caption(name.ifBlank { "Profile" },18)
                                Caption("View profile",12,QuickGrey.secondary)
                            }
                            Glyph(Mark.Next,18,bloqadeColors.text)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Tile(Mark.Shield,"Protection",if (ready) "Ready" else "Check access",
                                    Modifier.heightIn(min = 132.dp), { page = "Protection" })
                                Tile(Mark.Target,"Focus","Daily goal\nStreak reminders",
                                    Modifier.heightIn(min = 226.dp), { page = "Focus" })
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                Tile(Mark.Wave,"Feedback","Haptics and Sound",Modifier.heightIn(min = 226.dp)) {
                                    Spacer(Modifier.height(18.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                        Rocker("Haptics",feedback.haptics,change = feedback::changeHaptics)
                                        Rocker("Sound",feedback.sound,change = feedback::changeSound)
                                    }
                                }
                                Tile(Mark.Grid,"Widgets","$count / 4",Modifier.heightIn(min = 132.dp), { page = "Widgets" })
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            for (title in listOf("Privacy Policy","Terms of Use")) {
                                Box(Modifier.weight(1f).heightIn(min = 48.dp)
                                    .clickable { page = title }, contentAlignment = Alignment.Center) {
                                    Caption(title,13,QuickGrey.secondary)
                                }
                            }
                        }
                    }
                    "Privacy Policy" -> {
                        val sections = listOf(
                            "On this device" to "bloqade stores your profile, preferences, routines, selected apps, focus history and ticket receipts locally. This version has no cloud account, advertising or remote analytics. Removing app data deletes these records and resets the local starter ticket.",
                            "Blocking access" to "The Accessibility service checks app package names and window classes to return you to focus when a restricted app opens. It does not read screen text or typed input. App switches are not stored as a browsing history.",
                            "Notifications" to "With notification access, bloqade checks notifications to apply your filter. Titles and message text from allowed apps can appear during focus. Those cards are held in memory and cleared on session end or listener disconnection.",
                            "Calendar and widgets" to "Optional calendar access reads upcoming event titles and times for the dock. Android widgets are supplied by their own apps. Their actions can open other apps and are subject to those providers’ policies.",
                            "Controls" to "Android controls notification, calendar, Accessibility, alarm and Do Not Disturb permissions. You can revoke them in Android Settings. Revoking access can interrupt blocking or reminders."
                        )
                        sections.forEach { (heading, copy) ->
                            Column(Modifier.fillMaxWidth().panel().padding(16.dp)) {
                                Caption(heading, 16)
                                Spacer(Modifier.height(8.dp))
                                androidx.compose.material3.Text(copy, color = QuickGrey.secondary,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                            }
                        }
                    }
                    "Terms of Use" -> {
                        Caption("Coming soon",14,QuickGrey.secondary,Modifier.padding(16.dp))
                    }
                    "Focus" -> FocusSettings()
                    "Profile" -> {
                        Column(Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Avatar(116,true)
                            Spacer(Modifier.height(16.dp))
                            Caption(name.ifBlank { "Profile" },24)
                        }
                        Column(Modifier.panel()) {
                            SettingRow(Mark.Person,"Display name",name) { editing = true }
                            androidx.compose.material3.HorizontalDivider(Modifier.padding(horizontal=14.dp),color=QuickGrey.outline)
                            SettingRow(Mark.Login,"Account","Local profile") {
                                android.widget.Toast.makeText(context,"Saved on this device only", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    "Protection" -> {
                        Tile(Mark.Shield,if (ready) "Blocking ready" else "Check blocking",
                            if (ready) "Accessibility connected" else "Accessibility · ${health.name.lowercase()}",
                            Modifier.heightIn(min = 125.dp), requestProtection)
                        ProtectionOptions(page) { page = it }
                    }
                    "Allowlist", "Do Not Disturb" -> ProtectionOptions(page) { page = it }
                }
            }
        }
    }
    if (editing) {
        var draft by rememberSaveable { mutableStateOf(name) }
        Panel("Display name", { editing = false }) {
            TextField(draft, { draft = it }, singleLine = true)
            Action("Save") {
                name = draft.trim()
                profile.edit().putString("name",name).apply()
                editing = false
            }
        }
    }
}
