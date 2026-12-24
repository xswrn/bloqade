package com.bloqade.app.ui.focus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bloqade.app.ui.components.RibbedThumb
import com.bloqade.app.ui.theme.*

@Composable
fun DndCapsule(enabled: Boolean, width: Dp, modifier: Modifier, known: Boolean,
               buzz: (Int) -> Unit, change: (Boolean) -> Unit) {
    val scope = rememberCoroutineScope()
    val grip = remember { Axis(if (enabled) 1 else 0,0,1,scope,Motion.dnd) }
    val travel = width * .84f
    val px = with(LocalDensity.current) { travel.toPx() }
    val snap = mechanicalClick(buzz)
    var pending by remember { mutableStateOf<Boolean?>(null) }
    fun request(value: Boolean) {
        if (pending == null && value != enabled) {
            pending = value
            change(value)
        }
        grip.settle(if (enabled) 1 else 0)
    }
    LaunchedEffect(enabled, pending) {
        grip.settle(if (enabled) 1 else 0)
        if (pending == enabled) snap()
        else if (pending != null) delay(1300)
        pending = null
    }
    val colors = bloqadeColors
    val tint = if (enabled) colors.accent else colors.secondary
    val label = if (!known) "DND unavailable" else if (enabled) "DND ON" else "DND OFF"
    Box(modifier.size(width, width * 2.32f)
        .background(colors.surface, BloqadeDimensions.capsule)
        .semantics(mergeDescendants = true) {
            contentDescription = label
            progressBarRangeInfo = ProgressBarRangeInfo(if (enabled) 1f else 0f,0f..1f)
            setProgress { request(it >= .5f); true }
        }, contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.offset(y = width * if (enabled) .25f else 1.65f)
            .size(width * .42f)) {
            val r = size.minDimension / 2
            drawCircle(tint, r)
            drawCircle(colors.surface, .82f * r, center + Offset(.73f * r, -.55f * r))
        }
        Box(Modifier.offset { IntOffset(0, (width * .14f + travel * grip.value).roundToPx()) }
            .size(width, width * 1.2f)
            .mechanicalDrag(grip, px, pending == null) { request(it == 1) },
            contentAlignment = Alignment.Center) {
            RibbedThumb(tint, Modifier.size(width * .65f, width * 1.2f), ribs = 6)
        }
    }
}
