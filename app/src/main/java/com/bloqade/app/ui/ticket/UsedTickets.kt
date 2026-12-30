package com.bloqade.app.ui.ticket

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bloqade.app.domain.Receipt
import com.bloqade.app.ui.idle.Mono
import com.bloqade.app.ui.theme.bloqadeColors
import kotlinx.coroutines.flow.Flow

@Composable
internal fun UsedTickets(source: Flow<List<Receipt>>, back:()->Unit) {
    BackHandler { back() }
    val records by source.collectAsStateWithLifecycle(initialValue=null)
    val resources = LocalResources.current
    val stock by produceState<TicketStock?>(TicketStock.cached) {
        value=TicketStock.obtain(resources)
    }
    val flat=remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(Modifier.fillMaxSize().background(bloqadeColors.surface)) {
        val inset=maxWidth*.021f
        val width=minOf(maxWidth*.855f,450.dp)
        Column(Modifier.fillMaxSize().padding(inset).clip(RoundedCornerShape(maxWidth*.12f))
            .background(Color.Black).safeDrawingPadding(),horizontalAlignment=Alignment.CenterHorizontally) {
            Column(Modifier.width(width)) {
                Mono("‹ Back",16.dp,Modifier.clickable(onClick=back).padding(vertical=16.dp),bloqadeColors.accent)
                Mono("USED TICKETS",20.dp,Modifier.padding(bottom=20.dp))
            }
            if (records?.isEmpty()==true) Text("No used tickets yet.",color=bloqadeColors.secondary)
            val material=stock
            if (material!=null) LazyColumn(verticalArrangement=Arrangement.spacedBy(24.dp),
                contentPadding=PaddingValues(bottom=44.dp)) {
                items(records.orEmpty(),key={it.sessionId}) { row ->
                    val data=remember(row) { row.asPaper() }
                    TicketPaper(material,data,0,0,flat,Modifier.width(width).height(width*1.02f))
                }
            }
        }
    }
}
