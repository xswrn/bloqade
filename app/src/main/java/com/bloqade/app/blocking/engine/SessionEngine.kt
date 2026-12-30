package com.bloqade.app.blocking.engine

import com.bloqade.app.domain.*
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class SessionEngine @Inject constructor(
    private val clock: Clock,
    private val store: SessionStore,
    private val scope: CoroutineScope
) {
    private val mutex = Mutex()
    private val state = MutableStateFlow<Session?>(null)
    val session = state.asStateFlow()
    private val fault = MutableStateFlow(false)
    val storageFailed = fault.asStateFlow()
    @Volatile private var loaded = false

    fun knownIdle() = loaded && !mutex.isLocked && !fault.value && state.value == null
    private var expiry: Job? = null

    fun remaining(session: Session) = session.remaining(clock.now())

    fun current(): Session? = state.value?.takeIf { remaining(it) > 0 }

    val balance = store.ledger?.balance ?: flowOf(0)
    val history = store.ledger?.history ?: flowOf(emptyList())

    suspend fun redeem(id: String): Receipt? = serialized {
        val active = reconcile()?.takeIf { it.id == id } ?: return@serialized null
        val receipt = try {
            store.ledger?.redeem(active,clock)
        } catch (_: Exception) {
            // Re-read durable state before any later update can replace it.
            loaded = false
            fault.value = true
            null
        }
        if (receipt != null) {
            publish(null)
            fault.value = false
        } else {
            reconcile()
        }
        receipt
    }

    suspend fun refresh(): Session? = serialized { reconcile() }

    suspend fun start(minutes: Int, allowed: Set<String>): Boolean =
        commit(minutes, allowed, Source.TEST, false) { true }

    suspend fun startQuick(minutes: Int, allowed: Set<String>, extendedConfirmed: Boolean,
                           protectionReady: () -> Boolean): Boolean =
        commit(minutes, Session.snapshot(allowed), Source.QUICK_BLOCK, extendedConfirmed, protectionReady)

    suspend fun startRoutine(key: String, end: Long, packages: Set<String>, ready: () -> Boolean): Boolean = serialized {
        if (reconcile() != null || !loaded || !ready()) return@serialized false
        val now = clock.now()
        if (end <= now.wall || packages.size > Session.MAX_APPS) return@serialized false
        val next = Session(key, Source.ROUTINE, now.wall, end - now.wall, end, now, Session.snapshot(packages))
        if (!persist(next)) return@serialized false
        publish(next)
        true
    }

    private suspend fun commit(minutes: Int, allowed: Set<String>, source: Source,
                               confirmed: Boolean, ready: () -> Boolean): Boolean = serialized {
        if (reconcile() != null || !loaded) return@serialized false
        if (!ready()) return@serialized false
        val next = Session.start(minutes, allowed, clock.now(), source, confirmed)
        if (!persist(next)) return@serialized false
        publish(next)
        reconcile() != null
    }

    // A caller leaving the UI must not interrupt a successful commit before publication.
    private suspend fun <T> serialized(block: suspend () -> T): T =
        mutex.withLock { withContext(NonCancellable) { block() } }

    private suspend fun reconcile(): Session? {
        val old = if (loaded) state.value else try {
            store.load().also { loaded = true; fault.value = false }
        } catch (e: Exception) {
            fault.value = true
            return null
        }
        if (old == null || old.status != Status.ACTIVE) return null
        val next = old.reconcile(clock.now())
        if (next.status == Status.EXPIRED) {
            publish(null)
            if (!persist(next)) loaded = false
            return null
        }
        if ((next != old || fault.value) && !persist(next)) {
            if (state.value == null) loaded = false
            return current()
        }
        if (state.value != next) {
            if (state.value?.id == next.id && state.value?.end == next.end &&
                state.value?.anchor?.boot == next.anchor.boot) state.value = next
            else publish(next)
        }
        return current()
    }

    private suspend fun persist(next: Session): Boolean = try {
        store.save(next)
        fault.value = false
        true
    } catch (e: Exception) {
        fault.value = true
        false
    }

    private fun publish(next: Session?) {
        expiry?.cancel()
        state.value = next
        if (next != null) expiry = scope.launch {
            // This timer never wakes a sleeping phone. Checkpoints bound recovery
            // across reboot, while remaining() always uses elapsed time on this boot.
            while (isActive && state.value?.id == next.id) {
                val left = remaining(next)
                delay(minOf(left, Session.CHECKPOINT_MS))
                refresh()
                if (left == 0L) break
            }
        }
    }
}
