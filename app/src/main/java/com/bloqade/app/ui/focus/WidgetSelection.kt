package com.bloqade.app.ui.focus

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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

private data class Choice(val info: AppWidgetProviderInfo, val title: String)

@Composable
internal fun WidgetSelection(modifier: Modifier) {
    val context = LocalContext.current
    val manager = remember(context) { AppWidgetManager.getInstance(context) }
    val host = remember(context) { AppWidgetHost(context, FOCUS_WIDGET_HOST) }
    var selecting by rememberSaveable { mutableStateOf(false) }
    var pending by rememberSaveable { mutableIntStateOf(AppWidgetManager.INVALID_APPWIDGET_ID) }
    var message by remember { mutableStateOf("") }
    var ids by remember(host) { mutableStateOf(host.appWidgetIds.toList()) }
    fun discard(reason: String = "") {
        if (pending != AppWidgetManager.INVALID_APPWIDGET_ID) host.deleteAppWidgetId(pending)
        pending = AppWidgetManager.INVALID_APPWIDGET_ID
        message = reason
    }
    fun finish() {
        if (manager.getAppWidgetInfo(pending) == null) return discard("Widget unavailable")
        ids = host.appWidgetIds.toList()
        pending = AppWidgetManager.INVALID_APPWIDGET_ID
        selecting = false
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
    fun add(info: AppWidgetProviderInfo) {
        if (pending != AppWidgetManager.INVALID_APPWIDGET_ID) return
        message = ""
        try {
            pending = host.allocateAppWidgetId()
            if (manager.bindAppWidgetIdIfAllowed(pending, info.provider)) bound()
            else bind.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider))
        } catch (_: RuntimeException) {
            discard("Could not add widget")
        }
    }
    BackHandler(selecting) { selecting = false }
    val choices by produceState<List<Choice>?>(null, selecting) {
        value = if (!selecting) null else withContext(Dispatchers.IO) {
            val pm = context.packageManager
            manager.installedProviders.mapNotNull { provider ->
                runCatching {
                    val label = provider.loadLabel(pm)
                    val app = runCatching {
                        pm.getApplicationLabel(pm.getApplicationInfo(provider.provider.packageName, 0))
                    }.getOrDefault(label)
                    Choice(provider, if (app.toString() == label) label else "$app · $label")
                }.getOrNull()
            }.sortedBy { it.title.lowercase() }
        }
    }
    LazyColumn(modifier) {
        item {
            Text(if (selecting) "‹  Widgets" else "+ Add widget",
                Modifier.fillMaxWidth().clickable { selecting = !selecting; message = "" }
                    .padding(vertical = 16.dp), style = BloqadeType.control, color = bloqadeColors.accent)
        }
        if (message.isNotEmpty()) item { Text(message, color = bloqadeColors.text) }
        if (selecting) {
            if (choices?.isEmpty() == true) item { Text("No widgets available", color = bloqadeColors.text) }
            items(choices.orEmpty()) { choice ->
                Text(choice.title, Modifier.fillMaxWidth().clickable { add(choice.info) }
                    .padding(vertical = 16.dp), style = BloqadeType.control, color = bloqadeColors.text)
            }
        } else items(ids, key = { it }) { id ->
            val name = remember(id) { manager.getAppWidgetInfo(id)?.loadLabel(context.packageManager) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(name ?: "Unavailable", Modifier.weight(1f), style = BloqadeType.control,
                    color = bloqadeColors.text)
                Text("Remove", Modifier.clickable { host.deleteAppWidgetId(id); ids = ids - id }
                    .padding(14.dp), style = BloqadeType.control, color = bloqadeColors.accent)
            }
        }
    }
}
