package io.github.shuretokki.sonnet.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.keepScreenOn

/**
 * Turn volume keys into steps through a page.
 *
 * This takes focus itself, because touch screens skip clickable items.
 *
 * @param enabled Whether volume keys scroll.
 * @param onStep Movement for one press, 1 for down and -1 for up.
 * @return Modifier that listens for volume keys while enabled.
 */
@Composable
internal fun Modifier.volumeKeys(
    enabled: Boolean,
    onStep: (Int) -> Unit
): Modifier {
    val focus = remember { FocusRequester() }
    SideEffect(enabled) {
        if (enabled) {
            val _ = focus.requestFocus()
        }
    }
    if (!enabled) return this
    return focusRequester(focus).onPreviewKeyEvent { e ->
        val sign = when (e.key) {
            Key.VolumeDown -> 1
            Key.VolumeUp -> -1
            else -> return@onPreviewKeyEvent false
        }
        if (e.type == KeyEventType.KeyDown) onStep(sign)
        true
    }.focusTarget()
}

internal fun Modifier.awake(on: Boolean) =
    if (on) keepScreenOn() else this
