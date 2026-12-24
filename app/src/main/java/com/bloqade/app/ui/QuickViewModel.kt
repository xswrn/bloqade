package com.bloqade.app.ui

import androidx.lifecycle.viewModelScope
import com.bloqade.app.blocking.engine.SessionEngine
import com.bloqade.app.blocking.policy.Health
import com.bloqade.app.core.permissions.*
import com.bloqade.app.data.*
import com.bloqade.app.data.local.SessionDatabase
import com.bloqade.app.data.local.TicketPolicy
import com.bloqade.app.domain.Session
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*

internal data class BlockRequest(val minutes: Int, val packages: Set<String>, val suitcase: String?, val slot: Int?)

internal sealed interface Prompt {
    data class Review(val block: BlockRequest) : Prompt
    data object Access : Prompt
    data class Error(val reason: String) : Prompt
}

@HiltViewModel
internal class QuickViewModel @Inject constructor(
    state: androidx.lifecycle.SavedStateHandle,
    private val database: SessionDatabase,
    engine: SessionEngine, preferences: AllowedPreferences,
    dnd: SessionDnd, monitor: ProtectionMonitor
) : SessionViewModel(engine, preferences, dnd, monitor) {
    val prompt = MutableStateFlow<Prompt?>(null)
    val busy = MutableStateFlow(false)
    val useSelection = state.getMutableStateFlow("useSelection", true)
    private val started = Channel<Unit>(Channel.CONFLATED)
    val confirmations = started.receiveAsFlow()

    val folders = preferences.folders.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private fun update(error: String, action: suspend () -> Unit) {
        if (!busy.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                prompt.value = Prompt.Error(error)
            } finally {
                busy.value = false
            }
        }
    }

    fun choose(index: Int, content: Suitcase? = null) = update("Could not save this suitcase.") {
        val saved = preferences.choose(index, content)
        selection.value = saved.selected.packages
        useSelection.value = true
    }

    fun addTestPack(count: Int) = update("Could not add test tickets.") {
        check(TicketPolicy.credit(database, count))
    }

    fun request(minutes: Int, accessible: Boolean) {
        if (prompt.value != null || busy.value) return
        val packages = if (useSelection.value) selection.value else emptySet()
        if (packages == null || packages.size > Session.MAX_APPS) {
            prompt.value = Prompt.Error("Select up to ${Session.MAX_APPS} apps or choose No suitcase before starting.")
            return
        }
        if (minutes !in 1..Session.QUICK_MAX) {
            prompt.value = Prompt.Error("Choose between 1 and 720 minutes.")
            return
        }
        val folder = folders.value.takeIf { useSelection.value }
        val request = BlockRequest(minutes, Session.snapshot(packages), folder?.selected?.name, folder?.index)
        if (!protectionReady()) prompt.value = Prompt.Access
        else if (accessible || minutes > Session.STANDARD_MAX) prompt.value = Prompt.Review(request)
        else commit(request, false)
    }

    fun confirm(review: Prompt.Review) {
        if (prompt.compareAndSet(review, null)) commit(review.block, true)
    }

    private fun protectionReady(): Boolean {
        monitor.refresh()
        return protection.value.health(false) == Health.READY
    }

    private fun commit(request: BlockRequest, confirmed: Boolean) {
        if (!busy.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                val success = engine.startQuick(request.minutes, request.packages, confirmed, ::protectionReady)
                if (success) started.trySend(Unit)
                else if (engine.current() == null) {
                    prompt.value = if (!protectionReady()) Prompt.Access
                    else Prompt.Error("Session could not be saved. Check storage and try again.")
                }
            } finally {
                busy.value = false
            }
        }
    }
}
