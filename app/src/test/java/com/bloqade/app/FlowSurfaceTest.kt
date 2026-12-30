package com.bloqade.app

import com.bloqade.app.ui.focus.*
import org.junit.Assert.*
import org.junit.Test

class FlowSurfaceTest {
    @Test fun bothEdgesRespondIndependently() {
        val left = Shoulder(700f,800f,30f,25f)
        val right = Shoulder(500f,740f,80f,60f)
        assertEquals(0f,left.inset(0f,600f))
        assertEquals(60f,right.inset(0f,600f))
        assertEquals(25f,left.inset(710f,760f))
        assertEquals(60f,right.inset(710f,760f))
        assertEquals(30f,right.inset(780f))
        assertEquals(30f,right.inset(460f))
        assertEquals(0f,right.inset(820f))
        for (y in 400..840) assertTrue(kotlin.math.abs(right.inset(y.toFloat())-right.inset(y+1f))<1.2f)
    }

    @Test fun limitsAndDefaults() {
        for (width in listOf(270f,360f,560f)) {
            val axis = widgetAxis(120f,72f,300f,4,width/4,16f,width,true)
            assertEquals(88f,axis.clamp(0f))
            assertEquals(minOf(width,316f),axis.initial)
            assertEquals(axis.max,axis.clamp(2000f))
            val fixed = widgetAxis(140f,60f,320f,2,width/4,12f,width,false)
            assertFalse(fixed.resizable)
            assertEquals(152f,fixed.initial)
        }
    }
}
