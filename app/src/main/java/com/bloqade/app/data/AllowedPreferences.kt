package com.bloqade.app.data

import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

private val Context.preferences by preferencesDataStore("test_selection")

data class LauncherApp(val pkg: String, val label: String)

data class Suitcase(val name: String, val packages: Set<String>)
data class Suitcases(val index: Int, val slots: List<Suitcase>) {
    val selected get() = slots[index]
}

class AllowedPreferences @Inject constructor(@param:ApplicationContext private val context: Context) {
    private val active = intPreferencesKey("active_folder")
    private val keys = listOf("allowed", "allowed_2", "allowed_3").map { stringSetPreferencesKey(it) }
    private val names = List(3) { stringPreferencesKey("folder_name_$it") }

    private fun read(p: Preferences) = Suitcases(p[active] ?: 0, keys.mapIndexed { i, key ->
        Suitcase(p[names[i]] ?: if (i == 0) "Essentials" else "Suitcase 0${i + 1}",
            p[key].orEmpty())
    })
    val folders = context.preferences.data.map(::read)
    val selection = folders.map { it.selected.packages }

    internal suspend fun toggle(pkg: String) {
        context.preferences.edit {
            val key = keys[it[active] ?: 0]
            val current = it[key].orEmpty()
            if (pkg in current) it[key] = current - pkg
            else if (current.size < com.bloqade.app.domain.Session.MAX_APPS) it[key] = current + pkg
        }
    }

    suspend fun save(packages: Set<String>) {
        require(packages.size <= com.bloqade.app.domain.Session.MAX_APPS)
        context.preferences.edit { it[keys[it[active] ?: 0]] = packages }
    }

    suspend fun choose(index: Int, content: Suitcase?): Suitcases {
        require(index in keys.indices)
        return read(context.preferences.edit { p ->
            if (content != null) {
                require(content.packages.size <= com.bloqade.app.domain.Session.MAX_APPS)
                p[keys[index]] = content.packages.toSet()
                if (content.name.isBlank()) p.remove(names[index])
                else p[names[index]] = content.name.trim()
            }
            p[active] = index
        })
    }

    suspend fun apps() = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != context.packageName }
            .map { LauncherApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .distinctBy { it.pkg }.sortedBy { it.label.lowercase() }
    }
}
