package com.bloqade.app.ui.debug

import android.content.Intent
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import com.bloqade.app.ui.components.clock.rememberLocalMinute
import com.bloqade.app.ui.focus.ActiveFocusScreen
import com.bloqade.app.ui.focus.FocusScreenState
import com.bloqade.app.core.permissions.ProtectionMonitor
import javax.inject.Inject
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bloqade.app.blocking.policy.Health
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale

@AndroidEntryPoint
class DebugActivity : ComponentActivity() {
    private val model by viewModels<DebugViewModel>()

    @Inject lateinit var monitor: ProtectionMonitor

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        monitor.activityOpened()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        monitor.focused()
        val decor = window.decorView
        val session = model.countdown.value.session ?: return
        // A focus change or intent alone is not evidence of a rendered frame.
        decor.viewTreeObserver.registerFrameCommitCallback {
            if (decor.hasWindowFocus() && decor.isShown &&
                model.countdown.value.session?.id == session.id &&
                model.countdown.value.seconds > 0) {
                Log.i("BloqBench", "frame ${SystemClock.elapsedRealtime()}")
            }
        }
        decor.invalidate()
    }

    override fun onResume() {
        super.onResume()
        monitor.activityResumed()
        model.resume()
    }

    override fun onPause() {
        monitor.activityPaused()
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        if (intent.getBooleanExtra("analyticsPreview",false)) {
            androidx.core.view.WindowCompat.getInsetsController(window,window.decorView)
                .hide(androidx.core.view.WindowInsetsCompat.Type.statusBars())
            setContent {
                val today = java.time.LocalDate.of(2026,12,20)
                val samples = remember { kotlinx.coroutines.flow.flowOf(analyticsSamples(today)) }
                com.bloqade.app.ui.idle.IdleScreen(receipts=model.receipts,analytics=samples,previewDay=today)
            }
            return
        }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFFF47B20), onPrimary = Color.Black, surface = Color.Black
            )) {
                Surface(Modifier.fillMaxSize()) {
                    DebugScreen(model, settings = {
                        runCatching { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                            .onFailure { model.message.value = "Open Accessibility in Android Settings" }
                    }, open = { pkg ->
                        runCatching { startActivity(requireNotNull(packageManager.getLaunchIntentForPackage(pkg))) }
                            .onFailure { model.message.value = "App unavailable" }
                    })
                }
            }
        }
    }
}

@Composable
private fun DebugScreen(model: DebugViewModel, settings: () -> Unit, open: (String) -> Unit) {
    val timer by model.countdown.collectAsStateWithLifecycle()
    val protection by model.protection.collectAsStateWithLifecycle()
    val failed by model.storageFailed.collectAsStateWithLifecycle()
    val message by model.message.collectAsStateWithLifecycle()
    val apps by model.apps.collectAsStateWithLifecycle()
    val selected by model.selection.collectAsStateWithLifecycle()
    val ready by model.ready.collectAsStateWithLifecycle()
    var minutes by rememberSaveable { mutableIntStateOf(1) }
    val session = timer.session
    val allowed = session?.allowed ?: selected.orEmpty()
    val health = if (failed) Health.DEGRADED else protection.health(session != null)
    val labels = remember(apps) { apps.associate { it.pkg to it.label } }
    val time = String.format(Locale.ROOT, "%02d:%02d", timer.seconds / 60, timer.seconds % 60)
    LaunchedEffect(session?.id, session?.end, health) {
        Log.i("BloqBench", "state ${SystemClock.elapsedRealtime()} ${System.currentTimeMillis()} " +
            "${session?.end ?: 0} ${timer.seconds} $health")
    }
    val held by model.presentation.collectAsStateWithLifecycle()
    key((held ?: timer).session?.id) {
        var home by rememberSaveable { mutableStateOf(false) }
        if ((session != null || held!=null) && home) {
            BackHandler { home = false }
            com.bloqade.app.ui.SessionHome(model, held ?: timer, labels, open)
        } else LazyColumn(Modifier.safeDrawingPadding().padding(horizontal = 22.dp),
            contentPadding = PaddingValues(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("bloqade  /  DEBUG", color = MaterialTheme.colorScheme.primary,
                        fontFamily = FontFamily.Monospace)
                    if (session == null && ready) {
                        val context = androidx.compose.ui.platform.LocalContext.current
                        TextButton(onClick = {
                            context.startActivity(Intent(context,
                                com.bloqade.app.ui.preview.DesignPreviewActivity::class.java))
                        }) { Text("Design preview") }
                    }
                }
                if (session==null && ready) {
                    val policy=com.bloqade.app.data.local.TicketPolicy
                    val wallet by policy.current.collectAsStateWithLifecycle()
                    val balance by model.balance.collectAsStateWithLifecycle()
                    Text("Tickets · "+(if(wallet==policy.development) "development" else "simulation")+" · "+balance)
                    Row {
                        for (n in listOf(0,1,999)) TextButton({ policy.simulate(n) }) { Text("Sim $n") }
                        TextButton({ policy.simulate(null) }) { Text("Live") }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(if (session == null) "Session test" else "Focus session active",
                    style = MaterialTheme.typography.headlineMedium)
                if (session != null) Text(time, style = MaterialTheme.typography.displayLarge,
                    fontFamily = FontFamily.Monospace)
                else Text(if (ready && !failed) "No active session" else "Checking session")
            }
            item {
                Text("Protection · $health", style = MaterialTheme.typography.titleMedium)
                Text("Accessibility " + (if (protection.enabled) "enabled" else "off") +
                    (if (protection.connected) " · connected" else " · disconnected"))
                if (failed) Text("Session storage unavailable", color = MaterialTheme.colorScheme.error)
                if (message.isNotEmpty()) Text(message)
                if (health != Health.READY) Text("Blocking may be unavailable. The timer runs independently.")
            }
            if (session != null) {
                item {
                    TextButton(onClick = { home = true }) { Text("Open Active Home") }
                    Text("Back returns to allowed apps. The session keeps running.",
                        style = MaterialTheme.typography.bodySmall)
                }
                item { Text("Allowed apps", style = MaterialTheme.typography.titleLarge) }
                if (allowed.isEmpty()) item { Text("Essentials only") }
                items(allowed.sorted()) { pkg ->
                    OutlinedButton({ open(pkg) }, Modifier.fillMaxWidth()) { Text(labels[pkg] ?: pkg) }
                }
            }
            item {
                Text("Accessibility lets bloqade detect app switches and redirect blocked apps during a session. It uses window metadata only. Screen contents and typed text stay private. You can disable it anytime.",
                    style = MaterialTheme.typography.bodyMedium)
                TextButton(settings) { Text("Open Accessibility Settings") }
                Text("Verified redirects · ${protection.verified}", fontFamily = FontFamily.Monospace)
            }
            if (session == null) {
                item {
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 5, 15).forEach { n ->
                            FilterChip(minutes == n, { minutes = n }, { Text("$n min") })
                        }
                    }
                    Button({ model.start(minutes) }, Modifier.fillMaxWidth(),
                        enabled = selected != null && ready) { Text("Start test session") }
                    Text("Allowed apps · ${allowed.size}", style = MaterialTheme.typography.titleLarge)
                    Text(if (allowed.isEmpty()) "Essentials only" else allowed.joinToString { labels[it] ?: it })
                }
                items(apps, key = { it.pkg }) { app ->
                    val checked = app.pkg in allowed
                    Row(Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox) {
                        model.toggle(app.pkg)
                    }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked, null)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(app.label)
                            Text(app.pkg, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
