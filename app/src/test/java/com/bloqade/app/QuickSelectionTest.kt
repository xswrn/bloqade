package com.bloqade.app

import com.bloqade.app.ui.idle.*
import org.junit.Assert.*
import org.junit.Test

class QuickSelectionTest {
    @Test fun initialDuration() {
        val s = QuickSelection()
        assertEquals(30, s.totalMinutes)
        assertTrue(s.selected(Preset.HalfHour))
        assertFalse(s.rulerVisible)
    }

    @Test fun splitDurationAndSelectExactlyOne() {
        for (p in Preset.entries) {
            val s = QuickSelection().select(p)
            assertEquals(listOf(p), Preset.entries.filter(s::selected))
            assertEquals(p.minutes ?: 30, s.hours * 60 + s.minutes)
            assertTrue(s.minutes in 0..59)
        }
    }

    @Test fun secondCustomTapClosesRulerWithoutResettingDuration() {
        for (minutes in listOf(1, 30, 60, 73, 180, 720)) {
            val open = QuickSelection().select(Preset.Custom).copy(totalMinutes = minutes)
            val closed = open.select(Preset.Custom)
            assertFalse(closed.rulerVisible)
            assertFalse(closed.selected(Preset.Custom))
            assertEquals(minutes, closed.totalMinutes)
            assertEquals(open, closed.select(Preset.Custom))
        }
    }

    @Test fun dismissPreservesCustomUntilExplicitSelection() {
        for (p in Preset.entries.filter { it.minutes != null }) {
            val before = QuickSelection().select(p)
            val custom = before.select(Preset.Custom)
            assertTrue(custom.rulerVisible)
            val closed = custom.dismiss()
            assertTrue(closed.selected(Preset.Custom))
            assertFalse(closed.rulerVisible)
            assertEquals(before.totalMinutes, closed.totalMinutes)
            assertEquals(custom, closed.select(Preset.Custom))
            assertEquals(before, closed.select(p))
        }
    }
}
