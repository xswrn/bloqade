package com.bloqade.app.ui

import com.bloqade.app.ui.theme.QuickGrey

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.core.graphics.drawable.toBitmap
import com.bloqade.app.data.*
import com.bloqade.app.data.local.TicketPolicy
import com.bloqade.app.domain.Session
import com.bloqade.app.ui.theme.*
import kotlinx.coroutines.*

private val graphite = QuickGrey.tile
private val muted = QuickGrey.secondary
private val outline = QuickGrey.outline

@Composable
private fun Label(value: String, size: Int, modifier: Modifier = Modifier,
                  color: Color = muted, bold: Boolean = false, mono: Boolean = false) {
    Text(value, modifier, color = color, fontSize = size.sp, maxLines = 1,
        overflow = TextOverflow.Ellipsis, lineHeight = (size + 3).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif,
        letterSpacing = if (mono && !bold) 1.8.sp else if (size >= 28) (-1.4).sp else 0.sp)
}

@Composable
internal fun SuitcasePage(all: Suitcases, apps: List<LauncherApp>, balance: Int, busy: Boolean,
                          model: QuickViewModel, w: Dp, h: Dp) {
    val colors = bloqadeColors
    val slot = all.index
    val bag = all.selected
    val labels = remember(apps) { apps.associate { it.pkg to it.label } }
    var dialog by rememberSaveable { mutableStateOf("") }
    var pack by rememberSaveable { mutableIntStateOf(0) }
    var target by rememberSaveable { mutableStateOf("") }
    val margin = w * .064f
    val folderTop = maxOf(h * .184f, 124.dp)
    val folderHeight = minOf(w * .94f, (h * .51f).coerceAtLeast(320.dp))
    val onPaper = Modifier.fillMaxWidth().padding(horizontal = margin)
    Column(onPaper.offset(y = h * .086f)) {
        Label("SUITCASES", 11, mono = true)
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clickable(!busy) { dialog = "name" }
                .heightIn(min = 48.dp).semantics { contentDescription = "Rename suitcase" },
                verticalAlignment = Alignment.CenterVertically) {
                SuitcaseIcon(slot, colors.text, Modifier.size(30.dp))
                Spacer(Modifier.width(8.dp))
                Label(bag.name, 28, Modifier.weight(1f, fill = false), colors.text, true)
                Canvas(Modifier.padding(start = 10.dp).size(16.dp)) {
                    val u = size.width / 16
                    val pencil = Path().apply {
                        moveTo(u,15*u); lineTo(2*u,11*u); lineTo(12*u,u); lineTo(15*u,4*u)
                        lineTo(5*u,14*u); close()
                    }
                    drawPath(pencil, muted, style = Stroke(1.35f*u, join = StrokeJoin.Round))
                    drawLine(muted, Offset(10*u,3*u),Offset(13*u,6*u),1.35f*u)
                }
            }
            Label("${bag.packages.size} / ${Session.MAX_APPS} apps", 13)
        }
    }
    Column(onPaper.offset(y = folderTop).height(folderHeight).folder(slot)) {
        Row(Modifier.fillMaxWidth().height(48.dp)) {
            all.slots.forEachIndexed { i, item ->
                val selected = slot == i
                Row(Modifier.weight(1f).fillMaxHeight().semantics {
                    contentDescription = "Suitcase ${i+1}, ${item.name}"
                    this.selected = selected
                }.clickable(!busy) { model.choose(i) },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Row(Modifier.offset(y = if (selected) 0.dp else 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SuitcaseIcon(i, if (selected) colors.accent else muted, Modifier.size(21.dp))
                        Label("0${i+1}", 14, color = if (selected) colors.text else muted, bold = true, mono = true)
                    }
                }
            }
        }
        val packages = bag.packages.toList()
        Column(Modifier.weight(1f).padding(vertical = 14.dp)) {
            repeat(3) { row ->
                Row(Modifier.weight(1f)) {
                    repeat(3) { col ->
                        val pkg = packages.getOrNull(row*3 + col)
                        val label = labels[pkg] ?: "Unavailable"
                        Column(Modifier.weight(1f).fillMaxHeight().semantics {
                            contentDescription = if (pkg == null) "Add app" else "Remove $label"
                        }.clickable(!busy) {
                            target = pkg.orEmpty()
                            dialog = if (pkg == null) "apps" else "remove"
                        }, horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center) {
                            if (pkg == null) Label("+", 27, color = QuickGrey.muted)
                            else {
                                AppSymbol(pkg, (folderHeight * .151f).coerceAtMost(64.dp))
                                Label(label, 12, Modifier.padding(horizontal = 4.dp, vertical = 3.dp))
                            }
                        }
                    }
                }
            }
        }
    }
    Column(onPaper.offset(y = folderTop + folderHeight + h * .034f)) {
        Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
            Label("TICKETS", 11, Modifier.weight(1f), mono = true)
            Canvas(Modifier.size(23.dp, 17.dp)) {
                drawRoundRect(colors.accent, cornerRadius = CornerRadius(2.dp.toPx()))
                for (x in listOf(0f,size.width)) drawCircle(colors.background, 3.dp.toPx(), Offset(x, center.y))
            }
            Label(if (balance < 0) " …" else " $balance available", 13, color = colors.text)
        }
        if (TicketPolicy.packs.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().height((w*.202f).coerceIn(72.dp,96.dp)).strip()) {
                TicketPolicy.packs.forEach { (qty, price) ->
                    Column(Modifier.weight(1f).fillMaxHeight().clickable(!busy && balance >= 0) {
                        pack = qty
                        dialog = "pack"
                    }, horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        Label("+$qty", 23, color = colors.text, bold = true)
                        Spacer(Modifier.height(6.dp))
                        Label("₹$price", 13)
                    }
                }
            }
        }
    }
    val dismiss = { dialog = "" }
    when (dialog) {
        "name" -> Panel("Edit suitcase", dismiss, slot) {
            var name by rememberSaveable(slot) { mutableStateOf(bag.name) }
            TextField(name, { name = it.take(32) }, singleLine = true, label = { Text("Name") })
            if (name.isNotBlank()) Action("Save") {
                model.choose(slot, bag.copy(name = name.trim()))
                dismiss()
            }
            Action("Delete suitcase") { dialog = "delete" }
        }
        "delete" -> Panel("Delete ${bag.name}?", dismiss, slot) {
            Text("This resets slot 0${slot+1} and removes its allowed apps.", color = colors.text)
            Action("Delete") {
                model.choose(slot, Suitcase("", emptySet()))
                dismiss()
            }
        }
        "apps" -> Panel("Add app", dismiss, slot) {
            var query by rememberSaveable { mutableStateOf("") }
            TextField(query, { query = it }, singleLine = true, label = { Text("Search apps") })
            val options = apps.filter { it.pkg !in bag.packages && it.label.contains(query.trim(), true) }
            LazyColumn(Modifier.weight(1f, false)) {
                if (options.isEmpty()) item { Text("No matching apps", color = muted) }
                items(options, key = { it.pkg }) { app ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable {
                        model.choose(slot, bag.copy(packages = bag.packages + app.pkg))
                        dismiss()
                    }, verticalAlignment = Alignment.CenterVertically) {
                        AppSymbol(app.pkg, 40.dp)
                        Label(app.label, 15, Modifier.padding(start = 12.dp), colors.text)
                    }
                }
            }
        }
        "remove" -> Panel("Remove ${labels[target] ?: target}?", dismiss, slot) {
            Action("Remove from suitcase") {
                model.choose(slot, bag.copy(packages = bag.packages - target))
                dismiss()
            }
        }
        "pack" -> TicketPolicy.packs[pack]?.let { price ->
            Panel("Simulate +$pack tickets?", dismiss) {
                Text("₹$price is a test price. No money will be charged. Your test balance will increase from $balance to ${balance.toLong()+pack}.",
                    color = colors.text)
                Action("Confirm simulation") {
                    if (dialog == "pack") {
                        dismiss()
                        model.addTestPack(pack)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppSymbol(pkg: String, diameter: Dp) {
    val pm = androidx.compose.ui.platform.LocalContext.current.packageManager
    val image by produceState<ImageBitmap?>(null, pkg) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                pm.getApplicationIcon(pkg).toBitmap(144,144,android.graphics.Bitmap.Config.ARGB_8888)
                    .asImageBitmap()
            }.getOrNull()
        }
    }
    Box(Modifier.size(diameter).background(QuickGrey.surface, CircleShape), contentAlignment = Alignment.Center) {
        val icon = image
        if (icon == null) Label("·", 16)
        else Image(icon, null, Modifier.fillMaxSize(.68f).clip(CircleShape),
            colorFilter = ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) }))
    }
}

internal fun Modifier.folder(slot: Int) = drawWithCache {
    val w = size.width
    val h = size.height
    val step = w / 3
    val y = 46.dp.toPx()
    val r = minOf(step * .18f, 21.dp.toPx())
    val pen = Stroke(1.dp.toPx())
    // Outer tabs share the folder side wall. Inner shoulders meet the top edge tangentially.
    val tabs = List(3) { i ->
        val top = if (i == slot) 0f else 10.dp.toPx()
        val left = i * step
        val right = left + step
        Path().apply {
            if (i == 0) {
                moveTo(0f, y + r)
                lineTo(0f, top + r)
                cubicTo(0f, top + .45f*r, .45f*r, top, r, top)
            } else {
                moveTo(left - r, y + r)
                lineTo(left - r, y)
                cubicTo(left + .25f*r, y, left - .25f*r, top, left + r, top)
            }
            if (i == 2) {
                lineTo(w-r, top)
                cubicTo(w-.45f*r, top, w, top+.45f*r, w, top+r)
                lineTo(w, y+r)
            } else {
                lineTo(right-r, top)
                cubicTo(right+.25f*r, top, right-.25f*r, y, right+r, y)
                lineTo(right+r, y+r)
            }
            close()
        }
    }
    val body = Path().apply {
        addRoundRect(RoundRect(Rect(0f,y,w,h), CornerRadius(r)))
    }
    val front = Path.combine(PathOperation.Union, body, tabs[slot])
    onDrawBehind {
        for (i in tabs.indices) if (i != slot) {
            drawPath(tabs[i], QuickGrey.track)
            drawPath(tabs[i], outline, style = pen)
        }
        drawPath(front, graphite)
        drawPath(front, outline, style = pen)
    }
}

private fun Modifier.strip() = drawWithCache {
    val r = 9.dp.toPx()
    val shape = Path().apply {
        addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(12.dp.toPx())))
    }
    val holes = Path().apply {
        addOval(Rect(Offset(0f, size.height / 2), r))
        addOval(Rect(Offset(size.width, size.height / 2), r))
    }
    val ticket = Path.combine(PathOperation.Difference, shape, holes)
    val dash = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx()))
    val border = Stroke(1.dp.toPx())
    onDrawBehind {
        drawPath(ticket, graphite)
        drawPath(ticket, outline, style = border)
        for (i in 1..2) {
            val x = size.width * i / 3
            drawLine(QuickGrey.muted, Offset(x, r), Offset(x, size.height-r),
                1.dp.toPx(), pathEffect = dash)
        }
    }
}
