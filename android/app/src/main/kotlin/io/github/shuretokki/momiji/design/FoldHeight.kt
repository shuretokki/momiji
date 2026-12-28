package io.github.shuretokki.momiji.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.util.lerp

/**
 * Reveal content between its collapsed and full measured heights.
 *
 * Neighboring content follows each height change without jumping to
 * its final position at animation start.
 *
 * @param shortPx Collapsed height in pixels, capped at measured height.
 * @param progress Fraction from 0 (collapsed) to 1 (fully open).
 * @return Modifier that clips content and reports each animated height.
 */
internal fun Modifier.foldHeight(
    shortPx: () -> Int,
    progress: () -> Float
) = clipToBounds().layout { measurable, limits ->
    // animateContentSize reports its final height first. rows jump.
    val part = measurable.measure(limits)
    val short = minOf(shortPx(), part.height)
    val height = lerp(short, part.height, progress())
    layout(part.width, height) { part.place(0, 0) }
}

/**
 * Animate a fraction for content that opens and closes.
 *
 * @param open Whether this part shows in full.
 * @return Function that reads progress from 0 when short to 1 when
 *     full.
 */
@Composable
internal fun foldProgress(open: Boolean): () -> Float {
    val state = animateFloatAsState(
        if (open) 1f else 0f,
        menuSpring,
        label = "fold"
    )
    return { state.value }
}
