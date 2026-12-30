package com.bloqade.app.domain

import java.util.Collections
import java.util.UUID
import kotlin.math.abs

data class Reading(val wall: Long, val elapsed: Long, val boot: Int?)
fun interface Clock { fun now(): Reading }

interface SessionStore {
    val ledger: TicketLedger? get() = null
    suspend fun load(): Session?
    suspend fun save(session: Session)
}

enum class Status { ACTIVE, EXPIRED, REDEEMED }
enum class Source { TEST, QUICK_BLOCK, ROUTINE }

data class Session(
    val id: String,
    val source: Source,
    val start: Long,
    val duration: Long,
    val end: Long,
    val anchor: Reading,
    val allowed: Set<String>,
    val status: Status = Status.ACTIVE,
    // Each clock correction records elapsed focus and the wall clock from that point on.
    val corrections: String = ""
) {
    private val bound get() = (end - anchor.wall).coerceIn(0L, duration)

    fun remaining(now: Reading): Long {
        if (status != Status.ACTIVE) return 0
        if (now.boot != anchor.boot || now.elapsed < anchor.elapsed) {
            // A previous-boot session must predate this boot's uptime.
            return minOf(end - now.wall, bound - now.elapsed).coerceAtLeast(0)
        }
        return (bound - (now.elapsed - anchor.elapsed)).coerceAtLeast(0)
    }

    fun reconcile(now: Reading): Session {
        val left = remaining(now)
        return when {
            left == 0L -> copy(status = Status.EXPIRED)
            abs(end - now.wall - left) >= 5_000 -> {
                val offset = duration - left
                val point = "$offset:${now.wall}"
                val previous = corrections.substringAfterLast(';').substringBefore(':').toLongOrNull()
                val changes = when {
                    previous == offset -> corrections.substringBeforeLast(';', "").let {
                        if (it.isEmpty()) point else "$it;$point"
                    }
                    corrections.isEmpty() -> point
                    else -> "$corrections;$point"
                }
                copy(anchor = now, end = now.wall + left, corrections = changes)
            }
            now.boot != anchor.boot || now.elapsed < anchor.elapsed ||
                now.elapsed - anchor.elapsed >= CHECKPOINT_MS ->
                copy(anchor = now.copy(wall = end - left))
            else -> this
        }
    }

    companion object {
        const val CHECKPOINT_MS = 60_000L
        const val STANDARD_MAX = 180
        const val QUICK_MAX = 720
        const val MAX_APPS = 9

        fun start(minutes: Int, packages: Set<String>, now: Reading,
                  source: Source = Source.TEST, extendedConfirmed: Boolean = false): Session {
            require(source != Source.ROUTINE)
            val quick = source == Source.QUICK_BLOCK
            require(minutes in 1..if (quick && extendedConfirmed) QUICK_MAX else STANDARD_MAX)
            require(!quick || packages.size <= MAX_APPS)
            val duration = minutes * 60_000L
            return Session(UUID.randomUUID().toString(), source, now.wall, duration,
                now.wall + duration, now, snapshot(packages))
        }

        fun snapshot(packages: Collection<String>): Set<String> =
            Collections.unmodifiableSet(LinkedHashSet(packages))
    }
}

fun displaySeconds(ms: Long): Long =
    if (ms <= 0) 0 else maxOf(1, (ms + 500) / 1000)
