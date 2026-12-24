package com.bloqade.app.data.local

import com.bloqade.app.domain.Allocation
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.UUID

object TicketPolicy {
    val packs = mapOf(1 to 99, 3 to 249, 10 to 699)
    suspend fun credit(db: SessionDatabase, count: Int): Boolean {
        require(count in packs)
        val wallet = current.value
        return db.tickets().credit(wallet.key, count) == 1
    }
    val development = Allocation("local:development:v1",999,"DEVELOPMENT")
    val current = MutableStateFlow(development)
    fun simulate(n: Int?) {
        require(n==null || n in setOf(0,1,999))
        current.value = if (n==null) development else Allocation("simulation:"+UUID.randomUUID(),n,"DEVELOPMENT")
    }
}
