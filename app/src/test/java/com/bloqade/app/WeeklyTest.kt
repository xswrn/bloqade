package com.bloqade.app

import com.bloqade.app.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.*

class WeeklyTest {
    private val utc = ZoneOffset.UTC
    private fun ms(value: String) = Instant.parse(value).toEpochMilli()
    private val monday = RoutineDraft("Monday", 19*60, 21*60, days = 1, enabled = true)
    private val sunday = monday.copy(days = 64, start = 23*60, end = 60)
    private val ny = ZoneId.of("America/New_York")
    private val spring = ms("2026-03-08T05:00:00Z")

    @Test fun adjacentRoutinesKeepTheirLocalBoundary() {
        val pair = listOf(sunday.copy(start=90, end=210), sunday.copy(start=210, end=240))
        for ((day, hours) in listOf("2026-03-01" to 2, "2026-03-08" to 1, "2026-11-01" to 3)) {
            val now = LocalDate.parse(day).atStartOfDay(ny).toInstant().toEpochMilli()
            val (a,b) = pair.scheduledWindows(now, ny)
            assertEquals(hours * 3_600_000L, a.end-a.start)
            assertEquals(a.end, b.start)
            assertEquals(LocalTime.of(3,30), Instant.ofEpochMilli(a.end).atZone(ny).toLocalTime())
            assertEquals(b, pair.scheduledWindows(a.end, ny).first())
        }
    }

    @Test fun overnightUsesFirstRepeatedEndAndShiftsMissingEnd() {
        val overnight = sunday.copy(days=32, start=1380, end=90)
        assertEquals(ms("2026-11-01T05:30:00Z"),
            overnight.windows(0, ms("2026-11-01T03:00:00Z"), ny).first().end)
        assertEquals(ms("2026-03-08T07:30:00Z"),
            overnight.copy(end=150).windows(0, spring, ny).first().end)
    }

    @Test fun emptyOrInvertedOccurrenceIsSkippedOnlyThatWeek() {
        for (end in listOf(195,210)) {
            val gap = sunday.copy(start=150, end=end)
            assertEquals(LocalDate.of(2026,3,15),gap.windows(0,spring,ny).first().day)
        }
    }

    @Test fun laterRoutineCutsOffShiftedEndAndEarlierNeverResumes() {
        val pair = listOf(sunday.copy(start=60,end=165), sunday.copy(start=180,end=195))
        assertFalse(pair[0].conflicts(pair[1]))
        val (first,second) = pair.scheduledWindows(spring,ny)
        assertEquals(ms("2026-03-08T07:00:00Z"),first.end)
        assertEquals(first.end,second.start)
        assertTrue(pair.scheduledWindows(second.end,ny).none { it.day == first.day })
    }

    @Test fun lowerSlotWinsEqualStartsEvenAfterItEnds() {
        val pair = listOf(sunday.copy(start=180,end=210), sunday.copy(start=120,end=150))
        // Both start at 03:00. The missing 02:00 start moves forward.
        val day = LocalDate.of(2026,3,8)
        val winner = pair.scheduledWindows(spring,ny).single { it.day == day }
        assertEquals(0,winner.slot)
        assertEquals(180,winner.routine.start)
        assertTrue(pair.scheduledWindows(winner.end,ny).none { it.day == day })
        assertEquals(120,pair.reversed().scheduledWindows(spring,ny).first().routine.start)
    }

    @Test fun freezeBoundaryAndLateEnable() {
        val cutoff = ms("2026-12-21T15:00:00Z")
        fun first(at: Long) = monday.copy(armedAt = at).windows(0, cutoff, utc).first().start
        assertEquals(ms("2026-12-21T19:00:00Z"), first(cutoff - 1))
        assertEquals(ms("2026-12-28T19:00:00Z"), first(cutoff))
        assertEquals(first(cutoff), first(cutoff + 60000))
    }

    @Test fun midnightAcrossWeekAndAdjacentBlocks() {
        val early = monday.copy(start = 59, end = 90)
        assertTrue(sunday.conflicts(early))
        assertTrue(early.conflicts(sunday))
        assertFalse(sunday.conflicts(early.copy(start = 60)))
        assertFalse(sunday.conflicts(early.copy(enabled = false)))
        val now = ms("2026-12-21T00:30:00Z")
        val run = sunday.windows(2, now, utc).first()
        assertEquals(1800000L, run.end - now)
        assertFalse(run.overlaps(now - 1, run.start))
        assertTrue(run.overlaps(now, now + 1))
        assertFalse(run.overlaps(run.end, run.end + 1))
        assertNotEquals(run.key, sunday.windows(2, run.end, utc).first().key)
    }

    @Test fun daylightSavingTransitions() {
        val zone = ZoneId.of("America/New_York")
        val missing = sunday.copy(start=150,end=270).windows(1, spring, zone).first()
        assertEquals(ms("2026-03-08T07:30:00Z"),missing.start)
        assertEquals(ms("2026-03-08T08:30:00Z"),missing.end)
        val repeated = sunday.copy(start=90,end=150)
        val fold = repeated.windows(1, ms("2026-11-01T04:00:00Z"), zone).first()
        assertEquals(ms("2026-11-01T05:30:00Z"), fold.start)
        assertEquals(ms("2026-11-01T07:30:00Z"), fold.end)
        // The second 01:30 is inside the original occurrence, not a new start.
        assertEquals(fold, repeated.windows(1, ms("2026-11-01T06:30:00Z"),zone).first())
        assertNotEquals(fold.key, repeated.windows(1,fold.end,zone).first().key)
    }

    @Test fun rangeAndEligibility() {
        assertEquals(1439, monday.copy(end = monday.start - 1).duration)
        assertEquals(1, monday.copy(end = monday.start + 1).duration)
        assertTrue(monday.copy(end = monday.start).windows(0, 0, utc).isEmpty())
        assertTrue(monday.copy(enabled = false).windows(0, 0, utc).isEmpty())
    }
}
