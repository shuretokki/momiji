package io.github.shuretokki.sonnet.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val INSET = 3.dp

/**
 * Pick one of a few lists that share a page.
 *
 * @param labels Short names, in order.
 * @param selected Index of an active name.
 * @param onSelect Action for a newly picked index. A press on an active
 *   name does nothing.
 */
@Composable
internal fun WideSwitch(
    labels: Array<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit
) {
    val c = SonnetTheme.colors
    val at by animateFloatAsState(selected.toFloat(), dockSpring)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val shape = SonnetTheme.shapes.small
    Row(
        modifier.fillMaxWidth().clip(shape).background(c.card)
            .outlined(shape).padding(INSET).selectableGroup()
            .drawBehind {
                val wide = size.width / labels.size
                val slot = if (rtl) labels.size - 1 - at else at
                val pill = Size(wide, size.height)
                val outline =
                    shape.createOutline(pill, layoutDirection, this)
                translate(left = wide * slot) {
                    drawOutline(outline, c.picked)
                }
            }
    ) {
        for ((idx, label) in labels.withIndex()) {
            Choice(label, idx == selected) { onSelect(idx) }
        }
    }
}

@Composable
private fun RowScope.Choice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = SonnetTheme.colors
    val haptic = LocalHapticFeedback.current
    Box(
        Modifier.weight(1f).focusRing().selectable(
            selected,
            interactionSource = null,
            indication = null,
            role = Role.RadioButton
        ) {
            if (!selected) {
                haptic.performHapticFeedback(
                    HapticFeedbackType.SegmentTick
                )
                onClick()
            }
        }.heightIn(min = 44.dp),
        Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) c.onPicked else c.textSoft,
            fontWeight = if (selected) FontWeight.SemiBold else null,
            maxLines = 1,
            style = SonnetTheme.text.setting
        )
    }
}
