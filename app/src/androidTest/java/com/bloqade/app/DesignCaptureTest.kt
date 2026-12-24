package com.bloqade.app

import android.app.UiAutomation
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import com.bloqade.app.ui.preview.DesignPreviewActivity
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Opt-in only on a clean, unlocked emulator. Uses the real display including system bars. */
class DesignCaptureTest {
    @Test fun capture() {
        val args = InstrumentationRegistry.getArguments()
        val batch = args.getString("capture")
        val interactive = batch?.startsWith("phase5") == true
        val focus = interactive || batch in setOf("homeFirst", "standard", "phone360", "phone412", "font150")
        assumeTrue(focus || batch in setOf("first", "full", "compact", "large", "scaled"))
        val inst = InstrumentationRegistry.getInstrumentation()
        val context = inst.targetContext
        val automation = inst.getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES)
        val output = File(requireNotNull(context.getExternalFilesDir(null)), if (interactive) "phase5" else if (focus) "phase4" else "phase3")
        check(output.isDirectory || output.mkdirs())
        val samples = when (batch) {
            "phase5" -> listOf("home","c0","c25","c50","c75","e0","e25","e50","e75","e99","ticket0","ticket1","ticket3","ticket10","widgets","apps0","apps1","apps4","apps8","dock","off")
            "phase5first","phase5compact","phase5large","phase5font" -> listOf("home","e50","dock")
            "full" -> listOf("reference", "light", "numerals", "type", "0111", "0808",
                "1159", "noon", "midnight", "live")
            "first" -> listOf("reference", "type")
            "standard" -> listOf("home", "dock", "off", "liveHome")
            "homeFirst", "phone360", "phone412", "font150" -> listOf("home", "dock")
            else -> listOf("reference")
        }
        var fixed: IntArray? = null
        for (sample in samples) {
            val activity = inst.startActivitySync(
                Intent(context, DesignPreviewActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra("sample", if (sample == "light") "reference" else sample)
                    .putExtra("light", sample == "light")
            )
            try {
                inst.waitForIdleSync()
                SystemClock.sleep(1600)
                inst.waitForIdleSync()
                inst.runOnMainSync { check(activity.hasWindowFocus()) { "Preview is obscured" } }
                val bitmap = requireNotNull(automation.takeScreenshot())
                try {
                    val file = File(output, "$batch-$sample.png")
                    bitmap.saveTo(file)
                    if (batch == "phase5" && sample in listOf("home","e25")) {
                        val mode = if (sample=="home") "collapsed" else "expanded"
                        compare(bitmap,"phase5/active-home-$mode",File(output,"$mode-pair.png"))
                    }
                    if (focus && (sample == "home" || sample == "dock" || sample == "e50")) {
                        // Compare the date, DND and clock pixel-for-pixel. The
                        // retracting shoulder starts above mid-height at the right.
                        val top = (bitmap.height * .08f).toInt()
                        val rows = (bitmap.height * .51f).toInt() - top
                        val pixels = IntArray(bitmap.width * rows)
                        bitmap.getPixels(pixels, 0, bitmap.width, 0, top, bitmap.width, rows)
                        if (sample == "home") {
                            fixed = pixels
                        } else {
                            val home = requireNotNull(fixed)
                            check(home.size == pixels.size)
                            for (i in pixels.indices) {
                                if (pixels[i] == home[i]) continue
                                val x = i % bitmap.width
                                val y = top + i / bitmap.width
                                check(x >= bitmap.width * .82f && y >= bitmap.height * .45f) {
                                    "Fixed artwork changed at ($x, $y)"
                                }
                            }
                        }
                        if (batch == "standard" || batch == "homeFirst") {
                            compare(bitmap, sample, File(output, "$batch-$sample-pair.png"))
                        }
                    }
                    inst.sendStatus(2, android.os.Bundle().apply {
                        putString("stream", "\n${file.name} ${bitmap.width}x${bitmap.height} " +
                            "density=${context.resources.displayMetrics.density} " +
                            "fontScale=${context.resources.configuration.fontScale}\n")
                    })
                } finally {
                    bitmap.recycle()
                }
            } finally {
                inst.runOnMainSync { activity.finish() }
                inst.waitForIdleSync()
            }
        }
    }

    private fun Bitmap.saveTo(file: File) {
        file.outputStream().use { check(compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }

    // Contact sheet only. Preserve both input images. Exclude the physical
    // handset surround on the left and fit both sides at the same height.
    private fun compare(actual: Bitmap, sample: String, file: File) {
        val reference = InstrumentationRegistry.getInstrumentation().context.assets
            .open("$sample.png").use { requireNotNull(BitmapFactory.decodeStream(it)) }
        val viewport = if (sample.startsWith("phase5/")) Rect(0,0,reference.width,reference.height) else Rect(72,39,816,1677)
        val width = actual.height * viewport.width() / viewport.height()
        val sheet = Bitmap.createBitmap(width + 12 + actual.width, actual.height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(sheet)
            canvas.drawColor(0xff404040.toInt())
            canvas.drawBitmap(reference, viewport, Rect(0, 0, width, actual.height),
                Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.drawBitmap(actual, null, Rect(width + 12, 0, sheet.width, sheet.height), null)
            sheet.saveTo(file)
        } finally {
            sheet.recycle()
            reference.recycle()
        }
    }
}
