package com.bloqade.app

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.bloqade.app.data.local.*
import com.bloqade.app.domain.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class SessionStorageTest {
    @Test fun roundTripAndReplaceSingleSlot() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, SessionDatabase::class.java).build()
        try {
            val store = RoomSessionStore(db)
            assertNull(store.load())
            val first = Session.start(15, setOf("one.app", "two.app"), Reading(100, 0, null))
            store.save(first)
            assertEquals(first, RoomSessionStore(db).load())
            val expired = first.copy(status = Status.EXPIRED)
            store.save(expired)
            assertEquals(expired, store.load())
            val second = Session.start(1, emptySet(), Reading(100, 5, 2))
            store.save(second)
            assertEquals(second, store.load())
            val extended = Session.start(720, setOf("clock"), Reading(200, 100, 2),
                Source.QUICK_BLOCK, extendedConfirmed = true)
            store.save(extended)
            val recovered = requireNotNull(RoomSessionStore(db).load())
            assertEquals(extended, recovered)
            assertEquals(720 * 60000L - 1000, recovered.remaining(Reading(1200,1100,2)))
        } finally {
            db.close()
        }
    }
}
