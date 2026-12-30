package com.bloqade.app.blocking.policy

import com.bloqade.app.domain.Session
import kotlinx.coroutines.delay

enum class Health { READY, DEGRADED, OFF, TIMER_ONLY }

data class Protection(
    val enabled: Boolean = false,
    val connected: Boolean = false,
    val failed: Boolean = false,
    val verified: Int = 0
) {
    fun health(active: Boolean): Health = when {
        !enabled -> if (active) Health.TIMER_ONLY else Health.OFF
        !connected || failed -> Health.DEGRADED
        else -> Health.READY
    }
}

class BlockingPolicy(private val essentials: Set<String>) {
    fun blocks(session: Session?, pkg: String?): Boolean =
        session != null && !pkg.isNullOrBlank() && pkg !in essentials && pkg !in session.allowed
}

// The window event can arrive before Activity.onPause. Only wait through
// this transition, never redirect from a stale event or while still resumed.
internal suspend fun awaitDeparture(
    resumed: () -> Boolean,
    stillCurrent: () -> Boolean,
    pause: suspend () -> Unit = { delay(32) }
): Boolean {
    repeat(12) {
        if (!stillCurrent()) return false
        if (!resumed()) return true
        pause()
    }
    return stillCurrent() && !resumed()
}

// Called on the service's main dispatcher. Never suspend between a guard and its action.
suspend fun redirect(
    stillBlocked: () -> Boolean,
    launch: () -> Unit,
    pause: suspend () -> Unit = { delay(1100) }
): Boolean {
    repeat(2) {
        if (!stillBlocked()) return false
        launch()
        pause()
    }
    return stillBlocked() // true only if both attempts remain unconfirmed
}
