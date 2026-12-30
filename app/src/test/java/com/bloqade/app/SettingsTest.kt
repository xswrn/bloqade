package com.bloqade.app

import com.bloqade.app.core.permissions.focusedMillis
import com.bloqade.app.data.local.FocusInterval
import com.bloqade.app.ui.settings.moved
import java.time.*
import org.junit.Assert.*
import org.junit.Test

class SettingsTest {
    @Test fun splitAtLocalMidnight() {
        val day = LocalDate.of(2026,12,26)
        val zone = ZoneId.of("Asia/Kolkata")
        val midnight = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val rows = listOf(FocusInterval("a",midnight-55000,midnight+20000),
            FocusInterval("b",midnight+30000,midnight+70000))
        assertEquals(55000L,focusedMillis(rows,day.minusDays(1),zone))
        assertEquals(60000L,focusedMillis(rows,day,zone))
        assertEquals(0L,focusedMillis(rows,day.plusDays(1),zone))
    }

    @Test fun daylightSavingDay() {
        val day = LocalDate.of(2026,3,8)
        val zone = ZoneId.of("America/New_York")
        val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
        assertEquals(23*3600000L,focusedMillis(listOf(FocusInterval("a",start,start+86400000)),day,zone))
    }

    @Test fun widgetOrder() {
        val ids = listOf(47,12,5,21)
        assertEquals(listOf(12,5,21,47),ids.moved(0,3))
        assertEquals(ids,ids.moved(0,3).moved(3,0))
        assertEquals(listOf(12,47),ids.take(2).moved(0,3))
    }
}
