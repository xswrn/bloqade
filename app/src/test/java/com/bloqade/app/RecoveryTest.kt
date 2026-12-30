package com.bloqade.app

import com.bloqade.app.domain.*
import com.bloqade.app.ui.settings.confirmedWidgets
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class RecoveryTest {
    private val minute = 60_000L
    private val day = LocalDate.of(1970, 1, 1)
    private fun initial() = Session.start(60, emptySet(), Reading(0, 0, 1), Source.QUICK_BLOCK)

    @Test fun rollbackCannotRestoreTimeSpentBeforeCheckpoint() {
        val checkpoint = initial().reconcile(Reading(55*minute, 55*minute, 1))
        assertEquals(4*minute, checkpoint.remaining(Reading(6*minute, minute, 2)))
        assertEquals(0L, checkpoint.remaining(Reading(6*minute, 6*minute, 2)))
    }

    @Test fun correctionKeepsEarlierMinutesAndOneIdentity() {
        val shifted = initial().reconcile(Reading(1450*minute,10*minute,1))
        val event = AnalyticsRecord(shifted.id,0,60*minute,false,shifted.corrections)
        val h = FocusHistory(listOf(event,event), ZoneOffset.UTC)
        assertEquals(10*minute,h.total(day))
        assertEquals(50*minute,h.total(day.plusDays(1)))
        assertEquals(1,h.report(RangeMode.Week, day).sessions)
        assertEquals(0,h.report(RangeMode.Day,day.plusDays(1)).sessions)
        assertEquals(50*minute,h.report(RangeMode.Day,day.plusDays(1)).total)
        assertEquals(1,h.streaks(day.plusDays(1)).current)
    }

    @Test fun repeatedCorrectionsAndTicketStillConserveFocus() {
        val shifted = initial().reconcile(Reading(1450*minute,10*minute,1))
            .reconcile(Reading(25*minute,30*minute,1))
        val event = AnalyticsRecord(shifted.id,0,40*minute,true,shifted.corrections)
        val h = FocusHistory(listOf(event), ZoneOffset.UTC)
        assertEquals(20*minute,h.total(day))
        assertEquals(20*minute,h.total(day.plusDays(1)))
        assertEquals(0,h.streaks(day.plusDays(1)).longest)
    }

    @Test fun pendingAndUnconfirmedWidgetIdsStayOutOfFocus() {
        assertEquals(listOf(5,4,3,2), confirmedWidgets(listOf(5,7,4,4,3,2,1,6),
            intArrayOf(1,2,3,4,5,6,9),6))
        assertEquals(emptyList<Int>(),confirmedWidgets(emptyList(),intArrayOf(1),-1))
    }

    @Test fun paidCreditRequiresPriceAndCurrency() {
        assertThrows(IllegalArgumentException::class.java) { Allocation("a",1,"PAID") }
        assertEquals("2.75",Allocation("a",1,"PAID","2.75","EUR").amount)
    }
}
