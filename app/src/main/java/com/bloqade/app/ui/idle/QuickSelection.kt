package com.bloqade.app.ui.idle

internal enum class Preset(val minutes: Int?, val label: String) {
    HalfHour(30, "30 MIN"), Hour(60, "1 HR"), ThreeHours(180, "3 HRS"), Custom(null, "Custom")
}

internal data class QuickSelection(
    val totalMinutes: Int = 30,
    val custom: Boolean = false,
    val rulerVisible: Boolean = false
) {
    val hours get() = totalMinutes / 60
    val minutes get() = totalMinutes % 60
    fun selected(preset: Preset) = if (custom) preset == Preset.Custom else preset.minutes == totalMinutes
    fun select(preset: Preset) = preset.minutes?.let { QuickSelection(it) }
        ?: copy(custom = !rulerVisible, rulerVisible = !rulerVisible)
    fun dismiss() = copy(rulerVisible = false)
}
