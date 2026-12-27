package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role

/**
 * Highlight a whole row while pressed.
 *
 * Use this for rows that reach both edges of a card or a page. For a
 * smaller shape, use [pressArea].
 *
 * @param label Screen reader action label, or null for its default.
 * @param enabled Whether a press does something.
 * @param hold Action for a long press, or null to omit that gesture.
 * @param onClick Action for a press.
 * @return A modifier whose later padding sits inside that highlight.
 */
internal fun Modifier.pressRow(
    label: String? = null,
    enabled: Boolean = true,
    hold: Hold? = null,
    onClick: () -> Unit
): Modifier = combinedClickable(
    enabled = enabled,
    onClickLabel = label,
    role = Role.Button,
    onLongClickLabel = hold?.label,
    onLongClick = hold?.action,
    onClick = onClick
)

/**
 * Take a press without a highlight.
 *
 * Use this for covers and other content with its own shape, mostly
 * together with [pressFeedback].
 *
 * @param shape Outline for keyboard focus.
 * @param enabled Whether a press does something.
 * @param hold Action for a long press, or null to omit that gesture.
 * @param onClick Action for a press.
 * @return A modifier that outlines its content on focus.
 */
@Composable
internal fun Modifier.pressQuiet(
    shape: Shape = SonnetTheme.shapes.medium,
    enabled: Boolean = true,
    hold: Hold? = null,
    onClick: () -> Unit
): Modifier = focusRing(shape).combinedClickable(
    interactionSource = null,
    indication = null,
    enabled = enabled,
    role = Role.Button,
    onLongClickLabel = hold?.label,
    onLongClick = hold?.action,
    onClick = onClick
)

/**
 * Handle presses on a page or surface without a visible ripple.
 *
 * @param label What a press does, for a screen reader.
 * @param onClick Action for a press.
 * @return Modifier with a click action and no visual indication.
 */
internal fun Modifier.pressPage(
    label: String,
    onClick: () -> Unit
): Modifier = clickable(
    interactionSource = null,
    indication = null,
    onClickLabel = label,
    onClick = onClick
)

/**
 * Choose one of several, and highlight its whole area while pressed.
 *
 * If this area stops short of its card's edges, clip this area first.
 *
 * @param selected Whether this choice is active.
 * @param role Kind of choice.
 * @param onClick Action for a press.
 * @return A modifier whose later padding sits inside that highlight.
 */
internal fun Modifier.pickRow(
    selected: Boolean,
    role: Role,
    onClick: () -> Unit
): Modifier = selectable(selected, role = role, onClick = onClick)

/**
 * Choose one of several without a highlight.
 *
 * @param selected Whether this choice is active.
 * @param role Kind of choice.
 * @param shape Outline for keyboard focus.
 * @param onClick Action for a press.
 * @return A modifier that outlines its content on focus.
 */
@Composable
internal fun Modifier.pickQuiet(
    selected: Boolean,
    role: Role,
    shape: Shape = SonnetTheme.shapes.small,
    onClick: () -> Unit
): Modifier = focusRing(shape).selectable(
    selected,
    interactionSource = null,
    indication = null,
    role = role,
    onClick = onClick
)
