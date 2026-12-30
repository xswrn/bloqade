package com.bloqade.app.ui.focus

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import com.bloqade.app.ui.settings.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.bloqade.app.ui.Panel
import com.bloqade.app.ui.Action
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bloqade.app.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext



@Composable
internal fun WidgetSelection(modifier: Modifier) {
    val context = LocalContext.current
    val manager = remember(context) { AppWidgetManager.getInstance(context) }
    val host = remember(context) { AppWidgetHost(context, FOCUS_WIDGET_HOST) }

    var pending by rememberSaveable { mutableIntStateOf(AppWidgetManager.INVALID_APPWIDGET_ID) }
    var message by remember { mutableStateOf("") }
    val layout = remember { WidgetLayout(context) }
    var ids by remember(host) { mutableStateOf(layout.ordered(host.appWidgetIds).filter { it != pending }) }
    LaunchedEffect(host) { layout.recover(host, pending) }
    var replace by rememberSaveable { mutableIntStateOf(-1) }
    var choosing by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }
    var removing by remember { mutableIntStateOf(-1) }
    fun save(list: List<Int>) {
        ids = list
        layout.save("widgets",list)
    }
    fun discard(reason: String = "") {
        if (pending != AppWidgetManager.INVALID_APPWIDGET_ID) host.deleteAppWidgetId(pending)
        layout.finish(ids)
        pending = AppWidgetManager.INVALID_APPWIDGET_ID
        replace = -1
        message = reason
    }
    fun finish() {
        if (manager.getAppWidgetInfo(pending) == null) return discard("Widget unavailable")
        if (replace in ids) {
            save(ids.map { if (it == replace) pending else it })
            host.deleteAppWidgetId(replace)
        } else if (ids.size < 4) save(ids + pending)
        else return discard("Choose a widget to replace")
        layout.finish(ids)
        replace = -1
        pending = AppWidgetManager.INVALID_APPWIDGET_ID

    }
    val configure = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) finish() else discard()
    }
    fun bound() {
        val info = manager.getAppWidgetInfo(pending) ?: return discard("Widget unavailable")
        val component = info.configure ?: return finish()
        try {
            configure.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                .setComponent(component).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending))
        } catch (_: RuntimeException) {
            discard("Cannot configure this widget")
        }
    }
    val bind = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) bound() else discard()
    }
    androidx.lifecycle.compose.LifecycleStartEffect(host) {
        host.startListening()
        onStopOrDispose { host.stopListening() }
    }
    fun add(info: AppWidgetProviderInfo) {
        if (ids.size >= 4 && replace == -1) {
            choosing = info
            return
        }
        if (pending != AppWidgetManager.INVALID_APPWIDGET_ID) return
        message = ""
        try {
            pending = host.allocateAppWidgetId()
            layout.begin(pending, ids)
            if (manager.bindAppWidgetIdIfAllowed(pending, info.provider)) bound()
            else bind.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider))
        } catch (_: RuntimeException) {
            discard("Could not add widget")
        }
    }


    choosing?.let { choice ->
        Panel("Replace widget", { choosing = null }) {
            ids.forEachIndexed { i, id ->
                val title = manager.getAppWidgetInfo(id)?.loadLabel(context.packageManager) ?: "Unavailable"
                Action("${i+1} · $title") {
                    choosing = null
                    replace = id
                    add(choice)
                }
            }
        }
    }
    if (removing in ids) Panel("Remove widget?", { removing = -1 }) {
        Action("Remove") {
            host.deleteAppWidgetId(removing)
            save(ids - removing)
            removing = -1
        }
    }
    WidgetCatalog(modifier, ::add) {
        Column {
            DockEditor()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Caption("ACTIVE FOCUS", 14)
                Caption("${ids.size}/4", 14, bloqadeColors.accent)
            }
            if (message.isNotEmpty()) Text(message, color = bloqadeColors.accent)
            Spacer(Modifier.height(10.dp))
            (0 until maxOf(4, ids.size)).chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { i ->
                        val id = ids.getOrNull(i)
                        Box(Modifier.weight(1f).height(112.dp).clip(RoundedCornerShape(16.dp))
                            .background(QuickGrey.tile), contentAlignment = Alignment.Center) {
                            if (id == null) Caption("+",26,QuickGrey.muted)
                            else {
                                val provider = manager.getAppWidgetInfo(id)
                                if (provider == null) Caption("Unavailable",12)
                                else key(id) {
                                    androidx.compose.ui.viewinterop.AndroidView(
                                        factory = { host.createView(it, id, provider) },
                                        modifier = Modifier.fillMaxSize())
                                }
                                Box(Modifier.matchParentSize().arrange(i,2) { target ->
                                    if (target == i) removing = id else save(ids.moved(i,target))
                                })
                            }
                        }
                    }
                }
            }
            androidx.compose.material3.HorizontalDivider(Modifier.padding(top = 14.dp),color = QuickGrey.outline)
        }
    }
}
