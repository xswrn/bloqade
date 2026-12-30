package com.bloqade.app

import com.bloqade.app.blocking.policy.awaitDeparture
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class DepartureTest {
    @Test fun eventBeforePauseIsRechecked() = runBlocking {
        var resumed = true
        var waits = 0
        assertTrue(awaitDeparture({ resumed }, { true }) { waits++; resumed = false })
        assertEquals(1, waits)
    }

    @Test fun switchOrExpiryWhileWaitingCancelsReturn() = runBlocking {
        var current = true
        assertFalse(awaitDeparture({ current }, { current }) { current = false })
    }

    @Test fun outgoingEventDoesNotRedirectOverFocus() = runBlocking {
        var waits = 0
        assertFalse(awaitDeparture({ true }, { true }) { waits++ })
        assertTrue(waits in 1..12)
    }

    @Test fun normalSwitchNeedsNoDelay() = runBlocking {
        assertTrue(awaitDeparture({ false }, { true }) { fail("unexpected delay") })
    }
}
