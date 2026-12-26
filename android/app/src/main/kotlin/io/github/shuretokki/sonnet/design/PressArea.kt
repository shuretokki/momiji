package io.github.shuretokki.sonnet.design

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
 * @param inset Space around it that still takes touches.
 * @param enabled Whether a press does something.
 * @param onClick Action for a press.
 * @returns A modifier whose later padding sits inside that highlight.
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

/** Outline a control that a keyboard has reached. */
@Composable
internal fun Modifier.focusRing(
    shape: Shape = SonnetTheme.shapes.medium
): Modifier {
    var focused by remember { mutableStateOf(false) }
    val watched = onFocusChanged { focused = it.isFocused }
    if (!focused) return watched
    return watched.border(
        LineSize.thick,
        SonnetTheme.colors.action,
        shape
    )
}
