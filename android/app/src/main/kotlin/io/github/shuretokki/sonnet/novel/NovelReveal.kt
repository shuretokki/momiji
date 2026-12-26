package io.github.shuretokki.sonnet.novel

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import io.github.shuretokki.sonnet.design.LocalSharedCover
import io.github.shuretokki.sonnet.design.Timing
import io.github.shuretokki.sonnet.design.timedFade
import io.github.shuretokki.sonnet.shared.Dimens

private val RISE = Dimens.spaceTile

internal enum class Reveal(
    val delayMs: Int,
    val durationMs: Int = Timing.REVEAL_MS
) {
    Backdrop(0),
    Title(Timing.REVEAL_MS),
    Actions(Timing.REVEAL_MS + Timing.REVEAL_STEP_MS)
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
            timedFade(part.durationMs, delay)
        },
        label = part.name
    ) { if (it == EnterExitState.PreEnter) 0f else 1f }
    return graphicsLayer {
        alpha = fade.value
        if (rise) translationY = RISE.toPx() * (1f - alpha)
    }
}
