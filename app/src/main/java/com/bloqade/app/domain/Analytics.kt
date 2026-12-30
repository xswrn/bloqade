package com.bloqade.app.domain

import java.time.*
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

data class AnalyticsRecord(val id: String, val started: Long, val finished: Long, val early: Boolean,
                           val corrections: String = "") {
    // Offsets are monotonic focus time. Wall timestamps can move in either direction.
    fun segments(): List<Pair<Long, Long>> = buildList {
        val total = (finished - started).coerceAtLeast(0)
        var offset = 0L
        var wall = started
        if (corrections.isNotEmpty()) for (entry in corrections.split(';')) {
            val next = entry.substringBefore(':').toLongOrNull() ?: continue
            val corrected = entry.substringAfter(':').toLongOrNull() ?: continue
            if (next !in offset..total) continue
            if (next > offset) add(wall to wall + (next - offset))
            offset = next
            wall = corrected
        }
        if (offset < total) add(wall to wall + (total - offset))
    }
}

enum class RangeMode { Day, Week, Month;
    fun first(date: LocalDate) = when(this) {
        Day -> date
        Week -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        Month -> date.withDayOfMonth(1)
    }

    fun move(date: LocalDate, step: Long) = when(this) {
        Day -> date.plusDays(step)
        Week -> date.plusWeeks(step)
        Month -> date.plusMonths(step)
    }
}

data class Streaks(val days: Set<LocalDate>, val current: Int, val longest: Int, val last: LocalDate) {
    fun connected(day: LocalDate) = day <= last && day > last.minusDays(current.toLong())
}

data class Report(val first: LocalDate, val values: List<Long>, val sessions: Int, val completed: Int,
                  val active: Int) {
    val total = values.sum()
    val percent = if (sessions == 0) 0 else (100.0 * completed / sessions).roundToInt()
}

private const val STREAK_TARGET_MS = 15 * 60_000L

private class DailyFocus {
    var total = 0L
    var natural = 0L
    var count = 0
    var completed = 0
}

class FocusHistory(records: List<AnalyticsRecord>, private val zone: ZoneId) {
    private val days = mutableMapOf<LocalDate,DailyFocus>()
    private val byDate = mutableMapOf<LocalDate, MutableList<Pair<Long, Long>>>()
    private fun midnight(day: LocalDate) = day.atStartOfDay(zone).toInstant().toEpochMilli()

    init {
        for (row in records.distinctBy { it.id }) {
            if (row.finished < row.started) continue
            val origin = days.getOrPut(Instant.ofEpochMilli(row.started).atZone(zone).toLocalDate(), ::DailyFocus)
            origin.count++
            if (!row.early) origin.completed++
            for ((begin, finish) in row.segments()) {
                var start = begin
                while (start < finish) {
                    val date = Instant.ofEpochMilli(start).atZone(zone).toLocalDate()
                    val d = days.getOrPut(date, ::DailyFocus)
                    val end = minOf(midnight(date.plusDays(1)), finish)
                    byDate.getOrPut(date) { mutableListOf() }.add(start to end)
                    d.total += end - start
                    if (!row.early) d.natural += end - start
                    start = end
                }
            }
        }
    }

    private val qualifying = days.filterValues { it.natural >= STREAK_TARGET_MS }.keys.toSortedSet()
    fun total(day: LocalDate) = days[day]?.total ?: 0L

    fun streakMinutesLeft(day: LocalDate): Int {
        val remaining = (STREAK_TARGET_MS - (days[day]?.natural ?: 0L)).coerceAtLeast(0L)
        return ((remaining + 59_999L) / 60_000L).toInt()
    }

    fun streaks(today: LocalDate): Streaks {
        val dates = qualifying.headSet(today.plusDays(1))
        var longest = 0
        var run = 0
        var previous: LocalDate? = null
        for (d in dates) {
            run = if (previous?.plusDays(1) == d) run+1 else 1
            longest = maxOf(run,longest)
            previous = d
        }
        val last = previous ?: today
        return Streaks(dates,if (last < today.minusDays(1)) 0 else run,longest,last)
    }

    fun report(mode: RangeMode, date: LocalDate): Report {
        val first = mode.first(date)
        val end = mode.move(first,1)
        val span = List((end.toEpochDay()-first.toEpochDay()).toInt()) { days[first.plusDays(it.toLong())] }
        val values = if (mode != RangeMode.Day) span.map { it?.total ?: 0L } else {
            // Real elapsed hour bins also cover 23/25-hour local days.
            val from = midnight(first)
            val until = midnight(end)
            val bins = LongArray(((until-from+3599999L)/3600000L).toInt().coerceAtLeast(1))
            for ((begin, stop) in byDate[first].orEmpty()) {
                var at = begin
                while (at < stop) {
                    val i = ((at-from)/3600000L).toInt()
                    val next = minOf(stop,from+(i+1)*3600000L)
                    bins[i] += next-at
                    at = next
                }
            }
            bins.toList()
        }
        return Report(first,values,span.sumOf { it?.count ?: 0 },span.sumOf { it?.completed ?: 0 },
            span.count { (it?.total ?: 0L) > 0 })
    }
}
