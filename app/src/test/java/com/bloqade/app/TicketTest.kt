package com.bloqade.app

import com.bloqade.app.ui.ticket.*
import java.math.BigDecimal
import java.time.OffsetDateTime
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class TicketTest {
    private val paid = TicketIssue("historical", Acquisition.PAID, BigDecimal("1.00"), "USD")
    private val session = TicketData("Quick Block",45 * 60_000L)

    @Test fun historicalPriceAndCurrency() {
        assertEquals("$1",paid.cost(Locale.US))
        val euro = paid.copy(id="second",originalAmount=BigDecimal("2.75"),currencyCode="EUR")
        assertEquals("€2.75", euro.cost(Locale.US))
        assertEquals("$1", paid.cost(Locale.US))
        assertThrows(IllegalArgumentException::class.java) { paid.copy(originalAmount=null) }
    }

    @Test fun statesAndOriginalDuration() {
        assertEquals(PaperState.EMPTY, session.state)
        val original = session.copy(issue=paid)
        assertEquals(PaperState.UNUSED,original.state)
        val receipt = paid.copy(redeemedAt=OffsetDateTime.parse("2026-12-18T10:42:00+05:30"))
        val used = original.copy(issue=receipt)
        assertEquals(PaperState.USED, used.state)
        assertEquals("18 DEC 2026   10:42 AM",receipt.stamp())
        assertEquals("45 minutes",used.duration)
        assertEquals(original.duration,used.duration)
        assertNull(paid.redeemedAt)
    }

    @Test fun remainingUsesLiveMilliseconds() {
        assertEquals("00:00:01", remainingText(1L))
        assertEquals("00:00:00", remainingText(0))
        assertEquals("12:00:00", remainingText(720L*60000))
    }

    @Test fun sameHolesFromEitherDirection() {
        with(TicketGeometry) {
            for (i in 0 until COUNT) {
                assertEquals(punch(i),punch(COUNT-1-i,TearSide.RIGHT),.001f)
                assertTrue(punch(i) > EDGE+HOLE)
                assertTrue(punch(i) < WIDTH-EDGE-HOLE)
            }
        }
    }
}
