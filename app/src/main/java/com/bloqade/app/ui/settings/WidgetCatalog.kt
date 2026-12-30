package com.bloqade.app.ui.settings

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.graphics.drawable.Drawable
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.bloqade.app.ui.theme.*
import kotlinx.coroutines.*

private data class ProviderGroup(val pkg: String, val name: String, val icon: Drawable?,
                                 val providers: List<AppWidgetProviderInfo>)

@Composable
internal fun WidgetCatalog(modifier: Modifier, add: (AppWidgetProviderInfo) -> Unit,
                           header: @Composable () -> Unit) {
    val context = LocalContext.current
    val pm = context.packageManager
    var expanded by rememberSaveable { mutableStateOf("") }
    val groups by produceState<List<ProviderGroup>?>(null, context) {
        value = withContext(Dispatchers.IO) {
            AppWidgetManager.getInstance(context).installedProviders.groupBy { it.provider.packageName }
                .map { (pkg, providers) ->
                    val info = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
                    ProviderGroup(pkg, info?.loadLabel(pm)?.toString() ?: pkg,
                        info?.loadIcon(pm), providers.sortedBy { it.loadLabel(pm).orEmpty() })
                }.sortedBy { it.name.lowercase() }
        }
    }
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 32.dp)) {
        item { header() }
        item { Caption("INSTALLED APPS", 14, modifier = Modifier.padding(vertical = 10.dp)) }
        if (groups.isNullOrEmpty()) item {
            Caption(if (groups == null) "Loading widgets…" else "No widgets available", 13, QuickGrey.secondary)
        }
        items(groups.orEmpty(), key = { it.pkg }) { group ->
            val open = expanded == group.pkg
            val shape = RoundedCornerShape(14.dp)
            Column(Modifier.fillMaxWidth().clip(shape).background(QuickGrey.tile)
                .border(1.dp, if (open) bloqadeColors.accent else QuickGrey.outline, shape)) {
                Row(Modifier.fillMaxWidth().clickable { expanded = if (open) "" else group.pkg }
                    .padding(13.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    group.icon?.let { icon ->
                        Image(remember(icon) { icon.toBitmap(88,88).asImageBitmap() }, null, Modifier.size(26.dp))
                    }
                    Caption(group.name, 15, modifier = Modifier.weight(1f))
                    val count = group.providers.size
                    Caption(if (count == 1) "1 widget" else "$count widgets", 11, QuickGrey.secondary)
                    Caption(if (open) "⌃" else "⌄", 16, if (open) bloqadeColors.accent else QuickGrey.secondary)
                }
                if (open) group.providers.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { provider ->
                            val preview by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, provider) {
                                value = withContext(Dispatchers.IO) {
                                    runCatching {
                                        provider.loadPreviewImage(context, 0)?.let {
                                            val width = it.intrinsicWidth.coerceIn(1, 600)
                                            val height = it.intrinsicHeight.coerceIn(1, 420)
                                            it.toBitmap(width,height).asImageBitmap()
                                        }
                                    }.getOrNull()
                                }
                            }
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                .background(QuickGrey.track).clickable { add(provider) }.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.fillMaxWidth().height(72.dp), contentAlignment = Alignment.Center) {
                                    preview?.let { Image(it, null, Modifier.fillMaxSize()) } ?: Glyph(Mark.Grid)
                                }
                                Caption(provider.loadLabel(pm) ?: group.name, 12)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
