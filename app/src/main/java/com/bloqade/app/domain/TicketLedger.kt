package com.bloqade.app.domain

import kotlinx.coroutines.flow.Flow

data class Allocation(val key: String, val quantity: Int, val acquisition: String,
                      val amount: String? = null, val currency: String? = null) {
    init {
        require((amount == null) == (currency == null))
        require((acquisition == "PAID") == (amount != null))
        if (amount != null) {
            require(amount.toBigDecimal().signum() >= 0)
            java.util.Currency.getInstance(requireNotNull(currency))
        }
    }
}
data class Receipt(
    val sessionId: String, val redemptionId: String, val account: String,
    val name: String, val source: String, val start: Long, val duration: Long,
    val acquisition: String, val amount: String?, val currency: String?,
    val redeemedAt: Long, val offsetSeconds: Int, val zone: String,
    val reason: String = "TICKET_REDEEMED"
)

val Session.title get() = when (source) {
    Source.QUICK_BLOCK -> "Quick Block"
    Source.ROUTINE -> "Routine"
    Source.TEST -> "Test session"
}

interface TicketLedger {
    val balance: Flow<Int>
    val history: Flow<List<Receipt>>
    suspend fun redeem(session: Session, clock: Clock): Receipt?
}
