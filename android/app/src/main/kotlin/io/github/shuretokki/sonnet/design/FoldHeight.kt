package io.github.shuretokki.sonnet.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import androidx.compose.ui.util.lerp

/**
 * Follow a part as it opens and closes.
 *
 * @param open Whether this part shows in full.
 * @returns Progress from 0 when short to 1 when full.
 */
@Composable
internal fun foldProgress(open: Boolean): State<Float> =
    animateFloatAsState(
        if (open) 1f else 0f,
        menuSpring,
        label = "fold"
    )

/**
 * Cut a part to its short height, and grow it to its full height.
 *
 * @param shortPx Height when closed. A lower full height wins.
 * @param progress Value from [foldProgress].
 * @returns Modifier that reports its real height in each frame.
 */
internal fun Modifier.foldHeight(
    shortPx: () -> Int,
    progress: State<Float>
) = clipToBounds().layout { measurable, limits ->
    // animateContentSize reports its final height first. rows below then jump.
    val part = measurable.measure(limits)
    val short = minOf(shortPx(), part.height)
    val height = lerp(short, part.height, progress.value)
    layout(part.width, height) { part.place(0, 0) }
}
