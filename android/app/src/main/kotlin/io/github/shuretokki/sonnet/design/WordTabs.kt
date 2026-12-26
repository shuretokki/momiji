package io.github.shuretokki.sonnet.design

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
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Pick one of a few lists that share a page, by its large name.
 *
 * @param labels Short names, in order.
 * @param selected Index of an active name.
 * @param hasLast Whether a last name applies. Null while that is unknown,
 *   which shows a stand-in, because a name must not vanish later.
 * @param onSelect Action for a newly picked index. A press on an active
 *   name does nothing.
 */
@Composable
internal fun WordTabs(
    labels: Array<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    hasLast: Boolean? = true,
    onSelect: (Int) -> Unit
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
private fun WordBone() =
    Box(Modifier.heightIn(min = RowSize.touch), Alignment.Center) {
        TextBone(SonnetTheme.text.title, Modifier.width(80.dp).pulse())
    }

@Composable
private fun Word(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val c = SonnetTheme.colors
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
            style = SonnetTheme.text.title
        )
    }
}
