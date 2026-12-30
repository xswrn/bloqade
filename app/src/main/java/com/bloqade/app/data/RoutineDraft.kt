package com.bloqade.app.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.first

// Keep preview settings, but only the new armed flag can schedule a block.
data class RoutineDraft(
    val name: String, val start: Int = 19 * 60 + 25, val end: Int = 21 * 60 + 30,
    val days: Int = 31, val suitcase: Int? = null, val lock: Int = 4,
    val enabled: Boolean = false, val armedAt: Long = 0
) {
    val duration get() = Math.floorMod(end - start, 1440)
    val lockMinute get() = Math.floorMod(start - lock * 60, 1440)
    fun includes(day: Int) = days and (1 shl day) != 0

    fun next(now: LocalDateTime): LocalDateTime? {
        if (!enabled || duration == 0) return null
        val today = now.toLocalDate().atStartOfDay().plusMinutes(start.toLong())
        return (0L..7L).asSequence().map { today.plusDays(it) }
            .firstOrNull { it > now && includes(it.dayOfWeek.ordinal) }
    }
}

private val Context.routineStore by preferencesDataStore("routine_drafts")

class RoutinePreferences @Inject constructor(@param:ApplicationContext private val context: Context) {
    suspend fun load(): List<RoutineDraft> {
        val p = context.routineStore.data.first()
        return List(3) { i ->
            val base = RoutineDraft(if (i == 0) "Study hours" else "Routine 0${i + 1}",
                enabled = false)
            fun number(field: String, fallback: Int) = p[intPreferencesKey("${i}_$field")] ?: fallback
            base.copy(name = p[stringPreferencesKey("${i}_name")] ?: base.name,
                start = number("start", base.start), end = number("end", base.end),
                days = number("days", base.days), lock = number("lock", base.lock),
                suitcase = number("slot", -1).takeIf { it in 0..2 },
                armedAt = p[longPreferencesKey("${i}_since")] ?: 0L,
                enabled = p[booleanPreferencesKey("${i}_armed")] ?: base.enabled)
        }
    }

    suspend fun save(drafts: List<RoutineDraft>) {
        context.routineStore.edit { p ->
            drafts.forEachIndexed { i, d ->
                p[stringPreferencesKey("${i}_name")] = d.name
                p[intPreferencesKey("${i}_start")] = d.start
                p[intPreferencesKey("${i}_end")] = d.end
                p[intPreferencesKey("${i}_days")] = d.days
                p[intPreferencesKey("${i}_lock")] = d.lock
                p[intPreferencesKey("${i}_slot")] = d.suitcase ?: -1
                p[longPreferencesKey("${i}_since")] = d.armedAt
                p[booleanPreferencesKey("${i}_armed")] = d.enabled
            }
        }
    }
}
