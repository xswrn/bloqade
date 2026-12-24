package com.bloqade.app.ui.preview

import android.graphics.Typeface
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.bloqade.app.ui.components.background.BloqadeDotGridBackground
import com.bloqade.app.ui.components.clock.*
import com.bloqade.app.ui.focus.*
import com.bloqade.app.ui.theme.*
import java.time.LocalDateTime

private val activeCases = linkedMapOf(
    "tear" to "Paper · Tear playground",
    "unused" to "Paper · Complete ticket",
    "quickTicket" to "Paper · Quick Block",
    "routineTicket" to "Paper · Long routine",
    "currency" to "Paper · Currency",
    "used" to "Paper · Used",
    "zero" to "Paper · No tickets",
    "home" to "Active Home · DND ON", "off" to "Active Home · DND OFF",
    "dock" to "Active Home · Dock open", "compactHome" to "Compact · 360 × 800",
    "largeHome" to "Large · 412 × 915", "liveHome" to "Active Home · Local time",
    "c0" to "Collapsed · 0%",
    "c25" to "Collapsed · 25%",
    "c50" to "Collapsed · 50%",
    "c75" to "Collapsed · 75%",
    "e0" to "Expanded · 0%",
    "e25" to "Expanded · 25%",
    "e50" to "Expanded · 50%",
    "e75" to "Expanded · 75%",
    "e99" to "Expanded · 99%",
    "ticket0" to "Tickets · 0",
    "ticket1" to "Tickets · 1",
    "ticket3" to "Tickets · 3",
    "ticket10" to "Tickets · 10",
    "widgets" to "Widgets",
    "apps0" to "Allowed Apps · 0",
    "apps1" to "Allowed Apps · 1",
    "apps4" to "Allowed Apps · 4",
    "apps8" to "Allowed Apps · 8",
    "apps9" to "Allowed Apps · 9"
)

private val cases = linkedMapOf(
    "reference" to "10:42 AM", "live" to "Local time", "numerals" to "All numerals",
    "type" to "Type comparison", "0111" to "01:11 AM", "0808" to "08:08 AM",
    "1159" to "11:59 AM", "noon" to "12:00 PM", "midnight" to "12:00 AM"
)

class DesignPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var dark by rememberSaveable { mutableStateOf(!intent.getBooleanExtra("light", false)) }
            var page by rememberSaveable {
                mutableStateOf(intent.getStringExtra("sample")?.takeIf { it == "quick" || it in cases || it in activeCases })
            }
            val focus = page in activeCases
            val useDark = dark || focus || page == "quick"
            DisposableEffect(useDark) {
                val bars = if (useDark) SystemBarStyle.dark(0) else SystemBarStyle.light(0, 0)
                enableEdgeToEdge(bars, bars)
                onDispose { }
            }
            BackHandler(page != null) { page = null }
            if (page == "quick") {
                com.bloqade.app.ui.idle.IdleScreen()
            } else if (page=="tear") {
                BloqadeTheme(darkTheme=true) {
                    com.bloqade.app.ui.ticket.TearPlayground(requireNotNull(previewTicket("unused"))) { page=null }
                }
            } else if (focus) {
                HomeSample(requireNotNull(page))
            } else BloqadeTheme(darkTheme = dark) {
                BloqadeDotGridBackground(Modifier.fillMaxSize()) {
                    when (val key = page) {
                        null -> PreviewMenu(dark, { dark = it }, { page = it })
                        "numerals" -> Numerals()
                        "type" -> TypeComparison()
                        "live" -> FocusTimeLayer(rememberLocalMinute())
                        else -> {
                            val fixed = when (key) {
                                "noon" -> "1200"
                                "midnight" -> "0000"
                                "reference" -> "1042"
                                else -> key
                            }
                            FocusTimeLayer(LocalDateTime.of(2023, 5, 1,
                                fixed.take(2).toInt(), fixed.takeLast(2).toInt()))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewMenu(dark: Boolean, setDark: (Boolean) -> Unit, show: (String) -> Unit) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
        .padding(BloqadeDimensions.margin)) {
        Text("Design preview", style = BloqadeType.countdown)
        Spacer(Modifier.height(BloqadeDimensions.gap))
        Text("Back returns to this menu", style = BloqadeType.control)
        Spacer(Modifier.height(BloqadeDimensions.gap))
        TextButton({ show("quick") }, Modifier.fillMaxWidth()) {
            Text("Quick Block · Idle navigation", Modifier.fillMaxWidth(), style = BloqadeType.date)
        }
        Text("Active Home uses simulated DND. Dark only.", style = BloqadeType.control)
        activeCases.forEach { (id, title) ->
            TextButton({ show(id) }, Modifier.fillMaxWidth()) {
                Text(title, Modifier.fillMaxWidth(), color = bloqadeColors.text, style = BloqadeType.date)
            }
        }
        Text("Clock studies", style = BloqadeType.control)
        Row(horizontalArrangement = Arrangement.spacedBy(BloqadeDimensions.gap)) {
            listOf(true, false).forEach {
                FilterChip(dark == it, { setDark(it) }, { Text(if (it) "Dark" else "Light") })
            }
        }
        cases.forEach { (id, title) ->
            TextButton({ show(id) }, Modifier.fillMaxWidth()) {
                Text(title, Modifier.fillMaxWidth(), color = bloqadeColors.text, style = BloqadeType.date)
            }
        }
    }
}

@Composable
private fun HomeSample(sample: String) {
    val now = if (sample == "liveHome") rememberLocalMinute()
        else LocalDateTime.of(2023, 5, 1, 10, 42)
    val percent = sample.drop(1).toIntOrNull() ?: 25
    val demo = listOf("Clock","Notes","Calculator","Calendar","Maps","Reader","Music","Weather","Camera")
        .take(sample.removePrefix("apps").toIntOrNull() ?: 4).associateWith { it }
    val ticket = remember(sample) { previewTicket(sample) }
    val paper = sample in setOf("unused","quickTicket","routineTicket","currency","used","zero")
    val state = FocusScreenState(sample!="off", sample=="dock",
        left=if (paper) 1_842_000L else (100-percent)*84000L, expanded=paper || sample.startsWith("e") || sample.startsWith("ticket"),
        ticketData=ticket, previewPaper=paper,
        tickets=if (sample=="zero") 0 else sample.removePrefix("ticket").toIntOrNull() ?: 1,
        page=when { sample=="widgets" -> -1; sample.startsWith("apps") -> 1; else -> 0 },apps=demo)
    val viewport = when (sample) {
        "compactHome" -> DpSize(360.dp, 800.dp)
        "largeHome" -> DpSize(412.dp, 915.dp)
        else -> null
    }
    if (viewport == null) {
        ActiveFocusScreen(now, state)
    } else {
        // Fit a logical phone viewport into the real display without fake chrome.
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black),
            contentAlignment = Alignment.Center) {
            val density = minOf(constraints.maxWidth / viewport.width.value,
                constraints.maxHeight / viewport.height.value)
            CompositionLocalProvider(LocalDensity provides Density(density, LocalDensity.current.fontScale)) {
                ActiveFocusScreen(now, state, Modifier.size(viewport.width, viewport.height))
            }
        }
    }
}

@Composable
private fun Numerals() {
    val colors = bloqadeColors
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
        .padding(BloqadeDimensions.margin), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        listOf(hours, minutes).forEachIndexed { index, glyphs ->
            Text(if (index == 0) "HOURS" else "MINUTES", style = BloqadeType.control)
            repeat(2) { line ->
                Canvas(Modifier.fillMaxWidth().aspectRatio(4.6f).semantics {
                    contentDescription = if (line == 0) "0 1 2 3 4" else "5 6 7 8 9"
                }) {
                    val step = size.width / 5
                    val p = step / 7.5f
                    for (i in 0..4) drawNumeral(glyphs[line * 5 + i],
                        androidx.compose.ui.geometry.Offset(step * (i + .5f) - 2 * p, p), p, colors.text)
                }
            }
            Spacer(Modifier.height(BloqadeDimensions.gap))
        }
    }
}

@Composable
private fun TypeComparison() {
    val condensed = remember {
        val family = Typeface.create("sans-serif-condensed", Typeface.NORMAL)
        FontFamily(Typeface.create(family, 300, false))
    }
    val options = listOf(
        "Android Monospace" to BloqadeType.date,
        "Condensed Light" to BloqadeType.date.copy(fontFamily = condensed, fontWeight = FontWeight.Light),
        "Sans Light" to BloqadeType.date.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light)
    )
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
        .padding(BloqadeDimensions.margin), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        options.forEach { (label, style) ->
            Text(label, color = bloqadeColors.secondary, style = BloqadeType.control)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("MONDAY\n01\nMAY", "AM\nPM", "10:42\n11:59\n12:00").forEach { sample ->
                    Text(sample, style = style)
                }
            }
            Text("0123456789", style = style.copy(fontSize = 28.sp, lineHeight = 32.sp))
            Spacer(Modifier.height(BloqadeDimensions.gap))
        }
    }
}
