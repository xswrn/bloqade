package com.bloqade.app.ui.idle

import com.bloqade.app.ui.theme.QuickGrey

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.bloqade.app.ui.SuitcaseIcon
import com.bloqade.app.ui.theme.bloqadeColors

@Composable
internal fun RoutineSuitcaseSelector(
    names: List<String>,
    selected: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = bloqadeColors
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(42)
    Column(modifier) {
        Mono("SUITCASE", 11.dp, color = colors.secondary, tracking = .16f)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().clip(shape).background(QuickGrey.tile)
            .border(1.dp, QuickGrey.outline, shape).padding(2.dp)
            .height(48.dp).selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            (names + "None").forEachIndexed { index, name ->
                val slot = index.takeIf { it < names.size }
                val active = slot == selected
                val expansion by animateFloatAsState(
                    if (active) 1f else 0f, spring(dampingRatio = 1f, stiffness = 550f),
                    label = "Suitcase width"
                )
                val ink = if (active) Color.Black else colors.text
                if (index > 0) {
                    val previousActive = selected == index - 1
                    Spacer(Modifier.width(1.dp).height(41.dp)
                        .background(if (active || previousActive) Color.Transparent else QuickGrey.muted))
                }
                // Reserve extra label space without shrinking collapsed icons below a tap target.
                val extraWeight = if (name.length > 7) 1.65f else 1f
                Row(Modifier.weight(1f + extraWeight * expansion).fillMaxHeight().clip(shape)
                    .background(if (active) colors.accent else Color.Transparent)
                    .selectable(active, role = Role.RadioButton) {
                        if (!active) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(slot)
                        }
                    }.semantics { contentDescription = name }.padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center) {
                    SuitcaseIcon(slot, ink, Modifier.size(if (slot == null) 31.dp else 27.dp)
                        .graphicsLayer { scaleX = if (slot == null) -1f else 1f })
                    if (active && expansion > .35f) {
                        Text(name, Modifier.padding(start = 5.dp).clearAndSetSemantics {},
                            color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
