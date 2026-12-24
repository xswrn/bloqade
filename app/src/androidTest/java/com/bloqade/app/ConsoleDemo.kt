package com.bloqade.app

import android.app.UiAutomation
import android.content.Intent
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.test.platform.app.InstrumentationRegistry
import com.bloqade.app.ui.preview.DesignPreviewActivity
import org.junit.Assume.assumeTrue
import org.junit.Test

class ConsoleDemo {
    @Test fun record() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("demo")=="yes")
        val inst = InstrumentationRegistry.getInstrumentation()
        val ui = inst.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
        val context = inst.targetContext
        val activity = inst.startActivitySync(Intent(context,DesignPreviewActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("sample","home"))
        fun sleep(ms: Long) = SystemClock.sleep(ms)
        fun drag(x: Int,y: Int,x2: Int=x,y2: Int=y, pause: Long=750, reverse: Boolean=false) {
            val down = SystemClock.uptimeMillis()
            fun event(action: Int,f: Float) {
                val e = MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,x+(x2-x)*f,y+(y2-y)*f,0)
                e.source = InputDevice.SOURCE_TOUCHSCREEN
                ui.injectInputEvent(e,false)
                e.recycle()
            }
            event(MotionEvent.ACTION_DOWN,0f)
            if (x!=x2 || y!=y2) {
                for (i in 1..26) { sleep(18); event(MotionEvent.ACTION_MOVE,i/26f) }
                if (reverse) for (i in 25 downTo 0) { sleep(18); event(MotionEvent.ACTION_MOVE,i/26f) }
            }
            event(MotionEvent.ACTION_UP,if(reverse) 0f else 1f)
            sleep(pause)
        }
        sleep(2000)
        check(activity.hasWindowFocus())
        fun read(fd: ParcelFileDescriptor) = ParcelFileDescriptor.AutoCloseInputStream(fd)
            .bufferedReader().use { it.readText() }
        read(ui.executeShellCommand("dumpsys gfxinfo com.bloqade.app reset"))
        val video = ui.executeShellCommand("screenrecord --time-limit 32 --bit-rate 5000000 /sdcard/bloqade-demo.mp4")
        try {
            sleep(1900)
            drag(40,1358)
            drag(475,1358)
            drag(350,980)
            drag(40,1358,pause=155)
            drag(350,980)
            drag(724,1072,724,900)
            drag(529,711,134,711)
            drag(724,948,724,1262)
            drag(724,1195,724,1010)
            drag(724,1072,724,985,reverse=true)
            drag(683,356,683,250)
            drag(683,300,683,398)
            drag(40,1358)
            drag(393,1590,393,1310)
            drag(673,1584,95,1584)
            drag(393,1540,393,1652)
            drag(393,1590,393,1450,reverse=true)
            drag(40,1358)
            drag(350,980)
            val stats = read(ui.executeShellCommand("dumpsys gfxinfo com.bloqade.app"))
            inst.sendStatus(2,android.os.Bundle().apply {
                putString("stream",stats.lines().filter { "frames" in it || "percentile" in it }
                    .take(10).joinToString("\n"))
            })
            val log = read(video)
            inst.sendStatus(2,android.os.Bundle().apply { putString("stream",log.take(300)) })
        } finally { inst.runOnMainSync { activity.finish() } }
    }
}
