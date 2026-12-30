package com.bloqade.app.ui

import com.bloqade.app.ui.ticket.*
import com.bloqade.app.domain.title
import android.content.Intent
import android.provider.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bloqade.app.ui.components.clock.rememberLocalMinute
import com.bloqade.app.ui.focus.ActiveFocusScreen
import com.bloqade.app.ui.focus.FocusScreenState

@Composable
internal fun SessionHome(model: SessionViewModel, timer: Countdown, labels: Map<String, String>,
                         open: (String) -> Unit) {
    val session = timer.session ?: return
    val context = androidx.compose.ui.platform.LocalContext.current
    val dnd by model.dnd.state.collectAsStateWithLifecycle()
    var explain by remember { mutableStateOf(false) }
    fun notice(value: String) = android.widget.Toast.makeText(context,value,
        android.widget.Toast.LENGTH_SHORT).show()
    LaunchedEffect(model) { model.dnd.notices.collect { notice(it) } }
    val snapshot = remember(session.allowed,labels) {
        session.allowed.associateWith { labels[it] ?: it }
    }
    val count by model.balance.collectAsStateWithLifecycle()
    val held by model.presentation.collectAsStateWithLifecycle()
    val action = remember(session.id) {
        RedemptionAction({
            model.redeem(model.countdown.value.takeIf { it.session?.id == session.id } ?: timer)?.asPaper()
        }, { model.presentation.value=null })
    }
    DisposableEffect(action) {
        onDispose { model.presentation.value=null }
    }
    val issue by com.bloqade.app.data.local.TicketPolicy.current.collectAsStateWithLifecycle()
    val ticket = remember(session.id, issue, count>0 || held!=null) {
        TicketData(session.title, session.duration, if (count>0 || held!=null)
            TicketIssue(session.id,Acquisition.valueOf(issue.acquisition),issue.amount?.toBigDecimal(),issue.currency) else null)
    }
    CompositionLocalProvider(LocalRedemption provides action) {
    ActiveFocusScreen(rememberLocalMinute(), FocusScreenState(dnd.enabled,false,
        timer.remainingMs,session.duration,apps=snapshot,dndKnown=dnd.filter!=0,ticketData=ticket,tickets=count.coerceAtLeast(0)),
        changeDnd={ on ->
            when {
                !on && !dnd.owned -> notice("DND is controlled by Android or another mode")
                !dnd.access -> explain=true
                else -> model.dnd.request(session.id,on)
            }
        },launch={ pkg -> if (model.permitted(session.id,pkg)) open(pkg) })
    }
    if (explain) AlertDialog(onDismissRequest={ explain=false },
        title={ Text("Allow Do Not Disturb access?") },
        text={ Text("bloqade uses a focus rule to request priority interruptions until the session ends. Other modes may remain active. Blocking works without access. After granting access, drag down again to enable.") },
        confirmButton={ TextButton(onClick={
            explain=false
            runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
                .onFailure { notice("Open Do Not Disturb access in Settings") }
        }) { Text("Open Settings") } },
        dismissButton={ TextButton(onClick={ explain=false }) { Text("Cancel") } })
}
