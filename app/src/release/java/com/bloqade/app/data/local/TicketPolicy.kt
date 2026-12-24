package com.bloqade.app.data.local

import com.bloqade.app.domain.Allocation
import kotlinx.coroutines.flow.*

object TicketPolicy {
    val packs = emptyMap<Int, Int>()
    suspend fun credit(db: SessionDatabase, count: Int) = false
    val current = MutableStateFlow(Allocation("local:starter:v1",1,"STARTER")).asStateFlow()
}
