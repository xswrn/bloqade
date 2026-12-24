package com.bloqade.app.ui.ticket

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Base64
import com.bloqade.app.R
import java.io.File
import kotlinx.coroutines.*

internal class TearSound(private val context: Context, private val enabled: Boolean = true) {
    private val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    ).build()
    private val sounds = IntArray(5)
    private val streams = IntArray(4)
    private var index = 0
    private var released = false
    private var last = -100L

    suspend fun preload() {
        val ids = intArrayOf(R.raw.fibre0,R.raw.fibre1,R.raw.fibre2,R.raw.fibre3,R.raw.fibre4)
        for ((i,id) in ids.withIndex()) {
            val file = withContext(Dispatchers.IO) {
                val raw = context.resources.openRawResource(id).use { it.readBytes() }
                File(context.cacheDir,"fibre$i.wav").apply {
                    val bytes = Base64.decode(raw,Base64.DEFAULT)
                    if (length()!=bytes.size.toLong()) writeBytes(bytes)
                }
            }
            if (!released) sounds[i] = pool.load(file.path,1)
        }
    }

    fun play(time: Long, count: Int, burst: Int, final: Boolean) {
        if (!enabled || released || (!final && time-last < 23L)) return
        last = time
        val sample = when {
            final -> 4
            burst > 1 -> 2 + count%2
            else -> count%3
        }
        val loud = if (final) .91f else .65f
        streams[index++ % 4] = pool.play(sounds[sample],loud,loud,1,0,.93f+.035f*(count%6))
    }

    fun stop() {
        if (!released) streams.forEach { if (it != 0) pool.stop(it) }
    }
    fun release() { released = true; pool.release() }
}
