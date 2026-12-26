package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.launch

private const val SCREEN_SHARE = 0.85f

internal fun Modifier.awake(on: Boolean) =
    if (on) keepScreenOn() else this

/**
 * Scroll by almost one screen with volume keys.
 *
 * This takes focus itself, because touch screens skip clickable items.
 */
@Composable
internal fun Modifier.volumeKeys(
    enabled: Boolean,
    place: LazyListState
): Modifier {
    val focus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(enabled) {
        if (enabled) {
            val _ = focus.requestFocus()
        }
    }
    if (!enabled) return this
    return focusRequester(focus).onPreviewKeyEvent { e ->
        val sign = when (e.key) {
            Key.VolumeDown -> 1
            Key.VolumeUp -> -1
            else -> 0
        }
        if (sign != 0 && e.type == KeyEventType.KeyDown) {
            val page = place.layoutInfo.viewportSize.height
            val _ = scope.launch {
                val _ = place.animateScrollBy(
                    sign * page * SCREEN_SHARE
                )
            }
        }
        sign != 0
    }.focusTarget()
}
