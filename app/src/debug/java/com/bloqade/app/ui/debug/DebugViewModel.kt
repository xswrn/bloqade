package com.bloqade.app.ui.debug

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bloqade.app.blocking.engine.SessionEngine
import com.bloqade.app.core.permissions.ProtectionMonitor
import com.bloqade.app.data.*
import com.bloqade.app.domain.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.IOException

import com.bloqade.app.ui.SessionViewModel

@HiltViewModel
class DebugViewModel @Inject constructor(
    engine: SessionEngine, preferences: AllowedPreferences,
    dnd: com.bloqade.app.core.permissions.SessionDnd, monitor: ProtectionMonitor
) : SessionViewModel(engine, preferences, dnd, monitor) {
    fun toggle(pkg: String) {
        if (!canToggle(selection.value.orEmpty(), pkg)) return
        viewModelScope.launch {
            try {
                preferences.toggle(pkg)
            } catch (_: IOException) { message.value = "Selection could not be saved" }
        }
    }

    fun start(minutes: Int) {
        val chosen = selection.value ?: return
        viewModelScope.launch {
            if (engine.start(minutes, chosen)) message.value = ""
        }
    }
}
