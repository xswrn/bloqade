package com.bloqade.app

import com.bloqade.app.ui.ticket.*
import org.junit.Assert.*
import org.junit.Test

class TearStrokeTest {
    @Test fun rejectWrongStarts() {
        val s=TearStroke()
        assertFalse(s.grab(.5f,0f,.09f))
        assertFalse(s.grab(.99f,.12f,.09f))
    }
    @Test fun requireOppositeEdgeBothWays() {
        for (right in listOf(false,true)) {
            val s=TearStroke()
            fun u(p:Float)=if(right) 1-p else p
            assertTrue(s.grab(u(.02f),0f,.09f))
            assertFalse(s.advance(u(.5f)))
            val n=s.broken
            assertTrue(n in 13..16)
            assertFalse(s.advance(u(.42f)))
            assertEquals(n,s.broken)
            assertFalse(s.advance(u(.96f)))
            assertTrue(s.advance(u(.98f)))
            assertFalse(s.advance(u(1f)))
        }
    }
    @Test fun cancelNeverCompletes() {
        val s=TearStroke()
        s.grab(0f,0f,.09f)
        assertFalse(s.advance(.31f))
        s.cancel()
        assertFalse(s.advance(1f))
        assertTrue(s.grab(1f,0f,.09f))
        assertEquals(0,s.broken)
    }
}
