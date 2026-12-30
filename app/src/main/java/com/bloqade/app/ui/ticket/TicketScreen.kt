package com.bloqade.app.ui.ticket

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.*
import com.bloqade.app.ui.focus.*
import com.bloqade.app.ui.theme.bloqadeColors
import kotlinx.coroutines.delay

internal object TicketMotion {
    val open = spring<Float>(.87f,126f)
    val close = spring<Float>(.97f,260f)
    val lift = spring<Float>(.94f,118f)
    val release = spring<Float>(.85f,165f)
}

@Composable
internal fun TicketScreen(
    paper: TicketStock, data: TicketData, leftMs: Long, finishMs: Long,
    x: Dp, y: Dp, diameter: Dp, progress: Animatable<Float, AnimationVector1D>,
    open: Boolean, close: () -> Unit, closed: () -> Unit, buzz: (Int) -> Unit
) {
    val lift = remember { Animatable(0f) }
    val latestClosed by rememberUpdatedState(closed)
    LaunchedEffect(open) {
        if (open) {
            progress.animateTo(1f,TicketMotion.open)
            if (data.state == PaperState.UNUSED && ValueAnimator.areAnimatorsEnabled() &&
                coroutineContext[MotionDurationScale]?.scaleFactor != 0f) {
                delay(330)
                lift.animateTo(1f,TicketMotion.lift)
                lift.animateTo(0f,TicketMotion.release)
            }
        } else {
            lift.snapTo(0f)
            progress.animateTo(0f,TicketMotion.close)
            latestClosed()
        }
    }
    val action=LocalRedemption.current
    val motion=if (action!=null && data.state==PaperState.UNUSED) rememberMotion(action) else null
    BackHandler { if (motion?.locked!=true) { motion?.reset(); close() } }
    val accent = bloqadeColors.accent
    BoxWithConstraints(Modifier.fillMaxSize().semantics { paneTitle = "Blocking session" }) {
        Box(Modifier.matchParentSize().graphicsLayer { alpha = (progress.value*1.65f).coerceIn(0f,1f) }
            .background(Color.Black).pointerInput(Unit) { detectTapGestures { } })
        val safe = WindowInsets.safeDrawing.asPaddingValues()
        val left = safe.calculateLeftPadding(LayoutDirection.Ltr)
        val right = safe.calculateRightPadding(LayoutDirection.Ltr)
        val top = safe.calculateTopPadding()
        val available = maxHeight - top - safe.calculateBottomPadding()
        val ratio = if (data.state == PaperState.UNUSED) 1.54f else 1.02f
        val keep = data.state != PaperState.USED
        val width = minOf((maxWidth-left-right)*.855f, 450.dp,
            (available - 24.dp - (if (keep) 48.dp else 0.dp)) / (ratio + if (keep) .055f else 0f))
            .coerceAtLeast(1.dp)
        val height = width*ratio
        val control = maxOf(48.dp,width*.144f)
        val gap = width*.052f
        val origin = top + (available - height - if (keep) control+gap else 0.dp) / 2
        val inset = left + (maxWidth-left-right-width)/2
        val dx = x - inset - width/2
        val dy = y - origin - height/2
        val small = diameter*.64f / width
        val sheet=Modifier
            .offset(inset,origin).size(width,height).graphicsLayer {
                val p = progress.value
                val grow = ((p-.055f)/.945f).coerceAtLeast(0f)
                scaleX = small + (1f-small)*grow
                scaleY = small*.41f/ratio + (1f-small*.41f/ratio)*grow*grow
                translationX = dx.toPx()*(1-p)
                translationY = dy.toPx()*(1-p)
                rotationZ = -4.5f*(1-p)
                alpha = ((p-.04f)*5.7f).coerceIn(0f,1f) *
                    if (data.state == PaperState.EMPTY) .82f else 1f
            }
        if(motion!=null && action!=null && open && progress.value >= .999f) {
            var confirm by remember(motion) { mutableStateOf(false) }
            val accessible = sheet.semantics {
                onClick(label = "Review ticket redemption") {
                    if (motion.locked) false else { confirm = true; true }
                }
            }
            if (confirm && !motion.locked) {
                com.bloqade.app.ui.Panel("End this block?", { confirm = false }) {
                    Text("This spends one ticket and ends your focus session.", color = bloqadeColors.text)
                    com.bloqade.app.ui.Action("Spend one ticket") {
                        confirm = false
                        motion.redeemAccessibly()
                    }
                }
            }
            val price = data.issue?.cost(java.util.Locale.getDefault()).orEmpty()
            MovingPaper(paper,data,accessible,motion,"Tear ticket, ${data.sessionName}, ${data.duration}, $price",
                lift.asState(),action.finished)
        } else TicketPaper(paper,data,leftMs,finishMs,lift.asState(),sheet)
        if (keep && motion?.locked!=true) {
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val press = animateFloatAsState(if (pressed) .974f else 1f,Motion.dnd,label="Keep")
            val font = remember(paper) { FontFamily(paper.type.statement) }
            val size = with(LocalDensity.current) { (width*.065f).toSp() }
            Box(Modifier.offset(inset-width*.006f,origin+height+gap).size(width*1.012f,control)
                .graphicsLayer {
                    val reveal = ((progress.value-.59f)/.41f).coerceIn(0f,1f)
                    alpha = reveal
                    translationY = (1-reveal)*this.size.height*.42f
                    scaleX = press.value * (.84f+.16f*reveal)
                    scaleY = press.value
                }.clip(CircleShape).background(accent)
                .clickable(interactionSource=interaction,indication=null,role=Role.Button,enabled=open) {
                    motion?.reset()
                    buzz(tick)
                    close()
                },contentAlignment=Alignment.Center) {
                Text("Keep block active",color=bloqadeColors.text,fontFamily=font,
                    fontSize=size,lineHeight=size*1.1f,maxLines=1)
            }
        }
    }
}
