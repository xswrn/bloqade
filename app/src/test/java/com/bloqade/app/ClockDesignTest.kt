package com.bloqade.app

import com.bloqade.app.ui.components.clock.*
import com.bloqade.app.ui.components.date.dateLines
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class ClockDesignTest {
    @Test fun fixedSamples() {
        listOf("01:11 AM", "08:08 AM", "10:42 AM", "11:59 AM", "12:00 PM", "12:00 AM")
            .zip(listOf("01:11", "08:08", "10:42", "11:59", "12:00", "00:00"))
            .forEach { (expected, input) -> assertEquals(expected, clockText(LocalTime.parse(input))) }
    }

    @Test fun minuteBoundaryAndDateRollover() {
        val sunday = LocalDateTime.parse("2023-04-30T23:59:59")
        assertEquals("11:59 PM", clockText(sunday.toLocalTime()))
        val monday = sunday.plusSeconds(1)
        assertEquals("12:00 AM", clockText(monday.toLocalTime()))
        assertEquals("MONDAY\n01\nMAY", dateLines(monday.toLocalDate()))
        assertEquals("12:00 PM", clockText(monday.plusHours(12).toLocalTime()))
    }

    @Test fun everyMinuteFitsFixedCells() {
        val pattern = Regex("(0[1-9]|1[0-2]):[0-5][0-9] [AP]M")
        for (minute in 0L until 1440L) {
            val time = LocalTime.MIDNIGHT.plusMinutes(minute)
            val label = clockText(time)
            assertTrue(pattern.matches(label))
            assertEquals(label, clockText(time.plusSeconds(59)))
        }
    }

    @Test fun bothNumeralSetsStayInsideTheirCells() {
        listOf(hours, minutes).forEachIndexed { index, glyphs ->
            assertEquals(10, glyphs.distinct().size)
            for (shape in glyphs) {
                assertEquals(shape.size, shape.distinct().size)
                assertTrue(shape.all { it.x in 0f..4f && it.y in 0f..(5 + index).toFloat() })
                assertEquals(0f, shape.minOf { it.y })
                assertEquals((5 + index).toFloat(), shape.maxOf { it.y })
            }
        }
    }
}
