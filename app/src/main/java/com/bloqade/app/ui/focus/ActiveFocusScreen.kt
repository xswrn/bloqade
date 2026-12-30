package com.bloqade.app.ui.focus

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.bloqade.app.ui.components.BloqadeChevron
import com.bloqade.app.ui.components.ConsoleFrame
import com.bloqade.app.ui.components.background.BloqadeDotGridBackground
import com.bloqade.app.ui.theme.*
import com.bloqade.app.ui.ticket.*
import java.time.LocalDateTime

data class FocusScreenState(
    val dndEnabled: Boolean, val dockOpen: Boolean,
    val left: Long = 6300000L, val duration: Long = 8400000L,
    val expanded: Boolean = false, val tickets: Int = 0,
    val page: Int = 0, val apps: Map<String,String> = emptyMap(),
    val haptics: Boolean = true, val dndKnown: Boolean = true,
    val ticketData: TicketData? = null, val previewPaper: Boolean = false
)

@Composable
fun ActiveFocusScreen(now: LocalDateTime, state: FocusScreenState, modifier: Modifier = Modifier,
                      changeDnd: ((Boolean) -> Unit)? = null, launch: ((String) -> Unit)? = null) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BloqadeTheme(darkTheme=true) {
            Console(now,state,modifier,changeDnd,launch)
        }
    }
}

@Composable
private fun Console(now: LocalDateTime, state: FocusScreenState, modifier: Modifier,
                    changeDnd: ((Boolean) -> Unit)?, launch: ((String) -> Unit)?) {
    val colors = bloqadeColors
    val scope = rememberCoroutineScope()
    val widgetList = androidx.compose.foundation.lazy.rememberLazyListState()
    val appsList = androidx.compose.foundation.lazy.rememberLazyListState()
    val widgetViews = rememberWidgetViews()
    val nav = remember { Axis(state.page,-1,1,scope,Motion.slider) }
    val dock = remember { Axis(if (state.dockOpen) 1 else 0,0,1,scope,Motion.dock) }
    var expanded by rememberSaveable { mutableStateOf(state.expanded) }
    var simulated by rememberSaveable { mutableStateOf(state.dndEnabled) }
    val unfold = animateFloatAsState(if (expanded) 1f else 0f, Motion.timer,label="Timer")
    val buzz = feedback(state.haptics)
    val ambient = rememberAmbient()
    val snap = mechanicalClick(buzz)
    val resources = androidx.compose.ui.platform.LocalResources.current
    var open by rememberSaveable { mutableStateOf(state.previewPaper) }
    var presenting by remember { mutableStateOf(open) }
    val progress = remember { Animatable(0f) }
    val stock by produceState<TicketStock?>(TicketStock.cached, expanded, presenting) {
        value = if (expanded || presenting) TicketStock.obtain(resources) else null
    }
    val details = state.ticketData ?: remember(state.duration) { TicketData("Quick Block", state.duration) }
    val liveTicket = LocalRedemption.current != null
    val finish = if (presenting && details.state == PaperState.EMPTY)
        System.currentTimeMillis() + state.left else 0L
    fun collapse() {
        if (expanded) { expanded=false; buzz(tick) }
    }
    fun settleDock(target: Int) {
        if (target==1) collapse()
        val changed = dock.target != target
        dock.settle(target) { if (changed) buzz(click) }
    }
    BackHandler(!presenting && (expanded || dock.target==1 || nav.target!=0)) {
        when {
            dock.target==1 -> settleDock(0)
            expanded -> collapse()
            else -> nav.settle(0, snap)
        }
    }
    BoxWithConstraints(modifier.fillMaxSize().background(Color.Black).clipToBounds()) {
        val safe = WindowInsets.safeDrawing.asPaddingValues()
        val right = safe.calculateRightPadding(LayoutDirection.Ltr)
        val bottom = safe.calculateBottomPadding()
        val w = maxWidth
        val h = maxHeight
        val scale = minOf(w,h*.495f,460.dp)
        val edge = w*.021f
        val notch = remember(scale, h) { NotchGeometry(scale, h) }
        val anchor = h * .632f
        val dockHeight = maxOf(h*.108f,bottom+78.dp)
        val dockPx = with(LocalDensity.current) { dockHeight.toPx() }
        val dragDock = rememberDraggableState { delta ->
            if (delta<0) collapse()
            dock.move(-delta/dockPx)
        }
        val gesture = Modifier.draggable(dragDock,Orientation.Vertical,
            onDragStopped={ settleDock(dock.destination(-it/dockPx)) })
        val fixed = Modifier.fillMaxSize()
        val center = minOf(h*.797f,h-bottom-scale*.34f)
        val left = safe.calculateLeftPadding(LayoutDirection.Ltr)
        val padding = PaddingValuesForFlow(safe.calculateTopPadding(),bottom,right,maxOf(left,right))
        val density = LocalDensity.current
        val space = remember(notch,anchor,center,edge,padding,nav.target,density) {
            with(density) { flowSpace(notch,anchor,center,scale,edge,padding,nav.target) }
        }
        val diameter = scale*.19f
        val hideConsole = if (presenting) Modifier.clearAndSetSemantics { } else Modifier
        Box(fixed.then(hideConsole).graphicsLayer {
            scaleX = 1-progress.value*.054f
            scaleY = scaleX
            alpha = (1f-progress.value*1.3f).coerceIn(0f,1f)
        }) {
            BloqadeDotGridBackground(fixed.clip(androidx.compose.foundation.shape.RoundedCornerShape(scale*.13f))) {
                when (nav.target) {
                    -1 -> Widgets(space,widgetList,widgetViews)
                    1 -> Allowed(state.apps, launch,space,appsList)
                    else -> FocusTimeLayer(now)
                }
            }
            ConsoleFrame(dockHeight) { dock.value }
            val cap = (scale*.143f).coerceIn(46.dp,66.dp)
            if (nav.target == 0) DndCapsule(changeDnd?.let { state.dndEnabled } ?: simulated, cap,
                Modifier.align(Alignment.TopEnd).offset(-(right+w*.057f),maxOf(safe.calculateTopPadding()+2.dp,h*.084f)),
                state.dndKnown,buzz,changeDnd ?: { simulated=it })
            FocusNavigationNotch(notch, edge, right, nav, dock, snap,
                Modifier.align(Alignment.TopEnd).offset(y = anchor - notch.height / 2)
                    .graphicsLayer { translationX = size.width*dock.value })
            Canvas(Modifier.align(Alignment.TopEnd).offset {
                // Track the moving rail until its inner edge meets the perimeter.
                val shift = (maxOf(48.dp, notch.width) + right) * dock.value
                val boundary = maxOf(edge, notch.width - shift)
                IntOffset(-(right + boundary + notch.indicatorGap).roundToPx(),
                    (anchor + notch.travel * nav.value - notch.dot / 2).roundToPx())
            }.size(notch.dot).graphicsLayer { alpha = dock.value.segment(.35f,1f) }) {
                drawCircle(colors.accent)
            }

            if (expanded || dock.target==1) Box(fixed.pointerInput(expanded,dock.target) {
                detectTapGestures { if (expanded) collapse() else settleDock(0) }
            })
            val timer = Modifier.offset { IntOffset(0,(center-dockHeight*dock.value*.84f).roundToPx()) }
            TimerEdge(timer.offset(y=-scale*.18f).size(scale,scale*.36f),
                completion(state.left,state.duration),state.left,unfold)
            val hit = maxOf(48.dp,scale*.2f)
            Box(timer.offset(y=-hit/2).size(if (expanded) scale*.476f else 48.dp,hit)
                .semantics { contentDescription = "Session timer, ${timeLeft(state.left)} left" }
                .clickable(enabled=dock.target==0,indication=null,interactionSource=null) {
                    expanded=!expanded; buzz(tick)
                })
            if (expanded || unfold.value>.48f) {
                Ticket(state.tickets,timer.offset(scale*.509f,-diameter/2).size(diameter)
                    .graphicsLayer {
                        val amount = unfold.value.segment(.5f,.99f) * (1f + progress.value * 2.4f)
                        scaleX=amount; scaleY=amount; alpha=amount.coerceAtMost(1f)
                        translationX = -size.width*.35f*(1-amount.coerceAtMost(1f))
                    }.semantics { contentDescription = if (liveTicket && state.tickets>0) "${state.tickets} tickets" else "${state.tickets} tickets, preview only" }
                    .clickable(enabled=expanded,indication=null,interactionSource=null) {
                        buzz(tick)
                        presenting = true
                        open = true
                    })
            }
            BloqadeChevron(Modifier.align(Alignment.BottomCenter).offset(y=-(bottom+20.dp))
                .size(80.dp,48.dp).graphicsLayer { alpha = 1-dock.value.segment(0f,.45f) }
                .semantics { contentDescription="Swipe up for utilities"
                    customActions=listOf(CustomAccessibilityAction("Open utilities") { settleDock(1); true }) }
                .then(if (dock.target==0) gesture else Modifier))
            if (dock.value > 0f || dock.target == 1) UtilityDock(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(dockHeight)
                .graphicsLayer { translationY = size.height*(1-dock.value) }.then(gesture)
                .padding(bottom=bottom), buzz, ambient)
        }
        if (presenting) {
            val material = stock
            if (material == null) {
                BackHandler { open = false; presenting = false }
                Box(fixed.pointerInput(Unit) { detectTapGestures { } })
            } else {
                TicketScreen(material,details,state.left,finish,scale*.604f,center,diameter,
                    progress,open,close = { open = false },closed = { presenting = false },buzz = buzz)
            }
        }
    }
}
