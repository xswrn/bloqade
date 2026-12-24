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
               slot: Int? = null, suitcasePage: (@Composable (Dp, Dp) -> Unit)? = null) {
    var history by rememberSaveable { mutableStateOf(false) }
    var destination by rememberSaveable { mutableStateOf(Destination.Quick) }
    val saved = rememberSaveable(stateSaver = selectionSaver) { mutableStateOf(QuickSelection()) }
    val scope = rememberCoroutineScope()
    val feedback = com.bloqade.app.ui.focus.feedback(true)
    val wheel = remember(saved, scope, feedback) { Wheel(saved, scope, feedback) }
    val ruler by remember(wheel) { derivedStateOf { wheel.selection.rulerVisible } }
    androidx.lifecycle.compose.LifecycleResumeEffect(wheel) { onPauseOrDispose { wheel.stop() } }
    BackHandler(ruler || destination != Destination.Quick) {
        if (ruler) wheel.dismiss() else destination = Destination.Quick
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
                val height = maxOf(maxHeight - dock - inset, width * 1.42f, 456.dp)
                val aboveDock = Modifier.fillMaxWidth().padding(bottom = dock).fillMaxHeight()
                BloqadeDotGridBackground(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(maxWidth * .137f)),
                    dotOpacity = .48f
                ) {
                    key(destination) { Box(aboveDock.then(if (ruler) Modifier.pointerInput(Unit) {
                        detectTapGestures { wheel.dismiss() }
                    } else Modifier).verticalScroll(rememberScrollState()).padding(top = inset),
                        contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.width(width).height(height)) {
                            if (destination == Destination.Suitcases && suitcasePage != null) {
                                suitcasePage(width, height)
                            } else Mono(destination.title.uppercase(), width * .049f,
                                Modifier.offset(width * .083f, height * .088f).semantics { heading() },
                                tracking = .055f)
                            if (destination == Destination.Settings && onStart != null) {
                                com.bloqade.app.ui.focus.WidgetSelection(
                                    Modifier.offset(y = height * .17f).fillMaxWidth()
                                        .height(height * .75f).padding(horizontal = width * .083f)
                                )
                            }
                            if (destination==Destination.Analytics && receipts!=null) {
                                Mono("Used Tickets", width*.044f, Modifier.align(Alignment.BottomStart)
                                    .padding(start=width*.05f,bottom=28.dp)
                                    .clickable { history=true }.padding(16.dp),bloqadeColors.accent)
                            }
                            if (destination == Destination.Quick) {
                                QuickBlock(width, height, wheel, onStart, onSuitcase, busy, slot)
                            }
                        }
                    }
                }
                }
                ConsoleFrame(dock - maxWidth * .021f)
                IdleDock(destination, ruler, wheel, slot,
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
