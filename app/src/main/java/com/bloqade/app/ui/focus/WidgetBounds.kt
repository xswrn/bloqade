package com.bloqade.app.ui.focus

import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import kotlin.math.*

internal data class WidgetAxis(val min: Float,val max: Float,val initial: Float) {
    val resizable get() = max-min >= 1f
    fun clamp(value: Float) = value.coerceIn(min,max)
}

// Provider dimensions arrive in pixels, target cells use launcher units.
// Android subtracts its host padding in updateAppWidgetSize.
internal fun widgetAxis(minimum: Float, resizeMin: Float, resizeMax: Float,
                        cells: Int, cell: Float, padding: Float, limit: Float,
                        resize: Boolean): WidgetAxis {
    val natural = maxOf(48f,minimum+padding)
    val target = if (cells > 0) max(natural,cells*cell) else natural
    if (!resize) return WidgetAxis(natural,natural,natural)
    val low = if (resizeMin > 0) min(natural,max(48f,resizeMin+padding)) else natural
    val high = max(low,min(limit,if (resizeMax >= minimum && resizeMax > 0) resizeMax+padding else limit))
    return WidgetAxis(low,high,target.coerceIn(low,high))
}

internal fun AppWidgetProviderInfo.bounds(horizontal: Boolean, density: Float, padding: Int,
                                         available: Float, cell: Float): WidgetAxis {
    val modern = Build.VERSION.SDK_INT >= 31
    val mask = if (horizontal) AppWidgetProviderInfo.RESIZE_HORIZONTAL else AppWidgetProviderInfo.RESIZE_VERTICAL
    return widgetAxis(
        (if (horizontal) minWidth else minHeight)/density,
        (if (horizontal) minResizeWidth else minResizeHeight)/density,
        (if (!modern) 0 else if (horizontal) maxResizeWidth else maxResizeHeight)/density,
        if (!modern) 0 else if (horizontal) targetCellWidth else targetCellHeight,
        cell,padding/density,available,resizeMode and mask != 0)
}
