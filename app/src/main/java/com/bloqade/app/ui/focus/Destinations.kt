package com.bloqade.app.ui.focus

import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.core.graphics.drawable.toBitmap
import com.bloqade.app.ui.theme.*
import kotlinx.coroutines.*


@Composable
private fun Symbol(index: Int, accent: Boolean, modifier: Modifier) {
    val colors = bloqadeColors
    val color = if (accent) colors.accent else colors.text
    Canvas(modifier) {
        val u = size.minDimension / 24
        val stroke = Stroke(u*1.45f,cap=StrokeCap.Round,join=StrokeJoin.Round)
        fun line(x: Int,y: Int,x2: Int,y2: Int) = drawLine(color,Offset(x*u,y*u),
            Offset(x2*u,y2*u),stroke.width,StrokeCap.Round)
        fun outline(x: Int,y: Int,w: Int,h: Int) = drawRoundRect(color,Offset(x*u,y*u),
            Size(w*u,h*u),CornerRadius(2*u),style=stroke)
        when(index%6) {
            0 -> for(i in 0..4) {
                val a = listOf(9,5,2,7,10)[i]
                line(2+5*i,a,2+5*i,24-a)
            }
            1 -> {
                outline(4,2,16,20); line(7,7,17,7)
                for (x in 8..16 step 4) for (y in 11..17 step 3) drawCircle(color,u,Offset(x*u,y*u))
            }
            2 -> { outline(4,2,16,20); line(8,7,16,7); line(8,12,16,12); line(8,17,12,17) }
            3 -> { outline(2,5,20,16); line(2,10,22,10); line(7,2,7,7); line(17,2,17,7) }
            4 -> { outline(5,2,14,5); line(6,7,9,12); line(18,7,15,12); outline(9,12,6,10) }
            else -> {
                drawCircle(color,8*u,Offset(12*u,14*u),style=stroke)
                line(12,14,15,10); line(12,2,12,5); line(9,2,15,2); line(18,8,20,6)
            }
        }
    }
}

@Composable
private fun Caption(label: String, size: Int = 12) {
    Text(label,fontFamily=FontFamily.Monospace,fontSize=size.sp,color=bloqadeColors.text,
        maxLines=1,overflow=TextOverflow.Ellipsis)
}

@Composable
internal fun Allowed(apps: Map<String,String>, launch: ((String) -> Unit)?) {
    val pm = LocalContext.current.packageManager
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(Modifier.padding(start=24.dp,end=84.dp,top=maxHeight*.275f)
            .height(maxHeight*.435f).verticalScroll(rememberScrollState()),
            verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Caption("ALLOWED APPS")
            if (apps.isEmpty()) Caption("Essentials only",16)
            apps.entries.chunked(3).forEachIndexed { row, pair ->
                Row(Modifier.fillMaxWidth()) {
                    pair.forEachIndexed { col, (pkg,label) ->
                        val icon by produceState<ImageBitmap?>(null,pkg) {
                            if (launch!=null) value=withContext(Dispatchers.IO) {
                                runCatching {
                                    requireNotNull(pm.getLaunchIntentForPackage(pkg))
                                    pm.getApplicationIcon(pkg).toBitmap(112,112,Bitmap.Config.ARGB_8888).asImageBitmap()
                                }.getOrNull()
                            }
                        }
                        Column(Modifier.weight(1f).heightIn(min=76.dp)
                            .clickable(enabled=launch!=null && icon!=null) { launch?.invoke(pkg) },
                            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                            if (launch==null) Symbol(row*3+col,true,Modifier.size(30.dp))
                            else icon?.let { Image(it,null,Modifier.size(40.dp)) }
                            Spacer(Modifier.height(6.dp))
                            Caption(if (launch!=null && icon==null) "Unavailable" else label)
                        }
                    }
                    repeat(3 - pair.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
