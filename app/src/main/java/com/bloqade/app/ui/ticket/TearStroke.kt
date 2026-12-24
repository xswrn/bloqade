package com.bloqade.app.ui.ticket

import kotlin.math.abs

/** Coordinates are fractions of the registered sheet width, y relative to its seam. */
internal class TearStroke {
    var side = TearSide.LEFT
        private set
    var active = false
        private set
    var front = 0f
        private set
    var broken = 0
        private set
    private var start = 0f

    fun grab(x: Float, y: Float, radius: Float): Boolean {
        if (active || abs(y) > radius || minOf(abs(x),abs(1-x)) > radius) return false
        side = if (x < .5f) TearSide.LEFT else TearSide.RIGHT
        start = if (side == TearSide.LEFT) x else 1-x
        front = 0f
        broken = 0
        active = true
        return true
    }

    fun advance(x: Float): Boolean {
        if (!active) return false
        val u = if (side == TearSide.LEFT) x else 1-x
        val travel = (u-start).coerceAtLeast(0f)
        if (travel < .012f) return false
        // Velocity can affect the flight only. Reach the far punch with real travel.
        if (u >= .966f && travel >= .84f) {
            active = false
            front = 1f
            broken = TicketGeometry.COUNT
            return true
        }
        front = maxOf(front, ((u-start)/(.966f-start)).coerceIn(0f,.998f))
        while (broken < TicketGeometry.COUNT &&
            TicketGeometry.punch(broken) <= front * TicketGeometry.WIDTH) broken++
        return false
    }

    fun cancel() { active = false }
}
