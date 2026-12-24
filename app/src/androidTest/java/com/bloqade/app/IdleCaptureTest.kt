package com.bloqade.app

import android.app.UiAutomation
import android.content.Intent
import android.graphics.*
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry
import com.bloqade.app.ui.preview.DesignPreviewActivity
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Opt-in on an empty test AVD. Capture actual taps and the native status/navigation bars. */
class IdleCaptureTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val ui by lazy { inst.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES) }
    private val batch = InstrumentationRegistry.getArguments().getString("idle")
    private val dir by lazy { File(inst.targetContext.getExternalFilesDir(null), "phase6a").apply { mkdirs() } }

    private fun find(label: String, node: AccessibilityNodeInfo? = ui.rootInActiveWindow): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.isVisibleToUser && (node.contentDescription?.toString() == label ||
                node.text?.toString() == label)) return node
        for (index in 0 until node.childCount) find(label, node.getChild(index))?.let { return it }
        return null
    }

    private fun expect(label: String): AccessibilityNodeInfo {
        val end = SystemClock.uptimeMillis() + 6000
        do {
            find(label)?.let { return it }
            SystemClock.sleep(100)
        } while (SystemClock.uptimeMillis() < end)
        error("Missing $label")
    }

    private fun tap(label: String) {
        val rect = Rect()
        expect(label).getBoundsInScreen(rect)
        val time = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(time, SystemClock.uptimeMillis(), action,
                rect.exactCenterX(), rect.exactCenterY(), 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            check(ui.injectInputEvent(event, true))
            event.recycle()
        }
        inst.waitForIdleSync()
        SystemClock.sleep(650)
    }

    private fun save(image: Bitmap, name: String) {
        File(dir, "$batch-$name.png").outputStream().use {
            check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }

    private fun pair(actual: Bitmap, name: String) {
        val source = inst.context.assets.open("quick-block.png").use { requireNotNull(BitmapFactory.decodeStream(it)) }
        val w = source.width * actual.height / source.height
        val sheet = Bitmap.createBitmap(w + actual.width + 10, actual.height, Bitmap.Config.ARGB_8888)
        Canvas(sheet).apply {
            drawColor(Color.DKGRAY)
            drawBitmap(source, null, Rect(0,0,w,actual.height), Paint(Paint.FILTER_BITMAP_FLAG))
            drawBitmap(actual, w+10f, 0f, null)
        }
        save(sheet, "$name-comparison")
        source.recycle()
        sheet.recycle()
    }

    @Test fun idleJourney() {
        assumeTrue(batch in setOf("initial","standard","compact","large","font150"))
        val context = inst.targetContext
        val screen = inst.startActivitySync(Intent(context, DesignPreviewActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("sample","quick"))
        fun capture(name: String): IntArray {
            inst.waitForIdleSync()
            SystemClock.sleep(600)
            inst.runOnMainSync { check(screen.hasWindowFocus()) { "Preview obscured" } }
            val image = requireNotNull(ui.takeScreenshot())
            save(image, name)
            if (batch in setOf("initial","standard") && name in setOf("hour","wheel")) pair(image,name)
            val w = image.width
            val top = image.height * 7 / 100
            val h = image.height * 78 / 100
            val data = if (name in setOf("wheel","dismissed")) IntArray(w*h).also {
                image.getPixels(it, 0, w, 0, top, w, h)
            } else IntArray(0)
            image.recycle()
            return data
        }
        try {
            expect("0 hr 30 min")
            capture("default")
            tap("1 HR")
            expect("1 hr 0 min")
            capture("hour")
            tap("Custom")
            expect("Duration wheel")
            expect("1 hr 0 min")
            val upper = capture("wheel")
            inst.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            expect("Routines")
            check(upper.contentEquals(capture("dismissed"))) { "Artwork moved on Back" }
            tap("Custom")
            expect("Duration wheel")
            tap("QUICK BLOCK")
            expect("Routines")
            expect("1 hr 0 min")
            tap("3 HRS")
            expect("3 hr 0 min")
            capture("three-hours")
            tap("Custom")
            expect("3 hr 0 min")
            expect("Duration wheel")
            tap("30 MIN")
            expect("0 hr 30 min")
            expect("Routines")
            if (batch == "standard" || batch == "font150") {
                for ((label, name) in listOf("Routines" to "routines", "Suitcases + Tickets" to "suitcases",
                    "Analytics" to "analytics", "Settings" to "settings")) {
                    tap(label)
                    expect(label.uppercase())
                    capture(name)
                }
                tap("Quick Block")
                expect("0 hr 30 min")
            }
        } finally {
            inst.runOnMainSync { screen.finish() }
        }
    }
}
