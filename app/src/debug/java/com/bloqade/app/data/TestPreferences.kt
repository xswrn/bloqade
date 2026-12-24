package com.bloqade.app.data

// Preserve the existing debug selection store and the nine-app limit for new choices.
internal fun canToggle(selection: Set<String>, pkg: String) =
    pkg in selection || selection.size < com.bloqade.app.domain.Session.MAX_APPS
