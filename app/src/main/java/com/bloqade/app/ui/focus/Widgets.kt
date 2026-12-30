package com.bloqade.app.ui.focus

import android.appwidget.*
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleStartEffect
import com.bloqade.app.ui.settings.WidgetLayout
import com.bloqade.app.ui.theme.*
import kotlin.math.*

internal const val FOCUS_WIDGET_HOST = 701

internal class WidgetViews(context: Context) {
    val host = AppWidgetHost(context,FOCUS_WIDGET_HOST)
    val manager = AppWidgetManager.getInstance(context)
    val views = mutableMapOf<Int,AppWidgetHostView>()
    val sizes = mutableMapOf<Int,SizeF>()
}

@Composable
internal fun rememberWidgetViews(): WidgetViews {
    val context = LocalContext.current
    return remember(context) { WidgetViews(context) }
}

@Composable
internal fun Widgets(space: FlowSpace, list: LazyListState, cache: WidgetViews) {
    val context = LocalContext.current
    val host = cache.host
    val providers = remember(cache) {
        WidgetLayout(context).ordered(host.appWidgetIds).mapNotNull { id ->
            cache.manager.getAppWidgetInfo(id)?.let { id to it }
        }
    }
    var edit by remember { mutableIntStateOf(-1) }
    BackHandler(edit != -1) { edit = -1 }
    LifecycleStartEffect(host) {
        host.startListening()
        onStopOrDispose { host.stopListening() }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val available = maxWidth - space.margin*2 - 24.dp
        val heightLimit = maxHeight-space.top-space.bottom-24.dp
        val trailing = if (providers.size < 2) space.bottom else maxOf(space.bottom,
            maxHeight - with(LocalDensity.current) { (space.right.top-space.right.taper).toDp() })
        LazyColumn(Modifier.fillMaxSize().pointerInput(edit) {
            if (edit != -1) awaitEachGesture {
                val point = awaitFirstDown(false,PointerEventPass.Initial).position
                val row = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == edit }
                val y = space.y(list,edit)
                if (row == null || point.y !in y..(y+row.size) ||
                    point.x !in space.margin.toPx()..(size.width-space.margin.toPx())) edit = -1
            }
        },state=list,contentPadding=PaddingValues(space.margin,space.top,space.margin,trailing),
            verticalArrangement=Arrangement.spacedBy(14.dp)) {
            if (providers.isEmpty()) item {
                Text("No widgets added",Modifier.padding(12.dp),color=QuickGrey.secondary)
            }
            items(providers,key={it.first}) { (id,provider) ->
                HostedCard(id,provider,cache,space,list,available,heightLimit,edit==id) { edit = id }
            }
        }
    }
}

@Composable
private fun HostedCard(id: Int, provider: AppWidgetProviderInfo, cache: WidgetViews,
                       space: FlowSpace,list: LazyListState,width: Dp,height: Dp,
                       selected: Boolean, select: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val prefs = remember { context.getSharedPreferences("widget_sizes",Context.MODE_PRIVATE) }
    val key = "$id/${provider.provider.flattenToString()}"
    val padding = remember(provider,density) {
        AppWidgetHostView.getDefaultPaddingForWidget(context,provider.provider,null)
    }
    val cell = width.value/4
    val horizontal = provider.bounds(true,density,padding.left+padding.right,width.value,cell)
    val vertical = provider.bounds(false,density,padding.top+padding.bottom,height.value,cell)
    // Fill the deck where horizontal resizing is supported. Keep enough room
    // for full-sized controls at the narrowest point of a normal phone.
    val tight = width.value + 16f - (space.left.depth + space.right.depth)/density
    val preferred = if (horizontal.resizable) max(horizontal.initial,min(width.value,tight/.88f)) else horizontal.initial
    var w by remember(key,horizontal,preferred) { mutableFloatStateOf(horizontal.clamp(prefs.getFloat("$key/w",preferred))) }
    var h by remember(key,vertical) { mutableFloatStateOf(vertical.clamp(prefs.getFloat("$key/h",vertical.initial))) }
    var dragging by remember { mutableStateOf(false) }
    fun save() {
        dragging = false
        prefs.edit().putFloat("$key/w",w).putFloat("$key/h",h).apply()
    }
    val orange = bloqadeColors.accent
    val editable = horizontal.resizable || vertical.resizable
    val longPress = if (!editable) Modifier else Modifier.pointerInput(id) {
        detectTapGestures(onLongPress = { select() })
    }.semantics { onLongClick("Resize widget") { select(); true } }
    val cardWidth = min(width.value,w)+24f
    val cardHeight = h+24f
    var lockedHeight by remember { mutableFloatStateOf(0f) }
    // Keep the measured RemoteViews stable during scroll. Only the host's
    // viewport may pan when a minimum-sized provider cannot fit safely.
    Box(Modifier.fillMaxWidth().height(cardHeight.dp),contentAlignment=Alignment.Center) {
        val spare = (width.value-min(width.value,w))*density/2
        fun inset(band: Shoulder): Float {
            val top = space.y(list,id)
            val span = if (dragging) max(cardHeight,lockedHeight) else cardHeight
            return (band.inset(top,top+span*density)-spare).coerceAtLeast(0f)
        }
        val local = remember(space,spare) { space.narrow(spare) }
        Box(Modifier.width(cardWidth.dp).fillMaxHeight()
            .flowSurface(local,list,id,QuickGrey.tile,if (selected) orange else null)
            .then(longPress),contentAlignment=Alignment.Center) {
            // Measured independently from the provider. Maintain a minimum
            // visual scale, then allow horizontal panning for oversize widgets.
            Box(Modifier.layout { measurable, constraints ->
                val l = inset(space.left)
                val r = inset(space.right)
                val room = (constraints.maxWidth-l-r-8.dp.toPx()).coerceAtLeast(1f)
                val scale = (room/(w*density)).coerceIn(.76f,1f)
                val viewport = min(w*density,room/scale).roundToInt().coerceAtLeast(1)
                val child = measurable.measure(Constraints.fixed(viewport,h.dp.roundToPx()))
                layout(constraints.maxWidth,constraints.maxHeight) {
                    child.placeWithLayer(((constraints.maxWidth+l-r-viewport)/2).roundToInt(),
                        (constraints.maxHeight-child.height)/2) { scaleX=scale; scaleY=scale }
                }
            }.horizontalScroll(rememberScrollState())) {
                AndroidView(factory = { ctx ->
                    cache.views.getOrPut(id) { cache.host.createView(ctx,id,provider) }
                },modifier=Modifier.width(w.dp).height(h.dp),update = { view ->
                    if (!dragging) {
                        val size = SizeF(w,h)
                        if (cache.sizes[id] != size) {
                            if (Build.VERSION.SDK_INT >= 31) view.updateAppWidgetSize(Bundle(),listOf(size))
                            else {
                                @Suppress("DEPRECATION")
                                view.updateAppWidgetSize(Bundle(),w.roundToInt(),h.roundToInt(),w.roundToInt(),h.roundToInt())
                            }
                            cache.sizes[id] = size
                        }
                    }
                })
            }
            if (selected) {
                if (horizontal.resizable) Handle(true,Modifier.align(Alignment.CenterEnd).offset {
                    IntOffset(-inset(space.right).roundToInt(),0)
                }, { dx -> if (!dragging) lockedHeight=cardHeight; dragging=true; w=horizontal.clamp(w+dx*2/density) },::save)
                if (vertical.resizable) Handle(false,Modifier.align(Alignment.BottomCenter).offset {
                    IntOffset(((inset(space.left)-inset(space.right))/2).roundToInt(),0)
                }, { dy -> if (!dragging) lockedHeight=cardHeight; dragging=true; h=vertical.clamp(h+dy/density) },::save)
            }
        }
    }
}

@Composable
private fun Handle(horizontal: Boolean,modifier: Modifier,change: (Float)->Unit,finish: ()->Unit) {
    val orange = bloqadeColors.accent
    val drag by rememberUpdatedState(change)
    val end by rememberUpdatedState(finish)
    Canvas(modifier.size(40.dp).semantics {
        contentDescription = if (horizontal) "Resize width" else "Resize height"
    }.pointerInput(horizontal) {
        detectDragGestures(onDragEnd={ end() },onDragCancel={ end() }) { pointer,delta ->
            pointer.consume()
            drag(if(horizontal) delta.x else delta.y)
        }
    }) {
        val shift = if (horizontal) Offset(13.dp.toPx(),0f) else Offset(0f,13.dp.toPx())
        val half = if(horizontal) Offset(0f,9.dp.toPx()) else Offset(9.dp.toPx(),0f)
        drawLine(orange,center+shift-half,center+shift+half,4.dp.toPx(),StrokeCap.Round)
    }
}
