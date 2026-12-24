package com.bloqade.app.ui.ticket

import java.math.BigDecimal
import java.text.NumberFormat
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale

enum class Acquisition { PAID, STARTER, DEVELOPMENT }
enum class PaperState { UNUSED, USED, EMPTY }

// Capture the amount at acquisition. No catalogue, balance or purchase operation here.
data class TicketIssue(
    val id: String,
    val acquisition: Acquisition,
    val originalAmount: BigDecimal?,
    val currencyCode: String?,
    val redeemedAt: OffsetDateTime? = null
) {
    init {
        require(id.isNotBlank())
        require((originalAmount == null) == (currencyCode == null))
        require(acquisition != Acquisition.PAID || originalAmount != null)
        require(originalAmount == null || originalAmount.signum() >= 0)
        if (currencyCode != null) Currency.getInstance(currencyCode)
    }

    fun cost(locale: Locale): String {
        val paid = originalAmount ?: return "FREE"
        return NumberFormat.getCurrencyInstance(locale).apply {
            currency = Currency.getInstance(requireNotNull(currencyCode))
            maximumFractionDigits = maxOf(currency.defaultFractionDigits, paid.stripTrailingZeros().scale(), 0)
            minimumFractionDigits = if (paid.stripTrailingZeros().scale() <= 0) 0 else maximumFractionDigits
        }.format(paid)
    }

    fun stamp(): String = requireNotNull(redeemedAt)
        .format(DateTimeFormatter.ofPattern("dd MMM uuuu   hh:mm a", Locale.US)).uppercase(Locale.US)
}

data class TicketData(
    val sessionName: String,
    val plannedMs: Long,
    val issue: TicketIssue? = null
) {
    init { require(sessionName.isNotBlank() && plannedMs > 0) }
    val state get() = when {
        issue == null -> PaperState.EMPTY
        issue.redeemedAt != null -> PaperState.USED
        else -> PaperState.UNUSED
    }
    val duration get() = (plannedMs / 60_000).let { if (it == 1L) "1 minute" else "$it minutes" }
}

internal fun remainingText(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0L) + 999) / 1000
    return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
}

internal fun com.bloqade.app.domain.Receipt.asPaper() = TicketData(name,duration,
    TicketIssue(redemptionId,Acquisition.valueOf(acquisition),amount?.toBigDecimal(),currency,
        java.time.Instant.ofEpochMilli(redeemedAt).atOffset(java.time.ZoneOffset.ofTotalSeconds(offsetSeconds))))
