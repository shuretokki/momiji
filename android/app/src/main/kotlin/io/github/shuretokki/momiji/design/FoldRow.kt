package io.github.shuretokki.momiji.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Reveal an optional row with a fade and a change in height.
 *
 * During exit, this row keeps its last visible content.
 *
 * @param row Data for this row, or null to hide this row.
 * @param modifier Layout for this animated row.
 * @param content Draws this row from its visible data.
 */
@Composable
internal fun <T> FoldRow(
    row: T?,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) = OptionalContent(
    row,
    fadeIn(menuFadeSpring) +
        expandVertically(foldSpring, Alignment.Top),
    fadeOut(menuFadeSpring) +
        shrinkVertically(foldSpring, Alignment.Top),
    modifier,
    content
)

/**
 * Fade an optional mark in or out without a height animation.
 *
 * During exit, this mark keeps its last visible content.
 *
 * @param mark Data for this mark, or null to hide this mark.
 * @param modifier Layout for this animated mark.
 * @param content Draws this mark from its visible data.
 */
@Composable
internal fun <T> FadeMark(
    mark: T?,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) = OptionalContent(
    mark,
    fadeIn(menuFadeSpring),
    fadeOut(menuFadeSpring),
    modifier,
    content
)

@Composable
private fun <T> OptionalContent(
    value: T?,
    enter: EnterTransition,
    exit: ExitTransition,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    var last by remember { mutableStateOf(value) }
    if (value != null) SideEffect { last = value }
    AnimatedVisibility(value != null, modifier, enter, exit) {
        (value ?: last)?.let { content(it) }
    }
}
