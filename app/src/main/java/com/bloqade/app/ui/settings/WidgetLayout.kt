package com.bloqade.app.ui.settings

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bloqade.app.ui.theme.*
import kotlin.math.roundToInt

internal fun confirmedWidgets(saved: List<Int>, available: IntArray, pending: Int) =
    saved.distinct().filter { it != pending && it in available }.take(4)

internal class WidgetLayout(context: Context) {
    private val store = context.getSharedPreferences("widget_layout", Context.MODE_PRIVATE)
    private fun read(key: String, fallback: List<Int>) = store.getString(key,null)
        ?.split(",")?.mapNotNull { it.toIntOrNull() }?.distinct() ?: fallback
    fun save(key: String, order: List<Int>) { store.edit().putString(key, order.joinToString(",")).apply() }
    fun ordered(ids: IntArray): List<Int> {
        val pending = store.getInt("pending_widget", -1)
        return confirmedWidgets(read("widgets", ids.toList()), ids, pending)
    }

    fun begin(id: Int, confirmed: List<Int>) {
        store.edit().putString("widgets", confirmed.joinToString(","))
            .putInt("pending_widget", id).apply()
    }

    fun finish(ids: List<Int>) {
        store.edit().putString("widgets", ids.joinToString(",")).remove("pending_widget").apply()
    }

    fun recover(host: android.appwidget.AppWidgetHost, restoring: Int) {
        if (!store.contains("widgets")) return
        val all = host.appWidgetIds
        val keep = ordered(all)
        all.filter { it !in keep && it != restoring }.forEach { id ->
            runCatching { host.deleteAppWidgetId(id) }
        }
        if (restoring == -1 || restoring == android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID)
            finish(keep)
    }
    val dock get() = read("dock", listOf(0,1,2))
    val enabled get() = read("enabled", listOf(0,1,2))
    val pages get() = dock.filter { it in enabled }
}

internal fun Modifier.arrange(index: Int, columns: Int, move: (Int) -> Unit) =
    pointerInput(index,columns,move) {
        var delta = Offset.Zero
        detectDragGesturesAfterLongPress(
            onDragStart = { delta = Offset.Zero },
            onDragEnd = {
                val col = (index%columns + (delta.x / size.width).roundToInt()).coerceIn(0,columns-1)
                val row = if (columns == 2) (index/2 + (delta.y / size.height).roundToInt()).coerceIn(0,1) else 0
                move(row * columns + col)
            }) { change, amount -> change.consume(); delta += amount }
    }

internal fun List<Int>.moved(from: Int, to: Int) = toMutableList().apply {
    val item = removeAt(from)
    add(to.coerceIn(0,size),item)
}

@Composable
internal fun DockEditor() {
    val context = LocalContext.current
    val layout = remember { WidgetLayout(context) }
    var order by remember { mutableStateOf(layout.dock) }
    var enabled by remember { mutableStateOf(layout.enabled) }
    val orange = bloqadeColors.accent
    val names = listOf("Ambient sound","Next events","Quick toggles")
    Row(Modifier.fillMaxWidth().padding(vertical=12.dp),horizontalArrangement = Arrangement.SpaceBetween) {
        Caption("DOCK WIDGETS",14,orange)
        Caption("Hold to arrange",11,QuickGrey.secondary)
    }
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        order.forEachIndexed { i, id ->
            val on = id in enabled
            val shape = RoundedCornerShape(13.dp)
            Column(Modifier.width(116.dp).clip(shape).background(QuickGrey.tile)
                .border(1.dp,if (on) orange else QuickGrey.muted,shape)
                .arrange(i,3) { target ->
                    order = order.moved(i,target)
                    layout.save("dock",order)
                }.clickable {
                    enabled = if (on) enabled - id else enabled + id
                    layout.save("enabled",enabled)
                }.padding(vertical=10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Glyph(listOf(Mark.Wave,Mark.Calendar,Mark.Sliders)[id],22,if (on) orange else bloqadeColors.text)
                Spacer(Modifier.height(6.dp))
                Caption(names[id],11)
            }
        }
    }
    androidx.compose.material3.HorizontalDivider(Modifier.padding(vertical = 17.dp), color = QuickGrey.outline)
}
