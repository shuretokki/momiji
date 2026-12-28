package io.github.shuretokki.momiji.design

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role

/**
 * Take touches on a larger area than a highlight fills.
 *
 * @param shape Outline of that highlight.
 * @param inset Space in dp around its highlight that still takes taps.
 * @param enabled Whether a press does something.
 * @param onClick Action for a press.
 * @return A modifier whose later padding sits inside that highlight.
 */
@Composable
internal fun Modifier.pressArea(
    shape: Shape,
    inset: PaddingValues,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val source = remember { MutableInteractionSource() }
    return clickable(
        source,
        indication = null,
        enabled = enabled,
        role = Role.Button,
        onClick = onClick
    ).padding(inset).clip(shape)
        .indication(source, LocalIndication.current)
}

/**
 * Mark a focused control with an outline in this theme's action color.
 *
 * @param shape Outline shape for this control.
 * @return Modifier that draws an outline only while focused.
 */
@Composable
internal fun Modifier.focusRing(
    shape: Shape = MomijiTheme.shapes.medium
): Modifier {
    var focused by remember { mutableStateOf(false) }
    val watched = onFocusChanged { focused = it.isFocused }
    if (!focused) return watched
    return watched.border(
        LineSize.thick,
        MomijiTheme.colors.action,
        shape
    )
}
