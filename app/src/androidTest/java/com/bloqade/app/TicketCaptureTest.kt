package com.bloqade.app

import android.app.UiAutomation
import android.content.Intent
import android.graphics.*
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry
import com.bloqade.app.ui.preview.DesignPreviewActivity
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Opt-in only on the dedicated English fixture. Uses real Android frame captures. */
class TicketCaptureTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ui by lazy { inst.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES) }
    private val batch = InstrumentationRegistry.getArguments().getString("tickets")
    private val dir by lazy { File(inst.targetContext.getExternalFilesDir(null), "phase7a").apply { mkdirs() } }

    private fun save(image: Bitmap, name: String) {
        File(dir, "$batch-$name.png").outputStream().use {
            check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }

    private fun waitFor(label: String): AccessibilityNodeInfo {
        fun find(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
            if (node == null) return null
            if (node.isVisibleToUser && (node.text?.toString() == label ||
                    node.contentDescription?.toString()?.startsWith(label) == true)) return node
            for (i in 0 until node.childCount) find(node.getChild(i))?.let { return it }
            return null
        }
        val limit = SystemClock.uptimeMillis()+15000L
        do {
            find(ui.rootInActiveWindow)?.let { return it }
            SystemClock.sleep(100)
        } while (SystemClock.uptimeMillis()<limit)
        error("Missing ticket control $label")
    }

    private fun shell(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand(command))
            .bufferedReader().use { it.readText() }

    private fun tap(label: String) {
        val rect = Rect()
        waitFor(label).getBoundsInScreen(rect)
        shell("input tap ${rect.centerX()} ${rect.centerY()}")
    }

    private fun preview(sample: String, block: (DesignPreviewActivity) -> Unit) {
        val screen = inst.startActivitySync(Intent(inst.targetContext, DesignPreviewActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("sample",sample))
        try {
            block(screen as DesignPreviewActivity)
        } finally {
            inst.runOnMainSync { screen.finish() }
            inst.waitForIdleSync()
        }
    }

    private fun paperBounds(b: Bitmap, used: Boolean): Rect {
        fun bright(x: Int, y: Int) = Color.red(b.getPixel(x,y)) > 135
        val mid = b.height * 44/100
        val left = (0 until b.width).first { bright(it,mid) }
        val right = (b.width-1 downTo 0).first { bright(it,mid) }
        val top = (b.height/12 until mid).first { bright(b.width/2,it) }
        val w = right-left+1
        check(w > b.width*.65)
        return Rect(left,top,right+1,top+(w*if (used) 1.02f else 1.54f).toInt())
    }

    private fun compare(image: Bitmap, sample: String) {
        val ref = inst.context.assets.open("$sample.png").use { requireNotNull(BitmapFactory.decodeStream(it)) }
        val used = sample == "used"
        val actual = paperBounds(image,used)
        val referenceWidth = if (used) 1046 else 836
        val k = actual.width().toFloat()/referenceWidth
        val w = (ref.width*k).toInt()
        val h = (ref.height*k).toInt()
        val pair = Bitmap.createBitmap(2*w+8,h,Bitmap.Config.ARGB_8888)
        Canvas(pair).apply {
            drawColor(Color.BLACK)
            drawBitmap(ref,null,Rect(0,0,w,h),Paint(Paint.FILTER_BITMAP_FLAG))
            drawRect(w.toFloat(),0f,w+8f,h.toFloat(),Paint().apply { color = Color.DKGRAY })
            clipRect(w+8,0,2*w+8,h)
            drawBitmap(image, w+8f+(w-image.width)/2f, (if (used) 93 else 69)*k-actual.top, null)
        }
        save(pair,"$sample-pair")
        pair.recycle()
        ref.recycle()
        if (used) return
        val u = actual.width()/1000f
        fun detail(name: String, x: Int, y: Int, width: Int, height: Int) {
            val part = Bitmap.createBitmap(image,actual.left+(x*u).toInt(),actual.top+(y*u).toInt(),
                (width*u).toInt(),(height*u).toInt())
            val enlarged = Bitmap.createScaledBitmap(part,part.width*3,part.height*3,true)
            save(enlarged,name)
            enlarged.recycle()
            part.recycle()
        }
        detail("perforation",0,942,515,116)
        detail("texture",180,18,480,131)
        detail("brand",741,187,220,212)
    }

    @Test fun capture() {
        assumeTrue(batch in setOf("first","standard","compact","large","video"))
        if (batch == "video") {
            preview("ticket1") {
                val control = "1 tickets, preview only"
                waitFor(control)
                SystemClock.sleep(1800)
                shell("dumpsys gfxinfo com.bloqade.app reset")
                val video = ui.executeShellCommand("screenrecord --time-limit 13 --bit-rate 5500000 /sdcard/ticket.mp4")
                try {
                    SystemClock.sleep(1400)
                    tap(control)
                    waitFor("End the block?")
                    SystemClock.sleep(4200)
                    tap("Keep block active")
                    waitFor(control)
                    SystemClock.sleep(1000)
                    val report = shell("dumpsys gfxinfo com.bloqade.app").lines().filter {
                        it.contains("Total frames rendered") || it.startsWith("Janky frames:") || it.contains("th percentile:")
                    }.take(6)
                    inst.sendStatus(2,android.os.Bundle().apply { putString("stream",report.joinToString("\n")) })
                } finally {
                    ParcelFileDescriptor.AutoCloseInputStream(video).use { it.readBytes() }
                }
                tap(control)
                waitFor("Keep block active")
                SystemClock.sleep(1100)
                inst.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                waitFor(control)
            }
            return
        }
        val samples = if (batch == "standard") listOf("unused","used","zero","routineTicket","quickTicket","currency")
            else listOf("unused","used","zero")
        samples.forEach { sample ->
            preview(sample) {
                waitFor(when(sample) {
                    "used" -> "Block ended early"
                    "zero" -> "No tickets left"
                    else -> "End the block?"
                })
                if (sample != "used") waitFor("Keep block active")
                SystemClock.sleep(if (sample in setOf("used","zero")) 1600 else 3300)
                inst.waitForIdleSync()
                val bitmap = requireNotNull(ui.takeScreenshot())
                save(bitmap,sample)
                if (sample in setOf("unused","used")) compare(bitmap,sample)
                bitmap.recycle()
            }
        }
    }

    @Test fun tearReview() {
        assumeTrue(batch=="tear" || batch=="measure")
        val movie=batch=="tear"
        val folder=File(inst.targetContext.getExternalFilesDir(null),"phase7b").apply { mkdirs() }
        val metrics=java.util.concurrent.ConcurrentLinkedQueue<Pair<String,Long>>()
        val phase=java.util.concurrent.atomic.AtomicReference("")
        val listener=android.view.Window.OnFrameMetricsAvailableListener { _,info,_ ->
            val label=phase.get()
            if(label.isNotEmpty()) metrics.add(label to info.getMetric(android.view.FrameMetrics.TOTAL_DURATION))
        }
        fun watch(a: DesignPreviewActivity) {
            a.window.addOnFrameMetricsAvailableListener(listener,android.os.Handler(android.os.Looper.getMainLooper()))
        }
        fun bounds(s:String)=Rect().also { waitFor(s).getBoundsInScreen(it) }
        fun rest(ms:Long)=SystemClock.sleep(ms)
        if(!movie) preview("ticket1") { a ->
            watch(a)
            repeat(8) {
                val label="1 tickets, preview only"
                waitFor(label)
                rest(900)
                phase.set("open")
                tap(label)
                waitFor("End the block?")
                rest(850)
                phase.set("")
                tap("Keep block active")
            }
            a.window.removeOnFrameMetricsAvailableListener(listener)
        }
        preview("tear") { a ->
            val box=bounds("Tear one simulated ticket")
            val y=box.top+box.width()*1.005f
            fun drag(kind:String,duration:Long,right:Boolean=false,partial:Boolean=false,pause:Boolean=false) {
                val start=SystemClock.uptimeMillis()
                fun event(action:Int,p:Float) {
                    val x=box.left+box.width()*(if(right) 1f-p else p)
                    val e=android.view.MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,x,y+p*45f,0)
                    e.source=android.view.InputDevice.SOURCE_TOUCHSCREEN
                    try { check(ui.injectInputEvent(e,false)) } finally { e.recycle() }
                }
                phase.set(kind)
                event(0,.018f)
                val n=(duration/18).toInt()
                for(i in 1..n) {
                    rest(18)
                    event(2,.018f+(if(partial) .61f else .972f)*i/n)
                    if(pause && i==n/2) rest(1200)
                }
                rest(60)
                event(1,if(partial) .628f else .99f)
                phase.set(if(partial) "restore" else "fall")
                rest(680)
                phase.set(if(partial) "" else "stamp")
                rest(660)
                phase.set("")
                if(!partial) rest(1400)
            }
            if(movie) for(i in 0..4) {
                tap("${i*25}%")
                rest(1100)
                File(folder,"tear-${i*25}.png").outputStream().use {
                    check(ui.takeScreenshot()!!.compress(Bitmap.CompressFormat.PNG,100,it))
                }
            }
            tap("Reset preview")
            rest(700)
            watch(a)
            val video=if(movie) ui.executeShellCommand("screenrecord --time-limit 32 --bit-rate 6000000 /sdcard/tear.mp4") else null
            try {
                rest(1300)
                repeat(if(movie) 1 else 6) {
                    drag("slow",1800,partial=true,pause=movie)
                    drag("slow",2200)
                    tap("Reset preview")
                    rest(600)
                    drag("slow",2150,right=true)
                    tap("Reset preview")
                    rest(600)
                    drag("fast",410)
                    tap("Reset preview")
                    rest(550)
                }
            } finally {
                a.window.removeOnFrameMetricsAvailableListener(listener)
                if(video!=null) ParcelFileDescriptor.AutoCloseInputStream(video).use { it.readBytes() }
            }
        }
        metrics.groupBy({it.first},{it.second}).forEach { (label,times) ->
            val v=times.sorted()
            fun pct(p:Int)=v[((v.size*p+99)/100)-1]/1000000.0
            val line="STAGE $label ${v.size} ${pct(50)} ${pct(95)} ${v.count{it>16666667L}}\n"
            inst.sendStatus(2,android.os.Bundle().apply { putString("stream",line) })
        }
    }
}
