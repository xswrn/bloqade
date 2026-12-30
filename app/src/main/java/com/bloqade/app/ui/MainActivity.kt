package com.bloqade.app.ui

import com.bloqade.app.ui.theme.QuickGrey

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bloqade.app.blocking.policy.Health
import com.bloqade.app.core.permissions.ProtectionMonitor
import com.bloqade.app.data.*
import com.bloqade.app.domain.Session
import com.bloqade.app.ui.components.clock.rememberLocalMinute
import com.bloqade.app.ui.focus.*
import com.bloqade.app.ui.idle.IdleScreen
import com.bloqade.app.ui.theme.*
import dagger.hilt.android.AndroidEntryPoint
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val model by viewModels<QuickViewModel>()
    @Inject lateinit var monitor: ProtectionMonitor

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        monitor.activityOpened()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideStatusBar()
            monitor.focused()
        }
    }

    private fun hideStatusBar() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
        }
    }

    override fun onResume() {
        super.onResume()
        monitor.activityResumed()
        model.resume()
        model.checkRoutines()
    }

    override fun onPause() {
        monitor.activityPaused()
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        hideStatusBar()
        setContent {
            BloqadeTheme(darkTheme = true) {
                val timer by model.countdown.collectAsStateWithLifecycle()
                val live by model.currentSession.collectAsStateWithLifecycle()
                val ready by model.ready.collectAsStateWithLifecycle()
                val apps by model.apps.collectAsStateWithLifecycle()
                val health by model.protection.collectAsStateWithLifecycle()
                val failed by model.storageFailed.collectAsStateWithLifecycle()
                val buzz = feedback(true)
                LaunchedEffect(model) { model.confirmations.collect { buzz(click) } }
                val presentation by model.presentation.collectAsStateWithLifecycle()
                val shown = presentation ?: timer
                val session = shown.session
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    if (session != null && (session.id == live?.id || presentation != null)) key(session.id) {
                        val labels = remember(apps) { apps.associate { it.pkg to it.label } }
                        SessionHome(model, shown, labels) { pkg ->
                            runCatching { startActivity(requireNotNull(packageManager.getLaunchIntentForPackage(pkg))) }
                                .onFailure { notice("App unavailable") }
                        }
                        val status = if (failed) Health.DEGRADED else health.health(true)
                        if (presentation == null && status != Health.READY) {
                            Text("Protection · $status", Modifier.align(Alignment.TopCenter)
                                .safeDrawingPadding().clickable { model.prompt.value = Prompt.Access }
                                .padding(12.dp), color = bloqadeColors.accent)
                        }
                    } else if (failed && live == null) {
                        Column(Modifier.align(Alignment.Center).padding(24.dp)) {
                            Text("Could not verify your saved session.", color = bloqadeColors.text)
                            Action("Retry") { model.resume(); model.checkRoutines() }
                        }
                    } else if (ready && live == null) {
                        QuickSetup(model, apps)
                    }
                    val dialog by model.prompt.collectAsStateWithLifecycle()
                    val dismiss = { model.prompt.value = null }
                    when (val p = dialog) {
                        is Prompt.RoutineError -> Panel("Routines", dismiss) {
                            Text(p.reason, color = bloqadeColors.text)
                        }
                        Prompt.AlarmAccess -> Panel("Alarms & reminders", dismiss) {
                            Text("Allow precise alarms for on-time routine starts. Return here and switch the routine on.", color = bloqadeColors.text)
                            Action("Open alarm settings") {
                                dismiss()
                                if (android.os.Build.VERSION.SDK_INT >= 31) runCatching { startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    android.net.Uri.parse("package:$packageName"))) }
                                    .onFailure { notice("Open Alarms & reminders in Android Settings") }
                            }
                        }
                        Prompt.Access -> Panel("Blocking access", dismiss) {
                            Text("bloqade uses Accessibility to detect app switches and redirect blocked apps. It checks app package names and window classes on this device. It does not save or share your app switches, read screen contents or collect typed text. You can disable access at any time. Enable bloqade and wait for it to connect.", color = bloqadeColors.text)
                            Action("Agree and open Accessibility Settings") {
                                dismiss()
                                runCatching { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                                    .onFailure { notice("Open Accessibility in Android Settings") }
                            }
                        }
                        is Prompt.Error -> Panel("Quick Block", dismiss) {
                            Text(p.reason, color = bloqadeColors.text)
                        }
                        is Prompt.Review -> {
                            val minutes = p.block.minutes
                            val minute = rememberLocalMinute()
                            val end = remember(minute, minutes) { java.time.ZonedDateTime.now().plusMinutes(minutes.toLong()) }
                            val names = p.block.packages.joinToString { pkg ->
                                apps.find { it.pkg == pkg }?.label ?: pkg
                            }
                            Panel(if (minutes > Session.STANDARD_MAX) "Extended block" else "Start block?", dismiss) {
                                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                                    Text("${minutes / 60} hr ${minutes % 60} min · Ends ${end.format(DateTimeFormatter.ofPattern("EEE HH:mm"))}", color = bloqadeColors.text)
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SuitcaseIcon(p.block.slot, bloqadeColors.accent, Modifier.size(24.dp))
                                        Text(p.block.suitcase ?: "None · Essentials only", color = bloqadeColors.text)
                                    }
                                    if (names.isNotEmpty()) Text("Allowed apps · $names", color = bloqadeColors.text)
                                    Text("Early exit requires one ticket. With zero tickets the block runs until expiry.", color = bloqadeColors.secondary)
                                }
                                Action("Confirm block") { model.confirm(p) }
                            }
                        }
                        null -> Unit
                    }
                }
            }
        }
    }

    private fun notice(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}

@Composable
private fun QuickSetup(model: QuickViewModel, apps: List<LauncherApp>) {
    val busy by model.busy.collectAsStateWithLifecycle()
    val folders by model.folders.collectAsStateWithLifecycle()
    val balance by model.balance.collectAsStateWithLifecycle()
    val chosen by model.useSelection.collectAsStateWithLifecycle()
    val routines by model.routines.collectAsStateWithLifecycle()
    var picking by rememberSaveable { mutableStateOf(false) }
    val protection by model.protection.collectAsStateWithLifecycle()
    IdleScreen(model::request, { picking = true }, busy, model.receipts, folders?.index.takeIf { chosen },
        suitcaseNames = folders?.slots?.map { it.name }.orEmpty(),
        routines = routines, editRoutine = model::editRoutine,
        analytics = model.analytics, requestProtection = { model.prompt.value = Prompt.Access },
        protectionHealth = protection.health(false)) { w, h ->
        folders?.let { SuitcasePage(it, apps, balance, busy, model, w, h) }
    }
    val all = folders ?: return
    if (picking) {
        Dialog(onDismissRequest = { picking = false }) {
            Column(Modifier.fillMaxWidth().background(bloqadeColors.surface, RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState()).padding(18.dp).selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SUITCASE", Modifier.padding(start = 6.dp, bottom = 8.dp),
                    color = bloqadeColors.text, fontFamily = FontFamily.Monospace)
                all.slots.forEachIndexed { index, item ->
                    SuitcaseOption(index, item.name, chosen && index == all.index, !busy) {
                        model.choose(index)
                        picking = false
                    }
                }
                SuitcaseOption(null, "None", !chosen, !busy) {
                    model.useSelection.value = false
                    picking = false
                }
            }
        }
    }
}

@Composable
private fun SuitcaseOption(slot: Int?, label: String, selected: Boolean, enabled: Boolean, pick: () -> Unit) {
    val ink = if (selected) bloqadeColors.accent else bloqadeColors.text
    val shape = RoundedCornerShape(16.dp)
    Row(Modifier.fillMaxWidth().clip(shape).background(QuickGrey.tile)
        .then(if (selected) Modifier.border(1.dp, ink, shape) else Modifier)
        .selectable(selected, enabled, Role.RadioButton, onClick = pick)
        .heightIn(min = 72.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        SuitcaseIcon(slot, ink, Modifier.size(38.dp))
        Text(label, Modifier.weight(1f), color = ink, fontFamily = FontFamily.Monospace)
        Canvas(Modifier.size(18.dp)) {
            drawCircle(ink, size.width * .44f, style = Stroke(1.5.dp.toPx()))
            if (selected) drawCircle(ink, size.width * .24f)
        }
    }
}

@Composable
internal fun HideDialogStatusBar() {
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(view) {
        // Modal sheets have a different window from the activity. Wait for attach
        // before requesting insets, including the first layout after show().
        val hide = Runnable {
            if (view.isAttachedToWindow) {
                val dialog = generateSequence(view as android.view.View?) { it.parent as? android.view.View }
                    .filterIsInstance<androidx.compose.ui.window.DialogWindowProvider>().firstOrNull()
                val window = dialog?.window
                if (window != null) {
                    @Suppress("DEPRECATION")
                    window.addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN)
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        hide(WindowInsetsCompat.Type.statusBars())
                    }
                } else if (android.os.Build.VERSION.SDK_INT >= 30) {
                    view.windowInsetsController?.hide(android.view.WindowInsets.Type.statusBars())
                }
            }
        }
        val listener = android.view.ViewTreeObserver.OnWindowFocusChangeListener { if (it) view.post(hide) }
        view.viewTreeObserver.addOnWindowFocusChangeListener(listener)
        view.post(hide)
        onDispose {
            view.removeCallbacks(hide)
            if (view.viewTreeObserver.isAlive) view.viewTreeObserver.removeOnWindowFocusChangeListener(listener)
        }
    }
}

@Composable
internal fun Panel(title: String, dismiss: () -> Unit, suitcaseSlot: Int? = null, body: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = dismiss) {
        HideDialogStatusBar()
        Column(Modifier.fillMaxWidth().background(bloqadeColors.surface, RoundedCornerShape(24.dp))
            .padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (suitcaseSlot != null) SuitcaseIcon(suitcaseSlot, bloqadeColors.accent, Modifier.size(26.dp))
                Text(title.uppercase(), color = bloqadeColors.text, fontFamily = FontFamily.Monospace)
            }
            body()
            Action("Cancel", dismiss)
        }
    }
}

@Composable
internal fun Action(label: String, run: () -> Unit) {
    Box(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = run)
        .heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace, color = bloqadeColors.accent)
    }
}
