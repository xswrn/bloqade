package com.bloqade.app.ui.ticket

import android.graphics.Paint
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.bloqade.app.ui.focus.*
import com.bloqade.app.ui.theme.bloqadeColors
import kotlinx.coroutines.*
import java.time.OffsetDateTime
import kotlin.math.*

@Composable
internal fun TearPlayground(data: TicketData, leave: () -> Unit) {
    val context=LocalContext.current
    val m=rememberMotion(RedemptionAction({
        data.copy(issue=requireNotNull(data.issue).copy(redeemedAt=OffsetDateTime.now()))
    },{}))
    val stock by produceState<TicketStock?>(TicketStock.cached) {
        value=TicketStock.obtain(context.resources)
    }
    val accent=bloqadeColors.accent
    BackHandler { m.reset(); leave() }
    Column(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding(),
        horizontalAlignment=Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
            val width=minOf(maxWidth*.855f,maxHeight/1.59f)
            stock?.let {
                MovingPaper(it,data,Modifier.width(width).height(width*1.54f),m,
                    "Tear one simulated ticket", remember { mutableFloatStateOf(0f) }) {}
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
            for (i in 0..4) Text("${i*25}%",color=Color.White,modifier=Modifier
                .clickable { m.reset(i*.25f) }.padding(vertical=14.dp,horizontal=8.dp))
        }
        Text("Reset preview",color=accent,modifier=Modifier.clickable { m.reset() }.padding(14.dp))
    }
}
