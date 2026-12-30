package com.bloqade.app.ui

import androidx.lifecycle.viewModelScope
import com.bloqade.app.blocking.engine.*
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
    data object AlarmAccess : Prompt
    data class RoutineError(val reason: String) : Prompt
    data object Access : Prompt
    data class Error(val reason: String) : Prompt
}

@HiltViewModel
internal class QuickViewModel @Inject constructor(
    state: androidx.lifecycle.SavedStateHandle,
    private val database: SessionDatabase,
    private val scheduler: RoutineScheduler,
    private val routinePreferences: RoutinePreferences,
    engine: SessionEngine, preferences: AllowedPreferences,
    dnd: SessionDnd, monitor: ProtectionMonitor
) : SessionViewModel(engine, preferences, dnd, monitor) {
    val analytics = database.sessions().analytics()
    val prompt = MutableStateFlow<Prompt?>(null)
    val busy = MutableStateFlow(false)
    val useSelection = state.getMutableStateFlow("useSelection", true)
    private val started = Channel<Unit>(Channel.CONFLATED)
    val confirmations = started.receiveAsFlow()

    val folders = preferences.folders.retryWhen { error, attempt ->
        if (error !is java.io.IOException) return@retryWhen false
        delay(minOf(30_000L, (attempt + 1) * 2_000L))
        true
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val drafts = MutableStateFlow<List<RoutineDraft>>(emptyList())
    val routines = drafts.asStateFlow()
    private val writes = Channel<Pair<Int, RoutineDraft>>(Channel.UNLIMITED)

    init {
        viewModelScope.launch {
            while (drafts.value.isEmpty()) {
                try {
                    drafts.value = routinePreferences.load()
                } catch (_: java.io.IOException) {
                    prompt.compareAndSet(null, Prompt.RoutineError("Could not load routines. Retrying…"))
                    delay(5000)
                }
            }
            for ((index, draft) in writes) {
                if (drafts.value[index] != draft) continue
                try {
                    val saved = scheduler.edit(index, draft)
                    if (drafts.value[index] == draft) replace(index, saved[index])
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (drafts.value[index] == draft) {
                        try {
                            val saved = routinePreferences.load()[index]
                            if (drafts.value[index] == draft) replace(index, saved)
                        } catch (_: java.io.IOException) {
                            prompt.value = Prompt.RoutineError("Unable to verify saved changes. Retrying…")
                            while (drafts.value[index] == draft) {
                                delay(5000)
                                val saved = try { routinePreferences.load()[index] }
                                    catch (_: java.io.IOException) { continue }
                                if (drafts.value[index] == draft) replace(index, saved)
                                break
                            }
                            continue
                        }
                        prompt.value = Prompt.RoutineError(if (e is ScheduleError) e.message.orEmpty()
                            else "Could not save routine changes.")
                    }
                }
            }
        }
    }

    fun checkRoutines() {
        viewModelScope.launch {
            scheduler.refresh()
            val routines = try { routinePreferences.load() } catch (_: java.io.IOException) {
                prompt.compareAndSet(null, Prompt.RoutineError("Could not verify your routines."))
                return@launch
            }
            if (routines.any { it.enabled } && !scheduler.precise())
                prompt.compareAndSet(null, Prompt.AlarmAccess)
        }
    }

    private fun replace(index: Int, draft: RoutineDraft) {
        drafts.update { it.toMutableList().apply { set(index, draft) } }
    }

    fun editRoutine(index: Int, draft: RoutineDraft) {
        if (draft.enabled && !drafts.value[index].enabled) {
            if (!protectionReady()) {
                prompt.value = Prompt.Access
                return
            }
            if (!scheduler.precise()) {
                prompt.value = Prompt.AlarmAccess
                return
            }
        }
        replace(index, draft)
        writes.trySend(index to draft)
    }

    private fun update(error: String, action: suspend () -> Unit) {
        if (!busy.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: ScheduleError) {
                prompt.value = Prompt.RoutineError(e.message.orEmpty())
            } catch (_: Exception) {
                prompt.value = Prompt.Error(error)
            } finally {
                busy.value = false
            }
        }
    }

    fun choose(index: Int, content: Suitcase? = null) = update("Could not save this suitcase.") {
        val saved = scheduler.choose(index, content)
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
                val success = scheduler.quick(request.minutes, request.packages, confirmed)
                if (success) started.trySend(Unit)
                else if (engine.current() == null) {
                    prompt.value = if (!protectionReady()) Prompt.Access
                    else Prompt.Error("Session could not be saved. Check storage and try again.")
                }
            } catch (e: ScheduleError) {
                prompt.value = Prompt.Error(e.message.orEmpty())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                prompt.value = Prompt.Error("Could not verify session storage. Please retry.")
            } finally {
                busy.value = false
            }
        }
    }
}
