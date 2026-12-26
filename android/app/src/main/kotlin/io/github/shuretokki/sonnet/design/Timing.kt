package io.github.shuretokki.sonnet.design

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntSize

/** Lengths of fades on pages. Movement uses springs instead. */
internal object Timing {
    const val PAGE_FADE_MS = 300
    const val PAGE_LEAVE_MS = 120
    const val COVER_FADE_MS = 150
    const val REVEAL_MS = 180
    const val REVEAL_STEP_MS = 40
}

/** Size of a part that folds open. */
internal val foldSpring = spring<IntSize>(
    dampingRatio = menuSpring.dampingRatio,
    stiffness = menuSpring.stiffness
)
internal val tabSizeSpring = spring<IntSize>(
    dampingRatio = dockSpring.dampingRatio,
    stiffness = dockSpring.stiffness
)
internal val tabTintSpring = spring<Color>(
    dampingRatio = dockSpring.dampingRatio,
    stiffness = dockSpring.stiffness
)

/**
 * Fade over a fixed time.
 *
 * @param durationMs One of the lengths in [Timing].
 * @param delayMs Wait before it starts.
 * @param easing Change of speed on its way.
 * @returns Animation for an opacity.
 */
internal fun timedFade(
    durationMs: Int,
    delayMs: Int = 0,
    easing: Easing = FastOutSlowInEasing
) = tween<Float>(durationMs, delayMs, easing)
