package io.github.shuretokki.sonnet.novel

import android.os.Build
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import io.github.shuretokki.sonnet.design.LocalSharedCover
import io.github.shuretokki.sonnet.design.Timing
import io.github.shuretokki.sonnet.design.timedFade

private val REVEAL_RADIUS = 12.dp
private const val FACTS_DELAY_MS = 70
private const val TITLE_DELAY_MS = 250
private const val ACTIONS_DELAY_MS = 330
private const val DETAILS_DELAY_MS =
    ACTIONS_DELAY_MS + Timing.REVEAL_STEP_MS
private const val OPENING_DURATION_MS =
    DETAILS_DELAY_MS + Timing.REVEAL_MS

internal enum class Reveal(val delayMs: Int) {
    Backdrop(0),
    Facts(FACTS_DELAY_MS),
    Title(TITLE_DELAY_MS),
    Actions(ACTIONS_DELAY_MS),
    Details(DETAILS_DELAY_MS)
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

/**
 * Start a clock for a novel page's first entrance.
 *
 * @return Elapsed milliseconds, or null when content appears at once.
 */
@Composable
internal fun rememberNovelReveal(): State<Float>? {
    if (!novelOpening()) return null
    val clock = remember { Animatable(0f) }
    LaunchedEffect(clock) {
        val _ = clock.animateTo(
            OPENING_DURATION_MS.toFloat(),
            timedFade(OPENING_DURATION_MS, easing = LinearEasing)
        )
    }
    return clock.asState()
}

internal fun Modifier.reveal(
    opening: State<Float>?,
    part: Reveal
): Modifier {
    if (opening == null) return this
    return graphicsLayer {
        val ratio = (opening.value - part.delayMs) / Timing.REVEAL_MS
        alpha = FastOutSlowInEasing.transform(ratio.coerceIn(0f, 1f))
        val r = if (alpha > 0f) {
            REVEAL_RADIUS.toPx() * (1f - alpha)
        } else {
            0f
        }
        renderEffect = transitionBlur(r)
    }
}

internal val supportsBlurEffect
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

internal fun transitionBlur(
    radiusPx: Float,
    edgeTreatment: TileMode = TileMode.Decal
): RenderEffect? = if (supportsBlurEffect && radiusPx > 0f) {
    BlurEffect(radiusPx, radiusPx, edgeTreatment)
} else {
    null
}
