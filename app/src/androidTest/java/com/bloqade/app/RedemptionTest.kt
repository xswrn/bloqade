package com.bloqade.app

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.bloqade.app.blocking.engine.SessionEngine
import com.bloqade.app.data.local.*
import com.bloqade.app.domain.*
import com.bloqade.app.ui.ticket.*
import java.util.UUID
import java.util.Locale
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test

class RedemptionTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun simulatedPacksSurviveReopen() = runBlocking {
        val name = "pack-" + UUID.randomUUID()
        fun open() = Room.databaseBuilder(context, SessionDatabase::class.java, name).build()
        val db = open()
        try {
            val wallet = RoomSessionStore(db)
            val start = wallet.balance.first()
            var expected = start
            for (qty in listOf(1, 3, 10)) {
                assertTrue(TicketPolicy.credit(db, qty))
                expected += qty
                assertEquals(expected, wallet.balance.first())
            }
            assertEquals(0, db.tickets().credit(TicketPolicy.current.value.key, 2))
            db.close()
            val reopened = open()
            try {
                assertEquals(start + 14, RoomSessionStore(reopened).balance.first())
                assertTrue(RoomSessionStore(reopened).history.first().isEmpty())
            } finally {
                reopened.close()
            }
        } finally {
            if (db.isOpen) db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun legacyExpiredSurvivesSlotReplacement() = runBlocking {
        val name="fixture-"+UUID.randomUUID()
        val scope=CoroutineScope(SupervisorJob()+Dispatchers.Default)
        val now=Reading(1800000000000,3000,1)
        fun open()=Room.databaseBuilder(context,SessionDatabase::class.java,name)
            .addMigrations(ticketMigration, routineMigration, focusMigration, recoveryMigration).build()
        context.openOrCreateDatabase(name,0,null).use {
            it.execSQL("CREATE TABLE session (slot INTEGER NOT NULL PRIMARY KEY,id TEXT NOT NULL,source TEXT NOT NULL,start INTEGER NOT NULL,duration INTEGER NOT NULL,`end` INTEGER NOT NULL,wall INTEGER NOT NULL,elapsed INTEGER NOT NULL,boot INTEGER,packages TEXT NOT NULL,status TEXT NOT NULL)")
            it.execSQL("INSERT INTO session VALUES(1,'old','QUICK_BLOCK',1800000000000,60000,1800000060000,1800000000000,3000,1,'clock','EXPIRED')")
            it.version=1
        }
        try {
            var db=open()
            val engine = SessionEngine(Clock { now }, RoomSessionStore(db), scope)
            assertTrue(engine.startQuick(1, emptySet(), false) { true })
            val history = db.sessions().analytics().first()
            assertEquals(1, history.size)
            assertEquals("old", history.single().id)
            assertFalse(history.single().early)
            scope.coroutineContext.job.cancelAndJoin()
            db.close()
            db = open()
            assertEquals("old", db.sessions().analytics().first().single().id)
            db.close()
        } finally {
            scope.cancel()
            context.deleteDatabase(name)
        }
        Unit
    }

    @Test fun migrateAndReopen() = runBlocking {
        val name="fixture-"+UUID.randomUUID()
        val scope=CoroutineScope(SupervisorJob()+Dispatchers.Default)
        val now=Reading(1800000000000,3000,1)
        fun open()=Room.databaseBuilder(context,SessionDatabase::class.java,name)
            .addMigrations(ticketMigration, routineMigration, focusMigration, recoveryMigration).build()
        context.openOrCreateDatabase(name,0,null).use {
            it.execSQL("CREATE TABLE session (slot INTEGER NOT NULL PRIMARY KEY,id TEXT NOT NULL,source TEXT NOT NULL,start INTEGER NOT NULL,duration INTEGER NOT NULL,`end` INTEGER NOT NULL,wall INTEGER NOT NULL,elapsed INTEGER NOT NULL,boot INTEGER,packages TEXT NOT NULL,status TEXT NOT NULL)")
            it.execSQL("INSERT INTO session VALUES(1,'old','QUICK_BLOCK',1800000000000,60000,1800000060000,1800000000000,3000,1,'clock','ACTIVE')")
            it.version=1
        }
        try {
            var db=open()
            val store=RoomSessionStore(db)
            val e=SessionEngine(Clock { now },store,scope)
            assertEquals(setOf("clock"),e.refresh()!!.allowed)
            assertEquals(999,e.balance.first())
            assertNull(e.redeem("wrong"))
            val results=List(8) { async(Dispatchers.Default) { e.redeem("old") } }.awaitAll()
            val receipt=results.filterNotNull().single()
            assertNull(e.current())
            assertEquals(998,e.balance.first())
            assertEquals("FREE",receipt.asPaper().issue!!.cost(Locale.US))
            assertEquals(now.wall,receipt.asPaper().issue!!.redeemedAt!!.toInstant().toEpochMilli())
            assertEquals(Status.REDEEMED,store.load()!!.status)
            val logged = db.sessions().analytics().first().single()
            assertTrue(logged.early)
            assertEquals("old", logged.id)
            db.close()
            db=open()
            val after=SessionEngine(Clock { now.copy(boot=2) },RoomSessionStore(db),scope)
            assertNull(after.refresh())
            assertEquals(998,after.balance.first())
            assertEquals(receipt,after.history.first().single())
            assertTrue(after.startQuick(1,emptySet(),false){true})
            val second=after.redeem(after.current()!!.id)!!
            assertEquals(997,after.balance.first())
            assertEquals(listOf(second,receipt),after.history.first())
            db.close()
        } finally {
            scope.cancel()
            context.deleteDatabase(name)
        }
        Unit
    }

    @Test fun rollbackExpiryAndEmpty() = runBlocking {
        val db=Room.inMemoryDatabaseBuilder(context,SessionDatabase::class.java).build()
        val scope=CoroutineScope(SupervisorJob()+Dispatchers.Default)
        try {
            val store=RoomSessionStore(db)
            val now=Reading(1800000000000,3000,1)
            var elapsed=3000L
            val e=SessionEngine(Clock { now.copy(elapsed=elapsed) },store,scope)
            assertTrue(e.start(1,emptySet()))
            val current=e.current()!!
            val sql=db.openHelper.writableDatabase
            sql.execSQL("CREATE TRIGGER fail BEFORE INSERT ON redemptions BEGIN SELECT RAISE(ABORT,'test'); END")
            assertNull(e.redeem(current.id))
            assertEquals(999,e.balance.first())
            assertEquals(current,e.current())
            sql.execSQL("DROP TRIGGER fail")
            var samples=0
            assertNull(store.redeem(current,Clock {
                if(++samples>=3) now.copy(elapsed=63000) else now
            }))
            assertEquals(999,e.balance.first())
            assertTrue(e.history.first().isEmpty())
            elapsed=63000
            assertNull(e.redeem(current.id))
            assertNull(e.current())
            assertEquals(999,e.balance.first())
            sql.execSQL("UPDATE wallet SET remaining=1")
            assertTrue(e.start(1,emptySet()))
            assertNotNull(e.redeem(e.current()!!.id))
            assertEquals(0,e.balance.first())
            assertTrue(e.start(1,emptySet()))
            assertNull(e.redeem(e.current()!!.id))
            assertNotNull(e.current())
            assertEquals(0,e.balance.first())
            assertEquals(1,e.history.first().size)
        } finally { scope.cancel(); db.close() }
    }

    @Test fun manyReceipts() = runBlocking {
        val db=Room.inMemoryDatabaseBuilder(context,SessionDatabase::class.java).build()
        try {
            val store=RoomSessionStore(db)
            repeat(500) {
                db.tickets().insert(Redemption(Receipt("$it","r$it",TicketPolicy.development.key,"Test", "TEST",0,
                    60000,"PAID","2.75","EUR",1800000000000+it,19800,"Asia/Kolkata")))
            }
            val all=store.history.first()
            assertEquals(500,all.size)
            assertEquals("499",all.first().sessionId)
            assertEquals("€2.75",all.last().asPaper().issue!!.cost(Locale.US))
        } finally { db.close() }
    }
}
