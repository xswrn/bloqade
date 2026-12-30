package com.bloqade.app

import com.bloqade.app.domain.*
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class AnalyticsTest {
    private val zone=ZoneOffset.UTC
    private val date=LocalDate.of(2027,1,1)
    private fun row(day: Long,minute: Int,length: Int,early: Boolean=false): AnalyticsRecord {
        val start=date.plusDays(day).atStartOfDay(zone).toInstant().toEpochMilli()+minute*60000L
        return AnalyticsRecord("$start",start,start+length*60000L,early)
    }

    @Test fun remindersUseNaturalMinutesRegardlessOfDailyGoalOrPriorStreak() {
        assertEquals(15, FocusHistory(emptyList(),zone).streakMinutesLeft(date))
        val ticket = row(0,100,120,true)
        val short = row(0,0,10)
        assertEquals(15,FocusHistory(listOf(ticket),zone).streakMinutesLeft(date))
        assertEquals(5,FocusHistory(listOf(short,short,ticket),zone).streakMinutesLeft(date))
        val complete = FocusHistory(listOf(short,row(0,20,5)),zone)
        assertEquals(0,complete.streakMinutesLeft(date))
        assertEquals(1,complete.streaks(date).current)
    }

    @Test fun reminderUsesLocalMidnightAndDoesNotRoundUpEarnedTime() {
        val split = row(-1,1425,30)
        val history = FocusHistory(listOf(split.copy(finished=split.finished-1)),zone)
        assertEquals(0,history.streakMinutesLeft(date.minusDays(1)))
        assertEquals(1,history.streakMinutesLeft(date))
        assertEquals(15,history.streakMinutesLeft(date.plusDays(1)))
        assertEquals(0,FocusHistory(listOf(split),zone).streakMinutesLeft(date))
    }

    @Test fun streakGraceAndReset() {
        val h=FocusHistory(listOf(row(-2,60,10),row(-2,80,5),row(-1,0,15),
            row(0,100,14),row(0,200,30,true)),zone)
        assertEquals(2,h.streaks(date).current)
        assertEquals(0,h.streaks(date.plusDays(1)).current)
        assertEquals(2,h.streaks(date.plusDays(1)).longest)
        val r=h.report(RangeMode.Day,date)
        assertEquals(44*60000L,r.total)
        assertEquals(50,r.percent)
    }

    @Test fun splitWithoutDuplicate() {
        val record=row(-1,1420,35)
        val history=FocusHistory(listOf(record,record),zone)
        val before=history.report(RangeMode.Month,date.minusDays(1))
        val after=history.report(RangeMode.Month,date)
        assertEquals(1,before.sessions)
        assertEquals(0,after.sessions)
        assertEquals(20*60000L,before.total)
        assertEquals(15*60000L,after.total)
        assertEquals(1,after.active)
        assertEquals(2,history.streaks(date).current)
        assertEquals(1,history.report(RangeMode.Week,date).sessions)
    }

    @Test fun emptyAndMissedDay() {
        val history=FocusHistory(emptyList(),zone)
        assertEquals(0,history.streaks(date).longest)
        assertEquals(0,history.report(RangeMode.Day,date).percent)
        val s=FocusHistory(listOf(row(-3,0,30),row(-2,0,25),row(-1,0,120,true),row(0,0,15)),zone).streaks(date)
        assertEquals(1,s.current)
        assertEquals(2,s.longest)
        assertFalse(s.connected(date.minusDays(2)))
    }

    @Test fun dstDaysAndLeapMonth() {
        val ny=ZoneId.of("America/New_York")
        val d=LocalDate.of(2026,11,1)
        val t=d.atStartOfDay(ny).toInstant().toEpochMilli()
        val history=FocusHistory(listOf(AnalyticsRecord("x",t,t+25*3600000L,false)),ny)
        assertEquals(25,history.report(RangeMode.Day,d).values.size)
        assertEquals(25*3600000L,history.report(RangeMode.Day,d).total)
        assertEquals(23,history.report(RangeMode.Day,LocalDate.of(2026,3,8)).values.size)
        assertEquals(29,history.report(RangeMode.Month,LocalDate.of(2024,2,3)).values.size)
    }
}
