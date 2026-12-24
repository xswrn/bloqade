package com.bloqade.probe

import android.app.UiAutomation
import android.graphics.Rect
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Only on a dedicated, unlocked English test device. Never dumps a UI hierarchy. */
class RouteTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val args = InstrumentationRegistry.getArguments()
    private val app = "com.bloqade.app"
    private val target = "com.bloqade.probe"
    private val home = "com.google.android.apps.nexuslauncher"
    private val clock = "com.google.android.deskclock"
    private val active = "Focus session active"
    private val idle = "No active session"
    private val ui by lazy {
        requireNotNull(inst.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES))
    }
    private val metrics get() = inst.targetContext.resources.displayMetrics
    private fun now() = SystemClock.elapsedRealtime()
    private fun sleep(ms: Long) = SystemClock.sleep(ms)
    private fun record(line: String) {
        Log.i("BloqRoute", line)
        inst.sendStatus(2, Bundle().apply { putString("stream", "\n$line\n") })
    }

    private fun shell(cmd: String) {
        ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand(cmd)).use { it.readBytes() }
    }

    private fun until(timeout: Long = 10000, condition: () -> Boolean): Boolean {
        val end = now() + timeout
        do {
            if (condition()) return true
            sleep(80)
        } while (now() < end)
        return false
    }

    // Compose virtual descendants aren't reliably searchable via the platform
    // text index. Match only known test controls and don't retain the tree.
    private fun node(label: String, root: AccessibilityNodeInfo? = ui.rootInActiveWindow): AccessibilityNodeInfo? {
        if (root == null || root.isPassword || root.isEditable) return null
        if (root.isVisibleToUser && (root.text?.toString() == label ||
                root.contentDescription?.toString() == label)) return root
        for (i in 0 until root.childCount) {
            node(label, root.getChild(i))?.let { return it }
        }
        return null
    }

    private fun foreground(pkg: String) = ui.rootInActiveWindow?.packageName?.toString() == pkg
    private fun expect(label: String, timeout: Long = 12000) {
        check(until(timeout) { node(label) != null }) { "Expected test control: $label" }
    }

    private fun tap(x: Int, y: Int): Long {
        val start = SystemClock.uptimeMillis()
        val time = now()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val e = MotionEvent.obtain(start, SystemClock.uptimeMillis(), action, x.toFloat(), y.toFloat(), 0)
            e.source = InputDevice.SOURCE_TOUCHSCREEN
            check(ui.injectInputEvent(e, true))
            e.recycle()
        }
        return time
    }

    private fun click(label: String): Long {
        expect(label)
        val rect = Rect()
        requireNotNull(node(label)).getBoundsInScreen(rect)
        return tap(rect.centerX(), rect.centerY())
    }

    private fun openApp() {
        shell("am start -n $app/.ui.debug.DebugActivity")
        check(until(30000) { foreground(app) })
    }

    private fun connected() {
        check(until(20000) { node("Accessibility enabled · connected") != null }) {
            "SETUP service not connected"
        }
        check(until(20000) { node("Protection · READY") != null &&
            node("Accessibility enabled · connected") != null }) { "SETUP protection not READY" }
    }

    private fun start(minutes: Int) {
        expect(idle)
        click("$minutes min")
        sleep(400)
        click("Start test session")
        expect(active)
        record("active ${now()}")
    }

    private fun goHome() {
        shell("input keyevent HOME")
        check(until { foreground(home) }) { "Home missing" }
        sleep(1350)
    }

    private fun launch(route: String): Long {
        val w = metrics.widthPixels
        val h = metrics.heightPixels
        return when (route) {
            "launcher" -> {
                goHome()
                repeat(3) {
                    shell("input swipe ${w/2} ${h*89/100} ${w/2} ${h/9} 180")
                    if (until(2500) { node("A Probe") != null }) {
                        sleep(400)
                        return click("A Probe")
                    }
                }
                error("SETUP drawer icon missing")
            }
            "recents" -> {
                // Select the exposed previous task in Pixel Overview.
                shell("input keyevent APP_SWITCH")
                sleep(1200)
                check(until(4000) { foreground(home) }) { "Overview missing" }
                tap(w / 18, h * 2 / 5)
            }
            "notification" -> {
                ProbeActivity.post(inst.targetContext)
                sleep(500)
                shell("cmd statusbar expand-notifications")
                sleep(900)
                click("Launch probe")
            }
            "link" -> {
                goHome()
                val time = now()
                shell("am start -a android.intent.action.VIEW -d bloqade-probe://open -p $target")
                time
            }
            else -> error("Unknown route")
        }
    }

    private fun returned() = foreground(app) && node(active) != null

    // Match only numeric test markers after this launch. Never read unrelated log tags.
    private fun markers(start: Long): List<List<String>> {
        val fd = ui.executeShellCommand("logcat -d -v raw -s BloqBench:I")
        return ParcelFileDescriptor.AutoCloseInputStream(fd).bufferedReader().useLines { lines ->
            lines.map { it.trim().split(" ") }.filter {
                it.first() in setOf("target", "event", "request", "frame") &&
                    (it.getOrNull(1)?.toLongOrNull() ?: -1) >= start
            }.toList()
        }
    }

    private fun attempt(route: String, index: Int): Boolean {
        record("preparing $route $index")
        val start = launch(route)
        val limit = start + 12000
        var observed = 0L
        var marks = emptyList<List<String>>()
        do {
            if (returned()) {
                observed = now()
                marks = markers(start)
                if (marks.any { it[0] == "frame" } && marks.any { it[0] == "request" }) break
            }
            sleep(120)
        } while (now() < limit)
        if (marks.isEmpty()) marks = markers(start)
        val request = marks.firstOrNull { it[0] == "request" }
        val req = request?.get(1)?.toLong() ?: 0
        val event = request?.get(2) ?: marks.firstOrNull { it[0] == "event" }?.get(1) ?: "0"
        val resumed = marks.firstOrNull { it[0] == "target" }?.get(1) ?: "0"
        val frame = marks.firstOrNull { it[0] == "frame" && it[1].toLong() >= req }?.get(1)?.toLong() ?: 0
        val success = req > 0 && frame in req..limit && observed in req..limit && frame > 0
        val count = marks.count { it[0] == "request" }
        record("ROW,$route,$index,$start,$resumed,$event,$req,$frame,$observed,$count,$success")
        return success
    }

    private fun journey() {
        expect(idle)
        if (node("Allowed apps · 0") != null) {
            click(clock)
            sleep(500)
            expect("Allowed apps · 1")
        }
        start(1)
        check(attempt("launcher", 1))
        if (args.getString("homePreview") == "true") {
            click("Open Active Home")
            expect("Session timer, 00:01 left")
            expect("DND OFF")
            check(foreground(app) && node(active) == null)
            record("homePreview ${now()}")
            shell("input keyevent BACK")
            expect(active)
            connected()
            record("debugRestored ${now()}")
        }
        click("Clock")
        check(until { foreground(clock) })
        sleep(1800)
        check(foreground(clock))
        record("allowed ${now()}")
        goHome()
        record("home ${now()}")
        shell("am start -a android.intent.action.DIAL")
        check(until { foreground("com.google.android.dialer") || foreground("com.android.dialer") })
        sleep(1400)
        check(!foreground(app))
        record("dialer ${now()}")
        shell("am start -a android.settings.ACCESSIBILITY_SETTINGS")
        check(until { foreground("com.android.settings") })
        sleep(1400)
        check(foreground("com.android.settings"))
        record("settings ${now()}")
        openApp()
        expect(active)
        expect(idle, 70000)
        record("expired ${now()}")
        val start = launch("link")
        expect("Probe open")
        sleep(3000)
        check(foreground(target) && markers(start).none { it[0] == "request" })
        record("unrestricted ${now()}")
    }

    // Dedicated Pixel fixture only, 720 x 1600 at 280 dpi. No policy grants here.
    private fun interaction(mode: String) {
        start(1)
        click("Open Active Home")
        expect("Session timer, 00:01 left")
        fun swipe(fromX: Int, fromY: Int, toY: Int) {
            shell("input swipe $fromX $fromY $fromX $toY 450")
            sleep(900)
        }
        if (mode == "expanded") {
            expect("DND OFF")
            swipe(626,210,349)
            expect("Allow Do Not Disturb access?")
            click("Cancel")
            expect("DND OFF")
            tap(39,1277)
            expect("0 tickets, preview only")
        } else if (mode == "utilities") {
            expect("DND OFF")
            swipe(626,210,349)
            expect("DND ON")
            swipe(626,298,163)
            expect("DND OFF")
            swipe(626,210,349)
            expect("DND ON")
            swipe(360,1475,1230)
            expect("Ambient")
            shell("input swipe 610 1498 115 1498 480")
            expect("Upcoming Events")
            shell("input swipe 610 1498 115 1498 480")
            expect("Hotspot")
        } else {
            swipe(659,1008,819)
            expect("WIDGETS")
            swipe(659,895,1200)
            check(node("ALLOWED APPS") == null)
            swipe(659,1008,1200)
            expect("ALLOWED APPS")
            click("Clock")
            check(until { foreground(clock) })
            openApp()
            expect("ALLOWED APPS")
        }
        record("waiting in $mode")
        expect(idle,70000)
        record("expired $mode")
        if (mode == "utilities") check(until {
            inst.targetContext.getSystemService(android.app.NotificationManager::class.java)
                .currentInterruptionFilter == android.app.NotificationManager.INTERRUPTION_FILTER_ALL
        })
    }

    // Isolated BloqadePhase2 fixture only, English, gesture navigation, 720 x 1600.
    private fun quick(mode: String) {
        check(metrics.widthPixels == 720 && metrics.heightPixels == 1600)
        val timer = "Session timer, 00:01 left"
        val recordVideo = args.getString("video") == "true"
        val dir = java.io.File(inst.targetContext.getExternalFilesDir(null), "phase6b").apply { mkdirs() }
        fun screenshot(name: String) {
            sleep(650)
            check(foreground(app))
            val bitmap = requireNotNull(ui.takeScreenshot())
            java.io.File(dir, "$name.png").outputStream().use {
                check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
            }
            bitmap.recycle()
            record("capture $name ${now()}")
        }
        fun enter() {
            shell("am start -n $app/.ui.MainActivity")
            check(until(20000) { foreground(app) })
        }
        fun swipe(x: Int, y: Int, end: Int, ms: Int) {
            shell("input swipe $x $y $end $y $ms")
        }
        fun slide(full: Boolean) {
            swipe(85,1270,if (full) 525 else 285,650)
        }
        fun frames(segment: String) {
            val source = ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand("dumpsys gfxinfo $app"))
            source.bufferedReader().useLines { lines ->
                lines.filter { it.contains("Total frames rendered") || it.startsWith("Janky frames:") ||
                    it.contains("th percentile:") }.take(6).forEach { record("$segment $it") }
            }
        }
        expect(idle)
        if (args.getString("simulateZero")=="true") {
            click("Sim 0")
            expect("Tickets · simulation · 0")
        }
        if (node("Allowed apps · 0") != null) {
            click(clock)
            expect("Allowed apps · 1")
        }
        expect("Allowed apps · 1")
        enter()
        expect("QUICK BLOCK",20000)
        click("30 MIN")
        expect("0 hr 30 min")
        screenshot("default")
        val video = if (recordVideo) ui.executeShellCommand(
            "screenrecord --time-limit 82 --bit-rate 3500000 /sdcard/$mode.mp4") else null
        try {
            sleep(1100)
            if (mode == "redeem") {
                val before = requireNotNull(args.getString("before")).toInt()
                val dir7 = java.io.File(inst.targetContext.getExternalFilesDir(null),"phase7c").apply { mkdirs() }
                fun shot(label:String) {
                    sleep(650)
                    val b=requireNotNull(ui.takeScreenshot())
                    java.io.File(dir7,"$before-$label.png").outputStream().use {
                        check(b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))
                    }
                    b.recycle()
                    record("saved $label")
                }
                val activeTimer="Session timer, 00:30 left"
                if (args.getString("resume")!="true") slide(true)
                expect(activeTimer,20000)
                sleep(1100)
                click(activeTimer)
                val label="$before tickets"
                expect(label)
                shot("balance")
                click(label)
                val paper="Tear ticket, Quick Block, 30 minutes, FREE"
                expect(paper,20000)
                sleep(2100)
                val r=Rect()
                node(paper)!!.getBoundsInScreen(r)
                val seam=r.top+r.width()
                val l=r.left+12
                val h=r.right-12
                shot("ticket")
                if(before==999) {
                    swipe(l,seam,r.centerX(),850)
                    sleep(1600)
                    click("Keep block active")
                    expect(label)
                    sleep(1200)
                    click(label)
                    expect(paper)
                    sleep(2100)
                }
                val startAt=SystemClock.uptimeMillis()
                fun finger(action:Int, f:Float) {
                    val x=l+(h-l)*(if(before%2==1) f else 1-f)
                    val e=MotionEvent.obtain(startAt,SystemClock.uptimeMillis(),action,x,seam.toFloat(),0)
                    e.source=InputDevice.SOURCE_TOUCHSCREEN
                    check(ui.injectInputEvent(e,false))
                    e.recycle()
                }
                finger(0,0f)
                for(i in 1..54) {
                    sleep(35)
                    finger(2,i/54f)
                }
                sleep(260)
                finger(1,1f)
                record("full traversal")
                expect("QUICK BLOCK",20000)
                check(node(activeTimer)==null)
                click("Analytics")
                expect("Used Tickets")
                click("Used Tickets")
                expect("USED TICKETS")
                sleep(1700)
                shot("history")
                check(node("No used tickets yet.")==null)
                shell("input keyevent BACK")
                expect("Used Tickets")
                shell("input keyevent BACK")
                expect("QUICK BLOCK")
                openApp()
                expect("Tickets · development · ${before-1}",15000)
                record("verified balance ${before-1}")
                return
            }
            if (mode == "quickDemo") {
                click("1 HR")
                expect("1 hr 0 min")
                click("3 HRS")
                expect("3 hr 0 min")
                click("Custom")
                expect("Duration wheel")
                sleep(600)
                shell("dumpsys gfxinfo $app reset")
                swipe(280,1455,302,1100)
                sleep(550)
                expect("3 hr 1 min")
                screenshot("precision")
                swipe(100,1455,630,145)
                sleep(140)
                swipe(500,1455,385,750)
                sleep(800)
                record("reversed " + node("Duration wheel")?.stateDescription)
                swipe(110,1455,625,160)
                sleep(1100)
                frames("wheel")
                screenshot("wheel")
                val end = requireNotNull(node("Duration wheel")?.stateDescription)
                check(end.toString().substringBefore(" ").toInt() in 181..720)
                shell("input keyevent BACK")
                expect("Routines")
                click("Custom")
                expect("Duration wheel")
                click("QUICK BLOCK")
                expect("Routines")
                slide(false)
                sleep(1100)
                check(node("EXTENDED BLOCK") == null)
                slide(true)
                expect("EXTENDED BLOCK")
                screenshot("extended")
                click("Cancel")
                expect("QUICK BLOCK")
                click("Custom")
                expect("Duration wheel")
                check(node("Duration wheel")?.stateDescription == end)
                click("30 MIN")
                expect("Routines")
                expect("0 hr 30 min")
                record("cancel preserved $end")
            } else {
                click("Select suitcase")
                expect("SUITCASE")
                expect("None")
                check(node("Use selection") == null)
                screenshot("suitcase")
                click("Essentials")
                expect("QUICK BLOCK")
                click("Custom")
                expect("Duration wheel")
                sleep(500)
                swipe(615,1455,78,250)
                expect("0 hr 1 min")
                screenshot("minute")
                click("QUICK BLOCK")
                expect("Routines")
                slide(false)
                sleep(900)
                expect("QUICK BLOCK")
                shell("dumpsys gfxinfo $app reset")
                slide(true)
                expect(timer)
                record("quick active ${now()}")
                screenshot("active")
                frames("start")
                val launch = launch("link")
                expect(timer)
                check(markers(launch).any { it[0] == "request" })
                record("blocked ${now()}")
                shell("input swipe 659 1008 659 1210 550")
                expect("ALLOWED APPS")
                expect("Clock")
                screenshot("allowed")
                click("Clock")
                check(until { foreground(clock) })
                sleep(1500)
                check(foreground(clock))
                record("allowed ${now()}")
                enter()
                expect(timer)
                record("restored ${now()}")
                if (args.getString("ticket") == "true") {
                    if (node("ALLOWED APPS") != null) {
                        shell("input keyevent BACK")
                        sleep(1000)
                    }
                    click(timer)
                    val ticket = "0 tickets, preview only"
                    expect(ticket)
                    sleep(900)
                    click(ticket)
                    expect("Keep block active")
                    sleep(1300)
                    screenshot("live-zero")
                    click("Keep block active")
                    expect(ticket)
                    check(foreground(app))
                    sleep(600)
                    click(ticket)
                    expect("Keep block active")
                    sleep(1500)
                    check(node("Keep block active") != null)
                    record("ticket open at zero ${now()}")
                }
                expect("QUICK BLOCK",70000)
                check(node("Keep block active") == null)
                screenshot("expired")
                val after = launch("link")
                expect("Probe open")
                sleep(3000)
                check(foreground(target) && markers(after).none { it[0] == "request" })
                record("expired and unrestricted ${now()}")
            }
        } finally {
            if (video != null) ParcelFileDescriptor.AutoCloseInputStream(video).use {
                val result = it.bufferedReader().readText()
                if (result.isNotBlank()) record("screenrecord $result")
            }
        }
    }

    @Test fun run() {
        val mode = args.getString("mode")
        assumeTrue(mode != null)
        openApp()
        connected()
        record("connected ${now()}")
        when (mode) {
            "redeem","quickDemo","quickJourney" -> quick(requireNotNull(mode))
            "expanded","utilities","destinations" -> interaction(requireNotNull(mode))
            "journey" -> journey()
            "start" -> start(args.getString("minutes")!!.toInt())
            "active" -> expect(active)
            "expired" -> {
                expect(idle)
                launch("link")
                expect("Probe open")
                sleep(2500)
                check(foreground(target))
            }
            else -> {
                if (node(active) == null) start(15)
                expect(active)
                var failures = 0
                val count = args.getString("count")?.toInt() ?: 20
                if (mode == "recents") check(attempt("link", 0)) // seed prior task
                for (route in mode!!.split(",")) {
                    for (i in 1..count) {
                        if (!returned()) openApp()
                        expect(active)
                        connected()
                        sleep(500)
                        if (!attempt(route, i)) failures++
                    }
                }
                check(failures == 0) { "$failures failed attempts" }
            }
        }
    }
}
