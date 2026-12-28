package io.github.shuretokki.momiji.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Pick one of a few lists that share a page, by its large name.
 *
 * @param labels Short names, in order.
 * @param selected Zero-based index of an active name.
 * @param onSelect Action for a newly picked index. A press on an active
 *     name does nothing.
 * @param modifier Layout for this group of tabs.
 * @param hasLast Use true to show a final tab or false to omit.
 *     If tab availability is unknown, use null to show a stand-in.
 */
@Composable
internal fun WordTabs(
    labels: Array<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hasLast: Boolean? = true
) = FlowRow(
    modifier.selectableGroup(),
    Arrangement.spacedBy(Dimens.spaceMd)
) {
    for ((idx, label) in labels.withIndex()) {
        AnimatedContent(
            if (idx == labels.lastIndex) hasLast else true,
            transitionSpec = { fadeIn() togetherWith fadeOut() }
        ) { known ->
            when (known) {
                true -> Word(label, idx == selected) { onSelect(idx) }
                null -> WordBone()
                false -> Unit
            }
        }
    }
}

@Composable
private fun Word(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = MomijiTheme.colors
    val haptic = LocalHapticFeedback.current
    val color by animateColorAsState(
        if (selected) c.text else c.textSoft
    )
    Box(
        Modifier.pressFeedback().focusRing().selectable(
            selected,
            interactionSource = null,
            indication = null,
            role = Role.Tab
        ) {
            if (!selected) {
                haptic.performHapticFeedback(
                    HapticFeedbackType.SegmentTick
                )
                onClick()
            }
        }.heightIn(min = RowSize.touch),
        Alignment.Center
    ) {
        Text(
            label,
            color = color,
            maxLines = 1,
            style = MomijiTheme.text.title
        )
    }
}

@Composable
private fun WordBone() =
    Box(Modifier.heightIn(min = RowSize.touch), Alignment.Center) {
        TextBone(MomijiTheme.text.title, Modifier.width(80.dp).pulse())
    }
