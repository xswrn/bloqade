package com.bloqade.app.ui.focus

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.media.*
import android.net.*
import android.net.wifi.WifiManager
import android.provider.CalendarContract
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.*
import kotlinx.coroutines.*

internal class Ambient {
    var sound by mutableIntStateOf(0)
    var playing by mutableStateOf(false)
    var volume by mutableIntStateOf(3)
}

@Composable
internal fun rememberAmbient(): Ambient {
    val audio = remember { Ambient() }
    val context = LocalContext.current
    var track by remember { mutableStateOf<AudioTrack?>(null) }
    SideEffect { track?.setVolume(audio.volume * .12f) }
    LaunchedEffect(audio.playing,audio.sound) {
        if (!audio.playing) return@LaunchedEffect
        val mode = audio.sound
        val rate = 24000
        val samples = withContext(Dispatchers.Default) {
            val random = kotlin.random.Random.Default
            var low = 0.0
            var deep = 0.0
            ShortArray(rate * 12) { i ->
                val white = random.nextDouble(-1.0,1.0)
                low += .17*(white-low)
                deep = .988*deep + .08*white
                val wave = .55 - .36*cos(2*PI*i/(6*rate))
                val signal = when(mode) {
                    0 -> .32*white + low*.48
                    1 -> wave*(low + deep)
                    else -> deep
                }
                val fade = minOf(1.0, i/600.0, (12*rate-1-i)/600.0)
                (signal.coerceIn(-1.0,1.0)*fade*18000).toInt().toShort()
            }
        }
        val manager = context.getSystemService(AudioManager::class.java)
        val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setOnAudioFocusChangeListener { if (it < 0) audio.playing = false }.build()
        try {
            check(manager.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
            val output = AudioTrack.Builder().setTransferMode(AudioTrack.MODE_STATIC)
                .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setBufferSizeInBytes(samples.size*2).build()
            track = output
            check(output.write(samples,0,samples.size) == samples.size)
            output.setLoopPoints(0,samples.size,-1)
            output.setVolume(audio.volume*.12f)
            output.play()
            awaitCancellation()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            audio.playing = false
            android.widget.Toast.makeText(context,"Audio unavailable", android.widget.Toast.LENGTH_SHORT).show()
        } finally {
            track?.release()
            track = null
            manager.abandonAudioFocusRequest(focus)
        }
    }
    return audio
}

@Composable
internal fun RowScope.NextEvents() {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(false) }
    var denied by remember { mutableStateOf(false) }
    LifecycleResumeEffect(context) {
        granted = context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        onPauseOrDispose { }
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        denied = !it
    }
    var visible by remember { mutableStateOf(false) }
    androidx.lifecycle.compose.LifecycleStartEffect(context) {
        visible = true
        onStopOrDispose { visible = false }
    }
    val events by produceState<List<Pair<String,String>>>(emptyList(),granted,visible) {
        if (!granted || !visible) {
            value = emptyList()
            return@produceState
        }
        while (isActive) {
            value = withContext(Dispatchers.IO) {
                val now = System.currentTimeMillis()
                val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
                ContentUris.appendId(uri,now)
                ContentUris.appendId(uri,now + 7*86400000L)
                try {
                    buildList {
                        context.contentResolver.query(uri.build(), arrayOf("title","begin","allDay"),
                            "visible=1 AND begin>=? AND (eventStatus IS NULL OR eventStatus!=2)",arrayOf(now.toString()),"begin ASC")?.use { cursor ->
                            while (size < 20 && cursor.moveToNext()) {
                                val allDay = cursor.getInt(2) == 1
                                val date = Instant.ofEpochMilli(cursor.getLong(1))
                                    .atZone(if (allDay) ZoneOffset.UTC else ZoneId.systemDefault())
                                add((cursor.getString(0) ?: "Event") to date.format(DateTimeFormatter.ofPattern(
                                    if (allDay) "EEE · 'All day'" else "EEE HH:mm")))
                            }
                        }
                    }
                } catch (_: Exception) { listOf("Calendar unavailable" to "") }
            }
            delay(60000)
        }
    }
    var index by remember { mutableIntStateOf(0) }
    val event = events.getOrNull(index) ?: events.firstOrNull()
    DockIcon(2,true)
    Column(Modifier.weight(1f).clickable {
        if (granted) index = (index+1) % maxOf(1,events.size)
        else if (denied) context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")))
        else request.launch(Manifest.permission.READ_CALENDAR)
    }.padding(horizontal=14.dp,vertical=6.dp)) {
        DockLabel("Next events",true)
        DockLabel(if (!granted) "Allow calendar access" else event?.first ?: "No events this week",large=true)
    }
    if (granted && event != null) DockLabel(event.second)
}

@Composable
internal fun quickStates(): List<Boolean> {
    val context = LocalContext.current
    var states by remember { mutableStateOf(listOf(false, false, false, false)) }
    androidx.lifecycle.compose.LifecycleStartEffect(context) {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val wifi = context.applicationContext.getSystemService(WifiManager::class.java)
        val changes = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
        val network = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                changes.trySend(Unit)
            }
            override fun onLost(network: Network) { changes.trySend(Unit) }
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) { changes.trySend(Unit) }
        }
        val job = CoroutineScope(Dispatchers.Main.immediate).launch {
            for (event in changes) states = withContext(Dispatchers.IO) {
                listOf(cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true,
                    wifi?.isWifiEnabled == true,
                    Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON,0)==1,false)
            }
        }
        val registered = runCatching { cm.registerDefaultNetworkCallback(network) }.isSuccess
        androidx.core.content.ContextCompat.registerReceiver(context, receiver,
            IntentFilter(WifiManager.WIFI_STATE_CHANGED_ACTION).apply { addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED) },
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
        changes.trySend(Unit)
        onStopOrDispose {
            job.cancel()
            changes.close()
            if (registered) cm.unregisterNetworkCallback(network)
            context.unregisterReceiver(receiver)
        }
    }
    return states
}

internal fun Context.control(index: Int) {
    val intent = when(index) {
        0 -> Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        1 -> Intent(Settings.Panel.ACTION_WIFI)
        2 -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
        else -> Intent("android.settings.TETHER_SETTINGS")
    }
    runCatching { startActivity(intent) }.onFailure {
        runCatching { startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }.onFailure {
            android.widget.Toast.makeText(this,"Open Network settings", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}
