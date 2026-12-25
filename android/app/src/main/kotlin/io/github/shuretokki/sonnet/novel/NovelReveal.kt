package io.github.shuretokki.sonnet.novel

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import io.github.shuretokki.sonnet.design.LocalSharedCover

private const val TITLE_DELAY_MS = 180
private const val STAGGER_MS = 40
private const val REVEAL_MS = 180
private const val RISE_DP = 12

internal enum class Reveal(
    val delayMs: Int,
    val durationMs: Int = REVEAL_MS
) {
    Backdrop(0, TITLE_DELAY_MS),
    Title(TITLE_DELAY_MS),
    Actions(TITLE_DELAY_MS + STAGGER_MS)
}

@Composable
internal fun novelOpening(): Boolean {
    if (LocalSharedCover.current == null) return false
    val nav = LocalNavAnimatedContentScope.current.transition
    var seen by rememberSaveable { mutableStateOf(false) }
    val enter = remember {
        !seen && nav.currentState == EnterExitState.PreEnter
    }
    SideEffect { seen = true }
    return enter
}

@Composable
internal fun Modifier.reveal(
    opening: Boolean,
    part: Reveal,
    rise: Boolean = true
): Modifier {
    if (!opening) return this
    val nav = LocalNavAnimatedContentScope.current.transition
    val fade = nav.animateFloat(
        transitionSpec = {
            val delay = if (initialState == EnterExitState.PreEnter) {
                part.delayMs
            } else {
                0
            }
            tween(part.durationMs, delay)
        },
        label = part.name
    ) { if (it == EnterExitState.PreEnter) 0f else 1f }
    return graphicsLayer {
        alpha = fade.value
        if (rise) translationY = RISE_DP.dp.toPx() * (1f - alpha)
    }
}
