package com.bloqade.app.ui.idle

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.bloqade.app.ui.components.ConsoleFrame
import com.bloqade.app.ui.components.background.BloqadeDotGridBackground
import com.bloqade.app.ui.theme.*
import com.bloqade.app.data.RoutineDraft

internal enum class Destination(val title: String) {
    Quick("Quick Block"), Routines("Routines"), Suitcases("Suitcases + Tickets"),
    Analytics("Analytics"), Settings("Settings")
}

private val selectionSaver = listSaver<QuickSelection, Any>(
    save = { listOf(it.totalMinutes, it.custom, it.rulerVisible) },
    restore = { QuickSelection(it[0] as Int, it[1] as Boolean, it[2] as Boolean) }
)

@Composable
fun IdleScreen(onStart: ((Int, Boolean) -> Unit)? = null, onSuitcase: (() -> Unit)? = null,
               busy: Boolean = false, receipts: kotlinx.coroutines.flow.Flow<List<com.bloqade.app.domain.Receipt>>? = null,
               slot: Int? = null, suitcaseNames: List<String> = emptyList(),
               routines: List<RoutineDraft> = emptyList(),
               editRoutine: (Int, RoutineDraft) -> Unit = { _, _ -> },
               requestProtection: () -> Unit = {},
               protectionHealth: com.bloqade.app.blocking.policy.Health = com.bloqade.app.blocking.policy.Health.OFF,
               analytics: kotlinx.coroutines.flow.Flow<List<com.bloqade.app.domain.AnalyticsRecord>> = kotlinx.coroutines.flow.flowOf(emptyList()),
               previewDay: java.time.LocalDate? = null,
               suitcasePage: (@Composable (Dp, Dp) -> Unit)? = null) {
    var routineIndex by rememberSaveable { mutableIntStateOf(0) }
    var clock by remember { mutableStateOf<Wheel?>(null) }
    fun closeClock() {
        clock?.stop()
        clock = null
    }
    var history by rememberSaveable { mutableStateOf(false) }
    var destination by rememberSaveable { mutableStateOf(if (previewDay == null) Destination.Quick else Destination.Analytics) }
    val saved = rememberSaveable(stateSaver = selectionSaver) { mutableStateOf(QuickSelection()) }
    val scope = rememberCoroutineScope()
    val feedback = com.bloqade.app.ui.focus.feedback(true)
    val wheel = remember(saved, scope, feedback) { Wheel(saved, scope, feedback) }
    val ruler = clock != null || wheel.selection.rulerVisible
    androidx.lifecycle.compose.LifecycleResumeEffect(wheel) { onPauseOrDispose { wheel.stop(); clock?.stop() } }
    BackHandler(ruler || destination != Destination.Quick) {
        if (clock != null) closeClock() else if (ruler) wheel.dismiss() else destination = Destination.Quick
    }
    if (history && receipts!=null) {
        com.bloqade.app.ui.ticket.UsedTickets(receipts) { history=false }
        return
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BloqadeTheme(darkTheme = true) {
            BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
                val safe = WindowInsets.safeDrawing.asPaddingValues()
                val bottom = safe.calculateBottomPadding()
                val dock = maxOf(maxHeight * .126f, bottom + 60.dp)
                val width = minOf(480.dp, maxWidth - safe.calculateLeftPadding(LayoutDirection.Ltr) -
                    safe.calculateRightPadding(LayoutDirection.Ltr))
                val inset = maxOf(0.dp, safe.calculateTopPadding() - maxHeight * .085f)
                val minimum = when(destination) {
                    Destination.Routines -> 640.dp
                    Destination.Analytics -> 676.dp
                    else -> 456.dp
                }
                val height = maxOf(maxHeight - dock - inset, width * 1.42f, minimum)
                val aboveDock = Modifier.fillMaxWidth().padding(bottom = dock).fillMaxHeight()
                BloqadeDotGridBackground(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(maxWidth * .137f)),
                    dotOpacity = if (destination == Destination.Analytics) 0f else .48f
                ) {
                    key(destination) { Box(aboveDock.then(if (ruler) Modifier.pointerInput(clock) {
                        detectTapGestures { if (clock != null) closeClock() else wheel.dismiss() }
                    } else Modifier).verticalScroll(rememberScrollState()).padding(top = inset),
                        contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.width(width).height(height)) {
                            if (destination == Destination.Analytics) {
                                com.bloqade.app.ui.analytics.AnalyticsPage(analytics,previewDay) { history=true }
                            } else if (destination == Destination.Suitcases && suitcasePage != null) {
                                suitcasePage(width, height)
                            } else if (destination == Destination.Routines && routines.isNotEmpty() && suitcaseNames.isNotEmpty()) {
                                val draft = routines[routineIndex]
                                RoutineEditor(width, height, routines, routineIndex, suitcaseNames, clock?.clockLabel,
                                    onTab = { closeClock(); routineIndex = it },
                                    onEdit = { closeClock(); editRoutine(routineIndex, it) },
                                    onTime = { start ->
                                        val label = if (start) "Start time" else "End time"
                                        val wasOpen = clock?.clockLabel == label
                                        closeClock()
                                        if (!wasOpen) {
                                            val initial = if (start) draft.start else draft.end
                                            val state = mutableStateOf(QuickSelection(initial, true, true))
                                            val index = routineIndex
                                            clock = Wheel(state, scope, feedback, label) { value ->
                                                editRoutine(index, if (start) draft.copy(start = value)
                                                    else draft.copy(end = value))
                                            }
                                        }
                                    })
                            } else if (destination == Destination.Settings && onStart != null) {
                                com.bloqade.app.ui.settings.SettingsPage(protectionHealth, requestProtection,
                                    Modifier.fillMaxSize().padding(top = height * .043f))
                            } else Mono(destination.title.uppercase(), width * .049f,
                                Modifier.offset(width * .083f, height * .088f).semantics { heading() },
                                tracking = .055f)
                            if (destination == Destination.Quick) {
                                QuickBlock(width, height, wheel, onStart, onSuitcase, busy, slot)
                            }
                        }
                    }
                }
                }
                ConsoleFrame(dock - maxWidth * .021f)
                IdleDock(destination, ruler, clock ?: wheel, slot,
                    Modifier.align(Alignment.BottomCenter).width(width).height(dock)
                        .padding(bottom = bottom)) { destination = it }
            }
        }
    }
}

// Keep mechanical labels proportional, with bounded growth for enlarged system text.
@Composable
internal fun Mono(value: String, size: Dp, modifier: Modifier = Modifier,
                  color: Color = bloqadeColors.text, bold: Boolean = false, tracking: Float = 0f) {
    val fontSize = with(LocalDensity.current) { (size * fontScale.coerceAtMost(1.12f)).toSp() }
    Text(value, modifier, color = color, maxLines = 1, softWrap = false,
        style = BloqadeType.control.copy(fontSize = fontSize, lineHeight = fontSize * 1.15f,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, letterSpacing = tracking.em))
}

@Composable
private fun QuickBlock(width: Dp, height: Dp, wheel: Wheel, start: ((Int, Boolean) -> Unit)?,
                       suitcase: (() -> Unit)?, busy: Boolean, slot: Int?) {
    val scale = minOf(width, height * .55f)
    DurationDisplay(wheel, scale, Modifier.fillMaxWidth().offset(y = height * .147f)
        .height(height * .218f))
    val preset by remember(wheel) { derivedStateOf {
        if (wheel.selection.custom) QuickSelection(custom = true) else wheel.selection
    } }
    Presets(preset, scale, wheel::select, Modifier.offset(y = height * .407f)
        .padding(start = width * .063f, end = width * .058f).fillMaxWidth().height(height * .445f))
    StartControls(scale, wheel, start, suitcase, busy, slot, Modifier.offset(y = height * .869f)
        .padding(start = width * .052f, end = width * .044f).fillMaxWidth().height(height * .09f))
}
