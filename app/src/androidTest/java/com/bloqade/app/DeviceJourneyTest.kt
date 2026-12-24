package com.bloqade.app

import android.os.SystemClock
import com.bloqade.app.blocking.policy.redirect
import com.bloqade.app.domain.Reading
import com.bloqade.app.domain.Session
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/**
 * Instrumenting the app restarts its process. Keep cross-app journeys in
 * :probe and exercise the actual Android retry delay here without a UI.
 */
class DeviceJourneyTest {
    @Test fun unacknowledgedLaunchCannotRetryAcrossExpiry() = runBlocking {
        fun read() = Reading(System.currentTimeMillis(), SystemClock.elapsedRealtime(), 1)
        val now = read()
        val session = Session.start(1, emptySet(), now.copy(
            elapsed = now.elapsed - 59_500, wall = now.wall - 59_500
        ))
        var launches = 0
        val exhausted = redirect(
            stillBlocked = { session.remaining(read()) > 0L },
            launch = { launches++ }
        )
        assertEquals(0L, session.remaining(read()))
        assertFalse(exhausted)
        assertEquals(1, launches)
    }
}
