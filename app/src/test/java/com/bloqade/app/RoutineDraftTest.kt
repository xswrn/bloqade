package com.bloqade.app

import com.bloqade.app.data.RoutineDraft
import java.time.LocalDateTime
import org.junit.Assert.*
import org.junit.Test

class RoutineDraftTest {
    private val monday = LocalDateTime.of(2026, 12, 21, 19, 25)
    private val draft = RoutineDraft("Study", enabled = true)

    @Test fun studyHours() {
        assertEquals(125, draft.duration)
        assertEquals(15 * 60 + 25, draft.lockMinute)
        assertNull(draft.suitcase)
        assertEquals(monday, draft.next(monday.minusMinutes(1)))
        assertEquals(monday.plusDays(1), draft.next(monday))
    }

    @Test fun nextWeekAndOvernight() {
        val night = draft.copy(days = 1, start = 23 * 60, end = 30)
        assertEquals(90, night.duration)
        assertEquals(monday.plusWeeks(1).withHour(23).withMinute(0),
            night.next(monday.plusHours(4)))
        assertEquals(21 * 60, draft.copy(start = 60).lockMinute)
    }

    @Test fun inactiveDraftsHaveNoNextTime() {
        assertNull(draft.copy(enabled = false).next(monday))
        assertNull(draft.copy(days = 0).next(monday))
        assertNull(draft.copy(end = draft.start).next(monday))
    }
}
