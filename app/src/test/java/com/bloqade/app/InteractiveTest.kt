package com.bloqade.app

import com.bloqade.app.ui.focus.*
import com.bloqade.app.core.permissions.shouldRelease
import org.junit.Assert.*
import org.junit.Test

class InteractiveTest {
    @Test fun ceilMinute() {
        assertEquals("00:00",timeLeft(0))
        assertEquals("00:01",timeLeft(1))
        assertEquals("00:01",timeLeft(60000))
        assertEquals("00:02",timeLeft(60001))
        assertEquals("01:45",timeLeft(6300000))
    }
    @Test fun bounds() {
        assertEquals(.25f,completion(75,100))
        assertEquals(0f,completion(101,100))
        assertEquals(1f,completion(-1,100))
        assertEquals(.125f,completion(175,200))
    }
    @Test fun magneticStops() {
        assertEquals(0,detent(0,.12f,20f,-1,1))
        assertEquals(1,detent(0,.25f,4f,-1,1))
        assertEquals(-1,detent(0,-.65f,0f,-1,1))
        assertEquals(0,detent(1,.4f,0f,0,1))
    }
    @Test fun singleStepEvenOnLongDrags() {
        assertEquals(0, adjacentStop(-1, 4f, -1, 1))
        assertEquals(0, adjacentStop(1, -4f, -1, 1))
        assertEquals(0, adjacentStop(0, .54f, -1, 1))
        assertEquals(-1, adjacentStop(0, -.55f, -1, 1))
        assertEquals(1, adjacentStop(1, 2f, 0, 1))
    }
    @Test fun contributionLifetime() {
        assertFalse(shouldRelease(null,"a",true))
        assertFalse(shouldRelease("a","a",false))
        assertTrue(shouldRelease("a",null,false))
        assertTrue(shouldRelease("a","b",false))
        assertTrue(shouldRelease("a","a",true))
    }
}
