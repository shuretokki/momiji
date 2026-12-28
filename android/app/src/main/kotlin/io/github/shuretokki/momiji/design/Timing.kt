package io.github.shuretokki.momiji.design

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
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
internal val foldSpring = momijiMotion.fastSpatialSpec<IntSize>()
internal val tabSizeSpring = momijiMotion.defaultSpatialSpec<IntSize>()
internal val tabTintSpring = momijiMotion.defaultEffectsSpec<Color>()

/**
 * Fade over a fixed time.
 *
 * @param durationMs Fade duration in milliseconds. See [Timing] for
 *     shared durations.
 * @param delayMs Time in milliseconds before this fade begins.
 * @param easing Curve that sets how fast opacity changes.
 * @return Animation spec for timing changes in opacity.
 */
internal fun timedFade(
    durationMs: Int,
    delayMs: Int = 0,
    easing: Easing = FastOutSlowInEasing
) = tween<Float>(durationMs, delayMs, easing)
