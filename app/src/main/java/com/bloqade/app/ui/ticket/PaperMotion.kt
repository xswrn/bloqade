package com.bloqade.app.ui.ticket

import android.graphics.Paint
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.bloqade.app.ui.focus.*
import kotlinx.coroutines.*
import java.time.OffsetDateTime
import kotlin.math.*

internal class PaperMotion(
    val scope: CoroutineScope, val sound: TearSound, val buzz: (Int)->Unit,
    val complete: suspend ()->TicketData?
) {
    var pending by mutableStateOf(false)
    val locked get() = pending || receipt != null
    val stroke = TearStroke()
    var front by mutableFloatStateOf(0f)
    var pull by mutableFloatStateOf(0f)
    var flight by mutableFloatStateOf(0f)
    var stamp by mutableFloatStateOf(0f)
    var exit by mutableFloatStateOf(0f)
    var receipt by mutableStateOf<TicketData?>(null)
    var speed = 0f
    var job: Job? = null
    var last = 0L
    var at = 0f
    var lastTick = -100L
    var enabled = true
    fun reset(position: Float = 0f) {
        job?.cancel()
        sound.stop()
        stroke.cancel()
        receipt = null
        front = position
        flight = 0f
        stamp = 0f
        pull = 0f
        exit = 0f
    }
    fun grab(x: Float,y: Float,r:Float,t:Long):Boolean {
        if (!enabled || locked || !stroke.grab(x,y,r)) return false
        reset()
        stroke.grab(x,y,r)
        at=x
        last=t
        speed=0f
        lastTick=t
        buzz(tick)
        return true
    }

    fun move(x:Float,y:Float,t:Long) {
        if (!stroke.active) return
        val count = stroke.broken
        val done = stroke.advance(x)
        if (t>last && x!=at) speed = (abs(x-at)*1000/(t-last)).coerceAtMost(4f)
        last=t
        at=x
        pull=(y*3).coerceIn(-1f,1f)
        val p = stroke.front
        front = if(done) 1f else p - .004f*sin(p*60f*PI.toFloat())
        if (done) {
            submit(t, count)
        } else if (stroke.broken > count) {
            sound.play(t,stroke.broken,stroke.broken-count,false)
            if(t-lastTick >= 48) { buzz(tick); lastTick=t }
        }
    }

    fun redeemAccessibly() {
        if (!enabled || locked || stroke.active) return
        reset(1f)
        submit(SystemClock.uptimeMillis(), 0)
    }

    private fun submit(t: Long, count: Int) {
        pending = true
        scope.launch(start=CoroutineStart.UNDISPATCHED) {
            try {
                val confirmed = complete()
                if (confirmed == null) restore()
                else {
                    sound.play(t,count,0,true)
                    buzz(if (android.os.Build.VERSION.SDK_INT>=30) HapticFeedbackConstants.CONFIRM else click)
                    receipt = confirmed
                }
            } finally { pending = false }
        }
    }

    fun restore() {
        stroke.cancel()
        sound.stop()
        job?.cancel()
        job=scope.launch {
            animate(front,0f,animationSpec=spring(.94f,130f)) { v,_ -> front=v.coerceAtLeast(0f) }
        }
    }
    suspend fun finish() {
        animate(0f,1f,animationSpec=tween(660,easing=LinearEasing)) { v,_ -> flight=v }
        animate(0f,1f,animationSpec=spring(.79f,235f)) { v,_ -> stamp=v }
        delay(620)
        animate(0f,1f,animationSpec=tween(360)) { v,_ -> exit=v }
    }
}

private fun Modifier.grabPaper(m:PaperMotion) = pointerInput(m) {
    awaitEachGesture {
        val first = awaitFirstDown()
        val w=size.width.toFloat()
        val seam=w*1.005f
        if(!m.grab(first.position.x/w,(first.position.y-seam)/w,28.dp.toPx()/w,first.uptimeMillis)) return@awaitEachGesture
        first.consume()
        try {
            while(m.stroke.active) {
                val e=awaitPointerEvent()
                val p=e.changes.singleOrNull() ?: break
                if(p.id!=first.id || p.isConsumed || !p.pressed) break
                m.move(p.position.x/w,(p.position.y-seam)/w,p.uptimeMillis)
                p.consume()
            }
        } finally { if (m.stroke.active) m.restore() }
    }
}


internal class RedemptionAction(val submit: suspend ()->TicketData?, val finished: ()->Unit)
internal val LocalRedemption = staticCompositionLocalOf<RedemptionAction?> { null }

@Composable
internal fun rememberMotion(action: RedemptionAction): PaperMotion {
    val context=LocalContext.current
    val audible = com.bloqade.app.ui.settings.LocalFeedback.current?.sound != false
    val sound=remember(audible) { TearSound(context.applicationContext, audible) }
    val buzz=feedback(true)
    val scope=rememberCoroutineScope()
    val latest by rememberUpdatedState(action)
    val m=remember { PaperMotion(scope,sound,buzz) { latest.submit() } }
    val owner=LocalLifecycleOwner.current
    DisposableEffect(owner,m) {
        val observer=LifecycleEventObserver { _,event ->
            if(event==Lifecycle.Event.ON_PAUSE) { m.enabled=false; sound.stop(); if (!m.locked) m.reset() }
            if(event==Lifecycle.Event.ON_RESUME) m.enabled=true
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); m.reset() }
    }
    DisposableEffect(sound) { onDispose { sound.release() } }
    LaunchedEffect(sound) {
        try { sound.preload() } catch (_: java.io.IOException) { /* silent fallback */ }
    }


    return m
}

@Composable
internal fun MovingPaper(stock:TicketStock,data:TicketData,modifier:Modifier,m:PaperMotion,
    label:String,lift:State<Float>,finished:()->Unit) {
    val paper by produceState<PrintedSheet?>(null,data) {
        value=withContext(Dispatchers.Default) { PrintedSheet(stock,data) }
    }
    var used by remember { mutableStateOf<PrintedSheet?>(null) }
    LaunchedEffect(m.receipt) {
        val receipt=m.receipt
        used=null
        if(receipt!=null) coroutineScope {
            launch {
                used=withContext(Dispatchers.Default) { PrintedSheet(stock,receipt) }
            }
            m.finish()
            finished()
        }
    }

    val mesh=remember { StubMesh() }
    val paint=remember { Paint(Paint.FILTER_BITMAP_FLAG) }
    val art=paper
    if (art == null || (lift.value>0 && m.front==0f && !m.locked)) {
        TicketPaper(stock,data,0,0,lift,modifier.grabPaper(m))
    } else Canvas(modifier.semantics { contentDescription=label }.grabPaper(m)) {
        val c=drawContext.canvas.nativeCanvas
        c.save()
        c.scale(size.width/1000,size.width/1000)
        val f=m.flight
        val recoil=sin(f*10)*exp(-5*f)*26
        c.save()
        c.translate(0f,-recoil-1900*m.exit)
        val receipt=used.takeIf { m.stamp>0f }
        c.drawBitmap((receipt?:art).top,0f,0f,paint)
        if(m.front>0f) {
            val p=stock
            paint.color=0xffedd9bc.toInt()
            paint.style=Paint.Style.STROKE
            paint.strokeWidth=1.4f
            c.save()
            val edge=m.front*1000
            if(m.stroke.side==TearSide.LEFT) c.clipRect(0f,990f,edge,1020f)
            else c.clipRect(1000-edge,990f,1000f,1020f)
            c.drawPath(p.fray,paint)
            c.restore()
            paint.style=Paint.Style.FILL
        }
        receipt?.stamp?.let {
            val s=1.36f-.36f*m.stamp
            c.scale(s,s,500f,901f)
            paint.alpha=(m.stamp*330).toInt().coerceIn(0,255)
            c.drawBitmap(it,0f,830f,paint)
            paint.alpha=255
        }
        c.restore()
        if(m.front==0f) c.drawBitmap(art.stub!!,0f,1002f,paint)
        else mesh.draw(c,art.stub!!,m.front,m.stroke.side,m.pull,f,m.speed)
        c.restore()
}
}
