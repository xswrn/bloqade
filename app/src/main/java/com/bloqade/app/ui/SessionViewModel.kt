package com.bloqade.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bloqade.app.blocking.engine.SessionEngine
import com.bloqade.app.core.permissions.ProtectionMonitor
import com.bloqade.app.data.*
import com.bloqade.app.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class Countdown(val session: Session? = null, val seconds: Long = 0, val remainingMs: Long = 0)

abstract class SessionViewModel(
    protected val engine: SessionEngine,
    protected val preferences: AllowedPreferences,
    val dnd: com.bloqade.app.core.permissions.SessionDnd,
    protected val monitor: ProtectionMonitor
) : ViewModel() {
    val balance = engine.balance.retryWhen { cause, attempt ->
        if (cause !is android.database.sqlite.SQLiteException) return@retryWhen false
        delay(minOf(30_000L, (attempt + 1) * 2000L))
        true
    }.stateIn(viewModelScope, SharingStarted.Eagerly, -1)
    val receipts = engine.history
    // A frozen presentation is retained during the commit and receipt animation only.
    val presentation = MutableStateFlow<Countdown?>(null)

    suspend fun redeem(timer: Countdown): Receipt? {
        val id = timer.session?.id ?: return null
        if (!presentation.compareAndSet(null,timer)) return null
        return try {
            engine.redeem(id).also { if (it==null) presentation.value=null }
        } catch (e: CancellationException) {
            presentation.value=null
            throw e
        }
    }

    val currentSession = engine.session
    val protection = monitor.status
    val storageFailed = engine.storageFailed
    val apps = MutableStateFlow<List<LauncherApp>>(emptyList())
    val selection = MutableStateFlow<Set<String>?>(null)
    val message = MutableStateFlow("")
    val ready = MutableStateFlow(false)

    val countdown = channelFlow {
        engine.session.collectLatest { session ->
            if (session != null) {
                while (true) {
                    val ms = engine.remaining(session)
                    if (ms <= 0) {
                        engine.refresh()
                        break
                    }
                    send(Countdown(session, displaySeconds(ms), ms))
                    delay(minOf(1000L, ms))
                }
            } else send(Countdown())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), Countdown())

    init {
        viewModelScope.launch {
            engine.session.map { it != null }.distinctUntilChanged().drop(1).collect { running ->
                if (!running) apps.value = preferences.apps()
            }
        }
        viewModelScope.launch {
            preferences.selection.retryWhen { error, attempt ->
                if (error !is java.io.IOException) return@retryWhen false
                message.value = "Could not load selection"
                selection.value = null
                delay(minOf(30_000L, (attempt + 1) * 2000L))
                true
            }
                .collect { selection.value = it }
        }
    }

    fun permitted(id: String, pkg: String) =
        engine.current()?.let { it.id == id && pkg in it.allowed } == true

    fun resume() {
        dnd.refresh()
        monitor.refresh()
        viewModelScope.launch {
            val active = engine.refresh()
            ready.value = true
            // Don't rescan and load every installed label during a redirect.
            if (active == null || apps.value.isEmpty()) apps.value = preferences.apps()
        }
    }

}
