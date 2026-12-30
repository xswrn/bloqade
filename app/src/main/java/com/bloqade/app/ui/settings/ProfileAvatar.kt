package com.bloqade.app.ui.settings

import android.content.*
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.bloqade.app.ui.*
import com.bloqade.app.ui.theme.*
import kotlinx.coroutines.*

@Composable
private fun Design(index: Int, modifier: Modifier) {
    val orange = bloqadeColors.accent
    Canvas(modifier.clip(CircleShape).background(QuickGrey.tile)) {
        val half = Size(center.x,center.y)
        when(index) {
            1 -> { drawCircle(orange); drawCircle(QuickGrey.tile,center.x*.62f); drawCircle(orange,center.x*.3f) }
            2 -> { drawRect(orange,size = Size(size.width,center.y)); drawCircle(QuickGrey.tile,center.x*.55f) }
            3 -> for (i in 0..3) drawArc(orange,i*90f,45f,true)
            else -> { drawRect(orange,Offset.Zero,half); drawRect(orange,center,half) }
        }
    }
}

@Composable
internal fun Avatar(diameter: Int, editable: Boolean = false) {
    val context = LocalContext.current
    val store = remember { context.getSharedPreferences("profile",Context.MODE_PRIVATE) }
    var selected by remember { mutableStateOf(store.getString("avatar","0") ?: "0") }
    var dialog by rememberSaveable { mutableStateOf(false) }
    fun choose(key: String) {
        if (selected.startsWith("content:") && selected != key) runCatching {
            context.contentResolver.releasePersistableUriPermission(Uri.parse(selected),Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        selected = key
        store.edit().putString("avatar",key).apply()
        dialog = false
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            choose(uri.toString())
        }.onFailure { android.widget.Toast.makeText(context,"Choose a different photo", android.widget.Toast.LENGTH_SHORT).show() }
    }
    val photo by produceState<ImageBitmap?>(null,selected) {
        value = null
        if (selected.startsWith("content:")) value = withContext(Dispatchers.IO) {
            runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver,Uri.parse(selected))) { decoder, info, _ ->
                    decoder.setTargetSampleSize((maxOf(info.size.width,info.size.height)/512).coerceAtLeast(1))
                }.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(Modifier.size(diameter.dp).then(if (editable) Modifier.clickable { dialog = true }
        .semantics { contentDescription = "Edit avatar" } else Modifier)) {
        photo?.let { Image(it,null,Modifier.fillMaxSize().clip(CircleShape),contentScale = ContentScale.Crop) }
            ?: Design(selected.toIntOrNull() ?: 0,Modifier.fillMaxSize())
        if (editable) Box(Modifier.align(Alignment.BottomEnd).size(36.dp).background(Color.Black,CircleShape)
            .border(1.dp,bloqadeColors.accent,CircleShape),contentAlignment = Alignment.Center) {
            Glyph(Mark.Edit,20,bloqadeColors.text)
        }
    }
    if (dialog) Panel("Profile picture",{ dialog = false }) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.SpaceEvenly) {
            repeat(4) { i ->
                Design(i,Modifier.size(48.dp).clickable { choose(i.toString()) }
                    .semantics { contentDescription = "Avatar ${i+1}" })
            }
        }
        Action("Choose photo") { pick.launch(arrayOf("image/*")) }
    }
}
