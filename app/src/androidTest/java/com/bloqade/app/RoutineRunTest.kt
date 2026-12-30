package com.bloqade.app

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.bloqade.app.blocking.engine.SessionEngine
import com.bloqade.app.data.RoutineDraft
import com.bloqade.app.data.scheduledWindows
import java.time.LocalDate
import java.time.ZoneId
import com.bloqade.app.data.local.*
import com.bloqade.app.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test

class RoutineRunTest {
    @Test fun shiftedEndHandsOffAndOnlyNaturalMinutesCount() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, SessionDatabase::class.java).build()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val day = LocalDate.of(2026,3,8)
            val zone = ZoneId.of("America/New_York")
            val drafts = listOf(
                RoutineDraft("First",110,165,64,lock=0,enabled=true),
                RoutineDraft("Second",180,220,64,lock=0,enabled=true)
            )
            val (first,second) = drafts.scheduledWindows(day.atStartOfDay(zone).toInstant().toEpochMilli(), zone)
            val start = first.start
            var time = start
            val engine = SessionEngine(Clock { Reading(time,time-start+1000,1) }, RoomSessionStore(db),scope)
            assertTrue(engine.startRoutine(first.key,first.end,emptySet()) { true })
            assertEquals(600_000L,engine.current()!!.duration)
            time = second.start
            assertTrue(engine.startRoutine(second.key,second.end,emptySet()) { true })
            time += 20*60_000L
            assertNotNull(engine.redeem(second.key))
            val rows = db.sessions().analytics().first()
            assertEquals(2,rows.size)
            val history = FocusHistory(rows,zone)
            assertEquals(30*60_000L,history.report(RangeMode.Day,day).total)
            assertEquals(5,history.streakMinutesLeft(day))
            assertTrue(engine.startQuick(5,emptySet(),false) { true })
            time += 5*60_000L
            assertNull(engine.refresh())
            assertEquals(0,FocusHistory(db.sessions().analytics().first(),zone).streakMinutesLeft(day))
        } finally {
            scope.cancel()
            db.close()
        }
    }

    @Test fun lateStartAndReplayProtection() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, SessionDatabase::class.java).build()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            var now = Reading(100000, 10000, 1)
            val store = RoomSessionStore(db)
            val engine = SessionEngine(Clock { now }, store, scope)
            val id = "weekly/0/2026-12-21/1140"
            val apps = mutableSetOf("allowed")
            assertFalse(engine.startRoutine(id, 155000, apps) { false })
            assertFalse(db.sessions().ran(id))
            assertTrue(engine.startRoutine(id, 155000, apps) { true })
            apps.clear()
            assertEquals(55000L, engine.current()!!.duration)
            assertEquals(setOf("allowed"), store.load()!!.allowed)
            assertFalse(engine.startQuick(1, emptySet(), false) { true })
            now = Reading(155000, 65000, 1)
            assertNull(engine.refresh())
            assertTrue(engine.startQuick(1, emptySet(), false) { true })
            assertTrue(db.sessions().ran(id))
            val interval = db.sessions().analytics().first().single()
            assertEquals(id,interval.id)
            assertFalse(interval.early)
            assertEquals(55000L,interval.finished-interval.started)
        } finally {
            scope.cancel()
            db.close()
        }
    }
}
