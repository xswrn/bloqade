package com.bloqade.app

import androidx.compose.runtime.mutableStateOf
import com.bloqade.app.blocking.engine.SessionEngine
import com.bloqade.app.domain.*
import com.bloqade.app.ui.idle.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class QuickBlockTest {
    private val now = Reading(900_000, 5_000, 12)
    private class Store : SessionStore {
        var row: Session? = null
        override suspend fun load() = row
        override suspend fun save(session: Session) { row = session }
    }

    @Test fun boundariesAndConsent() {
        for (m in listOf(1,29,30,59,60,61,179,180,181,719,720)) {
            val s = Session.start(m, emptySet(), now, Source.QUICK_BLOCK, m > 180)
            assertEquals(m * 60000L, s.remaining(now))
            assertEquals(m, QuickSelection(m).let { it.hours * 60 + it.minutes })
            if (m > 180) assertThrows(IllegalArgumentException::class.java) {
                Session.start(m, emptySet(), now, Source.QUICK_BLOCK)
            }
        }
        for (m in listOf(0,721)) assertThrows(IllegalArgumentException::class.java) {
            Session.start(m, emptySet(), now, Source.QUICK_BLOCK, true)
        }
        assertThrows(IllegalArgumentException::class.java) {
            Session.start(181, emptySet(), now, Source.TEST, true)
        }
        val nine = (1..9).map { it.toString() }.toSet()
        Session.start(1, nine, now, Source.QUICK_BLOCK)
        assertThrows(IllegalArgumentException::class.java) {
            Session.start(1, (1..10).map { it.toString() }.toSet(), now, Source.QUICK_BLOCK)
        }
    }

    @Test fun protectedSingleCommitAndRecovery() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val store = Store()
            val engine = SessionEngine({ now },store,scope)
            val packages = mutableSetOf("clock")
            assertFalse(engine.startQuick(181,packages,true) { false })
            assertNull(store.row)
            val starts = List(12) { async(Dispatchers.Default) {
                engine.startQuick(181,packages,true) { true }
            } }.awaitAll()
            assertEquals(1, starts.count { it })
            packages.clear()
            val restored = SessionEngine({ now.copy(elapsed = 8000) },store,scope)
            val current = requireNotNull(restored.refresh())
            assertEquals(Source.QUICK_BLOCK,current.source)
            assertEquals(setOf("clock"),current.allowed)
            assertEquals(181*60000L-3000,restored.remaining(current))
        } finally { scope.cancel() }
    }

    @Test fun smoothGainAndBoundedCoast() {
        assertEquals(1f,WheelTuning.gain(55f),0f)
        assertTrue(WheelTuning.gain(600f) in 2f..6f)
        assertEquals(WheelTuning.gain(-1500f),WheelTuning.gain(1500f),0f)
        assertEquals(0f,WheelTuning.coast(95f,10f),0f)
        assertEquals(-WheelTuning.maxCoast,WheelTuning.coast(-4000f,10f),0f)
    }

    @Test fun precisionInterruptReverseAndDismiss() = runBlocking {
        val wheel = Wheel(mutableStateOf(QuickSelection()),this) {}
        wheel.select(Preset.Custom)
        wheel.touch(0)
        repeat(4) { wheel.drag(2.5f,10f,(it+1)*50L) }
        assertEquals(31,wheel.selection.totalMinutes)
        wheel.drag(200f,10f,225)
        val fast = wheel.selection.totalMinutes
        assertTrue(fast > 180)
        wheel.release(10f,225,false)
        wheel.touch(230)
        wheel.drag(-10f,10f,430)
        yield()
        assertEquals(fast - 1, wheel.selection.totalMinutes)
        wheel.drag(-5000f,10f,450)
        assertEquals(1,wheel.selection.totalMinutes)
        wheel.drag(5000f,10f,470)
        assertEquals(720,wheel.selection.totalMinutes)
        wheel.adjust(60)
        wheel.dismiss()
        assertTrue(wheel.selection.selected(Preset.Custom))
        assertFalse(wheel.selection.rulerVisible)
        assertEquals(60,wheel.selection.totalMinutes)
        wheel.select(Preset.ThreeHours)
        assertEquals(QuickSelection(180),wheel.selection)
    }

    @Test fun slideMustFinishOnRelease() {
        assertFalse(WheelTuning.completes(0f,true))
        assertFalse(WheelTuning.completes(.85f,true))
        assertFalse(WheelTuning.completes(1f,false))
        assertTrue(WheelTuning.completes(.99f,true))
    }
}
