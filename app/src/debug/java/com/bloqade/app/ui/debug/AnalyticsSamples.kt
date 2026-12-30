package com.bloqade.app.ui.debug

import com.bloqade.app.domain.AnalyticsRecord
import java.time.*

internal fun analyticsSamples(today: LocalDate) = buildList {
    fun session(day: LocalDate,hour: Int,minutes: Int,early: Boolean=false) {
        val start=day.atTime(hour,0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        add(AnalyticsRecord("preview-$start",start,start+minutes*60000L,early))
    }
    for(i in 0..11) session(today.minusDays(19L-i),9,40+i*4)
    listOf(138,186,78,240,150,120,198).forEachIndexed { i,total ->
        val d=today.minusDays(6L-i)
        session(d,8,total/2)
        session(d,15,total-total/2,i==2)
    }
}
