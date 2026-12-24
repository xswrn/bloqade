package com.bloqade.app

import com.bloqade.app.blocking.engine.SessionEngine
import com.bloqade.app.blocking.policy.*
import com.bloqade.app.domain.*
import kotlinx.coroutines.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class SessionEngineTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var now = Reading(1_000_000, 50_000, 8)
    private var saved: Session? = null
    private var fail = false
    private val store = object : SessionStore {
        override suspend fun load() = saved
        override suspend fun save(session: Session) {
            check(!fail)
            saved = session
        }
    }
    private fun engine() = SessionEngine({ now }, store, scope)
    private val engine = engine()
    private fun advance(ms: Long) {
        now = now.copy(wall = now.wall + ms, elapsed = now.elapsed + ms)
    }
    private suspend fun start(): Session {
        assertTrue(engine.start(1, setOf("allowed")))
        return requireNotNull(engine.current())
    }

    @After fun stop() = scope.cancel()

    @Test fun persistsBeforeEnforcement() = runBlocking {
        fail = true
        assertFalse(engine.start(1, emptySet()))
        assertNull(engine.current())
        fail = false
        assertEquals(start(), saved)
    }

    @Test fun invalidStandardMinutes() {
        for (minutes in listOf(-1, 0, 181, 721, Int.MAX_VALUE)) {
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking { engine.start(minutes, emptySet()) }
            }
        }
    }

    @Test fun concurrentStarts() = runBlocking {
        val results = List(10) { async(Dispatchers.Default) { engine.start(5, emptySet()) } }
        assertEquals(1, results.awaitAll().count { it })
        assertEquals(300_000L, engine.remaining(saved!!))
    }

    @Test fun snapshotCannotChange() = runBlocking {
        val selection = mutableSetOf("first")
        engine.start(1, selection)
        selection.add("next")
        assertEquals(setOf("first"), saved!!.allowed)
        assertThrows(UnsupportedOperationException::class.java) {
            (saved!!.allowed as MutableSet).clear()
        }
        Unit
    }

    @Test fun sleepAndRestart() = runBlocking {
        val original = start()
        advance(27_123)
        val restored = engine().refresh()!!
        assertEquals(original.id, restored.id)
        assertEquals(32_877L, engine.remaining(restored))
    }

    @Test fun exactBoundary() = runBlocking {
        val session = start()
        advance(59_999)
        assertEquals(1L, engine.remaining(session))
        assertEquals(1L, displaySeconds(1))
        assertEquals(1L, displaySeconds(1499))
        assertEquals(2L, displaySeconds(1500))
        assertNotNull(engine.current())
        advance(1)
        assertNull(engine.current())
        assertNull(engine.refresh())
        assertEquals(Status.EXPIRED, saved!!.status)
    }

    @Test fun expiredRecoveryAndRollback() = runBlocking {
        start()
        // A dead process cannot run its old expiry job against the new boot's
        // fake clock. Join it before exercising recovery on a fresh engine.
        scope.coroutineContext.job.children.toList().forEach { it.cancelAndJoin() }
        advance(65_000)
        assertNull(engine().refresh())
        assertEquals(Status.EXPIRED, saved!!.status)
        now = Reading(999_000, 100, 9)
        assertNull(engine().refresh())
    }

    private fun drift(delta: Long) = runBlocking {
        val s = start()
        advance(12_000)
        now = now.copy(wall = now.wall + delta)
        assertEquals(48_000L, engine.remaining(engine.refresh()!!))
        assertEquals(s.end + delta, saved!!.end)
        assertEquals(48_000L, engine.remaining(engine().refresh()!!))
    }
    @Test fun forwardClock() = drift(600_000)
    @Test fun backwardClock() = drift(-5_000)
    @Test fun smallDrift() = runBlocking {
        val s = start()
        now = now.copy(wall = now.wall + 4999)
        assertEquals(s, engine.refresh())
    }

    @Test fun reboot() = runBlocking {
        val s = start()
        now = Reading(s.start + 25_000, 1200, 9)
        assertEquals(35_000L, engine.remaining(engine().refresh()!!))
        now = Reading(s.start - 1000, 800, 10)
        assertEquals(34_200L, engine.remaining(engine().refresh()!!))
        now = Reading(s.end + 1, 100, 11)
        assertNull(engine().refresh())
    }

    @Test fun packagePolicy() = runBlocking {
        val essentials = setOf("dialer", "home", "settings", "ime", "self", "system")
        val policy = BlockingPolicy(essentials)
        val session = start()
        for (pkg in essentials + "allowed") assertFalse(policy.blocks(session, pkg))
        assertTrue(policy.blocks(session, "new"))
        assertFalse(policy.blocks(null, "new"))
        assertFalse(policy.blocks(session, null))
    }

    @Test fun permissionLossAndReconnect() {
        val ready = Protection(enabled = true, connected = true)
        assertEquals(Health.READY, ready.health(true))
        assertEquals(Health.DEGRADED, ready.copy(connected = false).health(true))
        assertEquals(Health.DEGRADED, ready.copy(failed = true).health(true))
        assertEquals(Health.TIMER_ONLY, ready.copy(enabled = false).health(true))
        assertEquals(Health.OFF, Protection().health(false))
    }

    @Test fun expiryCancelsRetry() = runBlocking {
        start()
        var launches = 0
        assertFalse(redirect({ engine.current() != null }, { launches++ }, { advance(60_000) }))
        assertEquals(1, launches)
    }

    @Test fun focusChangeCancelsRetry() = runBlocking {
        var same = true
        var launches = 0
        assertFalse(redirect({ same }, { launches++ }, { same = false }))
        assertEquals(1, launches)
    }

    @Test fun boundedFailures() = runBlocking {
        var launches = 0
        assertTrue(redirect({ true }, { launches++ }, {}))
        assertEquals(2, launches)
    }
}
