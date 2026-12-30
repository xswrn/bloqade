package com.bloqade.app.ui.focus

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.*
import kotlin.math.*

// Screen-space exclusion band. The straight portion and both shoulders are
// measured from the rail, not from the scrolling list's viewport.
internal class Shoulder(val top: Float, val bottom: Float, val taper: Float, val depth: Float) {
    fun inset(start: Float, end: Float = start): Float {
        val distance = max(top - end, start - bottom)
        val t = (1f - distance / taper).coerceIn(0f,1f)
        return depth * t * t * (3f - 2f * t)
    }
}

internal class FlowSpace(
    val left: Shoulder, val right: Shoulder, val margin: Dp,
    val top: Dp, val bottom: Dp, private val origin: Float
) {
    fun narrow(spare: Float): FlowSpace {
        fun Shoulder.reduced() = Shoulder(this.top,this.bottom,taper,(depth-spare).coerceAtLeast(0f))
        return FlowSpace(left.reduced(),right.reduced(),margin,top,bottom,origin)
    }
    fun y(list: LazyListState, key: Any): Float {
        val layout = list.layoutInfo
        val item = layout.visibleItemsInfo.firstOrNull { it.key == key } ?: return -100000f
        return origin + item.offset - layout.viewportStartOffset
    }
}

internal fun Density.flowSpace(
    rail: NotchGeometry, anchor: Dp, timer: Dp, scale: Dp, edge: Dp, safe: PaddingValuesForFlow,
    page: Int
): FlowSpace {
    val margin = maxOf(edge + 9.dp, safe.horizontal + 10.dp)
    val gap = 10.dp
    val top = maxOf(safe.top + 8.dp, scale * .085f)
    val reach = rail.restingReach
    val timerHalf = maxOf(scale * .1f,24.dp)
    val left = Shoulder((timer-timerHalf).toPx(), (timer+timerHalf).toPx(),
        maxOf(scale*.06f,18.dp).toPx(), (maxOf(48.dp,scale*.083f+gap)-margin).toPx().coerceAtLeast(0f))
    val right = Shoulder((anchor - if (page < 0) rail.capReach else reach).toPx(),
        (anchor + if (page > 0) rail.capReach else reach).toPx(), rail.shoulder.toPx(),
        (rail.width+safe.right+rail.indicatorGap+rail.dot+gap-margin).toPx().coerceAtLeast(0f))
    return FlowSpace(left,right,margin,top,safe.bottom+74.dp,0f)
}

internal data class PaddingValuesForFlow(val top: Dp, val bottom: Dp, val right: Dp, val horizontal: Dp)

// Interpolate the two independent edge profiles with cubic Hermite segments.
// Work in draw phase, so scrolling never recomposes the list for the outline.
internal fun Modifier.flowSurface(space: FlowSpace, list: LazyListState, key: Any,
                                  fill: Color, outline: Color? = null) = drawWithCache {
    val path = Path()
    val pen = Stroke(1.5.dp.toPx())
    val w = size.width
    val h = size.height
    val r = minOf(24.dp.toPx(),h*.32f,w*.18f)
    val segments = max(1,ceil((h-2*r)/8.dp.toPx()).toInt())
    onDrawBehind {
        val y = space.y(list,key)
        fun x(left: Boolean, at: Float): Float {
            val band = if (left) space.left else space.right
            val inset = band.inset(y+at)
            return if (left) inset else w-inset
        }
        fun side(left: Boolean) {
            val step = (h-2*r)/segments * if (left) -1 else 1
            var a = if (left) h-r else r
            var xa = x(left,a)
            var slope = (x(left,a+1)-x(left,a-1))*.5f
            repeat(segments) {
                val b = a+step
                val xb = x(left,b)
                val next = (x(left,b+1)-x(left,b-1))*.5f
                path.cubicTo(xa+slope*step/3,a+step/3,xb-next*step/3,b-step/3,xb,b)
                a=b; xa=xb; slope=next
            }
        }
        val tl = space.left.inset(y,y+r)
        val tr = w-space.right.inset(y,y+r)
        val bl = space.left.inset(y+h-r,y+h)
        val br = w-space.right.inset(y+h-r,y+h)
        path.reset()
        path.moveTo(tl+r,0f)
        path.lineTo(tr-r,0f)
        path.cubicTo(tr-.44f*r,0f,x(false,r),.44f*r,x(false,r),r)
        side(false)
        path.cubicTo(x(false,h-r),h-.44f*r,br-.44f*r,h,br-r,h)
        path.lineTo(bl+r,h)
        path.cubicTo(bl+.44f*r,h,x(true,h-r),h-.44f*r,x(true,h-r),h-r)
        side(true)
        path.cubicTo(x(true,r),.44f*r,tl+.44f*r,0f,tl+r,0f)
        path.close()
        drawPath(path,fill)
        if (outline != null) drawPath(path,outline,style=pen)
    }
}
