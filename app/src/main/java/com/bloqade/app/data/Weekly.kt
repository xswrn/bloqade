package com.bloqade.app.data

import java.time.*

data class Window(val slot: Int, val routine: RoutineDraft, val day: LocalDate, val start: Long, val end: Long) {
    val key = "weekly/$slot/$day/${routine.start}"
    val freeze = start - routine.lock * 3_600_000L
    fun overlaps(from: Long, until: Long) = start < until && end > from
}

private fun RoutineDraft.occurrences(slot: Int, today: LocalDate, zone: ZoneId): List<Window> {
    if (!enabled || duration == 0 || days == 0) return emptyList()
    // Include the following week in case a clock gap eliminates the next occurrence.
    return (-2L..15L).mapNotNull { offset ->
        val day = today.plusDays(offset)
        if (!includes(day.dayOfWeek.ordinal)) return@mapNotNull null
        // Resolve both local endpoints independently. atZone moves gaps forward
        // and uses the first occurrence of a repeated local time.
        val localStart = day.atStartOfDay().plusMinutes(start.toLong())
        val startMs = localStart.atZone(zone).toInstant().toEpochMilli()
        val endMs = localStart.plusMinutes(duration.toLong()).atZone(zone).toInstant().toEpochMilli()
        Window(slot, this, day, startMs, endMs).takeIf { it.freeze > armedAt && endMs > startMs }
    }
}

private fun List<Window>.resolveWindows(now: Long): List<Window> {
    val ordered = sortedWith(compareBy<Window> { it.start }.thenBy { it.slot }).distinctBy { it.start }
    // Resolve before filtering past or already-run windows. Otherwise a shorter
    // later block could finish and make the superseded block eligible again.
    return ordered.mapIndexedNotNull { i, window ->
        val end = minOf(window.end, ordered.getOrNull(i + 1)?.start ?: Long.MAX_VALUE)
        if (end <= now) null else window.copy(end = end)
    }
}

fun List<RoutineDraft>.scheduledWindows(now: Long, zone: ZoneId = ZoneId.systemDefault()): List<Window> {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    return flatMapIndexed { slot, draft -> draft.occurrences(slot, today, zone) }.resolveWindows(now)
}

fun RoutineDraft.windows(slot: Int, now: Long, zone: ZoneId = ZoneId.systemDefault()): List<Window> =
    occurrences(slot, Instant.ofEpochMilli(now).atZone(zone).toLocalDate(), zone).resolveWindows(now)

fun RoutineDraft.conflicts(other: RoutineDraft): Boolean {
    if (!enabled || !other.enabled) return false
    return (0..6).any { i ->
        includes(i) && (-1..1).any { delta ->
            val offset = delta * 1440 + other.start - start
            other.includes(Math.floorMod(i + delta, 7)) && offset < duration && offset + other.duration > 0
        }
    }
}
