package com.bloqade.app.ui.focus

import android.content.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import android.content.pm.PackageManager
import android.text.format.DateUtils
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.core.graphics.drawable.toBitmap
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bloqade.app.core.permissions.*
import com.bloqade.app.ui.theme.*
import kotlinx.coroutines.*
import kotlin.math.roundToInt

private data class AppIcon(val pkg: String, val label: String, val image: ImageBitmap)

private fun PackageManager.icon(pkg: String) = runCatching {
    val app = getApplicationInfo(pkg,0)
    AppIcon(pkg,getApplicationLabel(app).toString(),getApplicationIcon(app).toBitmap(192,192).asImageBitmap())
}.getOrNull()

@Composable
internal fun Allowed(apps: Map<String,String>, launch: ((String) -> Unit)?, space: FlowSpace, list: LazyListState) {
    val context = LocalContext.current
    val pm = context.packageManager
    var change by remember { mutableIntStateOf(0) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) { change++ }
        }
        ContextCompat.registerReceiver(context,receiver,IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        },ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
    val icons by produceState<List<AppIcon>?>(null,apps,change) {
        value = withContext(Dispatchers.IO) {
            apps.keys.take(9).mapNotNull { pkg ->
                if (pm.getLaunchIntentForPackage(pkg) == null) null else pm.icon(pkg)
            }
        }
    }
    val alerts by AlertFeed.alerts.collectAsStateWithLifecycle()
    val rows = icons ?: return
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = maxWidth - space.margin * 2
        val pitch = (width/3).coerceIn(64.dp,120.dp)
        val grid = pitch * ((rows.size + 2) / 3)
        val gap = 14.dp
        val card = with(LocalDensity.current) { 76.sp.toDp() + 32.dp }
        val label = with(LocalDensity.current) { 20.sp.toDp() }
        val notices = if (alerts.isEmpty()) 0.dp else label + (card + gap) * alerts.size +
            if (rows.isEmpty()) 0.dp else gap
        val spare = (maxHeight - space.top - space.bottom - grid - notices).coerceAtLeast(0.dp)
        val inset by animateDpAsState(if (rows.isEmpty()) 0.dp else spare/2, tween(240),label="App grid position")
        LazyColumn(Modifier.fillMaxSize(),state=list,
            contentPadding=PaddingValues(space.margin,space.top+inset,space.margin,space.bottom),
            verticalArrangement=Arrangement.spacedBy(14.dp)) {
            if (rows.isNotEmpty()) item("grid") {
                Box(Modifier.fillMaxWidth().flowSurface(space,list,"grid",QuickGrey.tile)) {
                    val size = (pitch*.52f).coerceIn(48.dp,56.dp)
                    Column {
                        rows.chunked(3).forEachIndexed { row, entries ->
                            Box(Modifier.fillMaxWidth().height(pitch)) {
                                entries.forEachIndexed { col, app ->
                                    Image(app.image,app.label,Modifier.offset {
                                        val y = space.y(list,"grid") + pitch.toPx() * (row+.5f)
                                        val radius = size.toPx()/2
                                        val l = space.left.inset(y-radius,y+radius)
                                        val r = space.right.inset(y-radius,y+radius)
                                        val step = minOf(pitch.toPx(),(width.toPx()-l-r)/3)
                                        val x = (width.toPx()+l-r)/2 + step*(col-(entries.size-1)*.5f)
                                        IntOffset((x-radius).roundToInt(),(pitch.toPx()/2-radius).roundToInt())
                                    }.size(size).clickable(enabled=launch!=null,role=Role.Button) {
                                        launch?.invoke(app.pkg)
                                    })
                                }
                            }
                        }
                    }
                }
            }
            if (rows.isEmpty() && alerts.isEmpty()) item("empty") {
                Text("Essentials only",Modifier.padding(12.dp),color=QuickGrey.secondary)
            }
            if (alerts.isNotEmpty()) item("alertHeading") {
                Text("ALLOWED NOTIFICATIONS",Modifier.fillMaxWidth().height(label)
                    .noticeInsets(list,space,"alertHeading").padding(horizontal=4.dp).semantics { heading() },
                    style=BloqadeType.control,color=bloqadeColors.text,fontSize=13.sp,lineHeight=18.sp,
                    letterSpacing=1.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
            items(alerts,key={ it.key }) { alert ->
                Notice(alert,list,space,card,launch?.takeIf { alert.pkg in apps })
            }
        }
    }
}

private fun Modifier.noticeInsets(list: LazyListState, space: FlowSpace, key: String) =
    layout { measurable, constraints ->
        val top = space.y(list,key)
        val bottom = top+constraints.maxHeight
        val l = space.left.inset(top,bottom).roundToInt()
        val r = space.right.inset(top,bottom).roundToInt()
        val child = measurable.measure(constraints.offset(horizontal = -l-r))
        layout(constraints.maxWidth,constraints.maxHeight) { child.place(l,0) }
    }

@Composable
private fun Notice(alert: AllowedAlert, list: LazyListState, space: FlowSpace, height: Dp, launch: ((String)->Unit)?) {
    val context = LocalContext.current
    val icon by produceState<AppIcon?>(null,alert.pkg) {
        value = withContext(Dispatchers.IO) { context.packageManager.icon(alert.pkg) }
    }
    val now by produceState(System.currentTimeMillis(),alert.time) {
        while (isActive) { value = System.currentTimeMillis(); delay(30_000) }
    }
    val title = alert.title.takeUnless { it.equals(icon?.label,true) }.orEmpty()
    val message = listOf(title,alert.body).filter(String::isNotBlank).distinct().joinToString(" · ")
    Row(Modifier.fillMaxWidth().height(height).flowSurface(space,list,alert.key,QuickGrey.tile)
        .noticeInsets(list,space,alert.key).then(if (launch != null) Modifier.clickable(role=Role.Button) { launch(alert.pkg) } else Modifier)
        .padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        icon?.let { Image(it.image,it.label,Modifier.size(40.dp)) }
        Column(Modifier.weight(1f)) {
            Text(DateUtils.getRelativeTimeSpanString(alert.time,now,DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE).toString(),color=QuickGrey.secondary,fontSize=12.sp,
                lineHeight=16.sp,maxLines=1)
            Text(message,color=bloqadeColors.text,fontSize=15.sp,lineHeight=19.sp,
                maxLines=3,overflow=TextOverflow.Ellipsis)
        }
    }
}
