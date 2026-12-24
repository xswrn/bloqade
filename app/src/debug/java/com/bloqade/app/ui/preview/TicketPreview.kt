package com.bloqade.app.ui.preview

import com.bloqade.app.ui.ticket.*
import java.math.BigDecimal
import java.time.OffsetDateTime

// Fabricated receipts are available only in the debug design catalogue.
internal fun previewTicket(sample: String): TicketData {
    val stamp = if (sample == "used") OffsetDateTime.parse("2026-12-18T10:42:00+05:30") else null
    val receipt = when (sample) {
        "zero", "ticket0" -> null
        "currency" -> TicketIssue("demo-euro", Acquisition.PAID, BigDecimal("2.75"), "EUR")
        else -> TicketIssue("demo-dollar", Acquisition.PAID, BigDecimal("1.00"), "USD", stamp)
    }
    val name = when (sample) {
        "quickTicket", "zero", "ticket0" -> "Quick Block"
        "routineTicket" -> "Afternoon design and research review"
        else -> "Deep work"
    }
    val minutes = if (sample in setOf("quickTicket","currency")) 90 else 45
    return TicketData(name, minutes * 60_000L, receipt)
}
