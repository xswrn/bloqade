package com.bloqade.app.ui.focus

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.bloqade.app.ui.theme.*
import androidx.lifecycle.compose.LifecycleStartEffect

internal const val FOCUS_WIDGET_HOST = 701

@Composable
internal fun Widgets() {
    val context = LocalContext.current
    val host = remember(context) { AppWidgetHost(context, FOCUS_WIDGET_HOST) }
    val manager = remember(context) { AppWidgetManager.getInstance(context) }
    val density = LocalDensity.current
    var ids by remember { mutableStateOf(emptyList<Int>()) }
    LifecycleStartEffect(host) {
        host.startListening()
        ids = host.appWidgetIds.filter { manager.getAppWidgetInfo(it) != null }
        onStopOrDispose { host.stopListening() }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.padding(start = 26.dp, end = 84.dp, top = maxHeight * .26f)
            .fillMaxWidth().height(maxHeight * .44f),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { Text("WIDGETS", style = BloqadeType.control, color = bloqadeColors.text) }
            if (ids.isEmpty()) item {
                Text("No widgets added", style = BloqadeType.control, color = bloqadeColors.secondary)
            }
            items(ids, key = { it }) { id ->
                val provider = remember(id) { manager.getAppWidgetInfo(id) } ?: return@items
                val height = with(density) { provider.minHeight.toDp().coerceAtLeast(72.dp) }
                AndroidView(factory = { host.createView(it, id, provider) },
                    modifier = Modifier.fillMaxWidth().height(height),
                    update = {
                        val width = (maxWidth.value - 110f).toInt().coerceAtLeast(1)
                        val h = height.value.toInt()
                        if (android.os.Build.VERSION.SDK_INT >= 31) {
                            it.updateAppWidgetSize(android.os.Bundle(), listOf(
                                android.util.SizeF(width.toFloat(), h.toFloat())
                            ))
                        } else {
                            @Suppress("DEPRECATION")
                            it.updateAppWidgetSize(null, width, h, width, h)
                        }
                    })
            }
        }
    }
}
