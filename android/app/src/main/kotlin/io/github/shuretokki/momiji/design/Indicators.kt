package io.github.shuretokki.momiji.design

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Show activity when a task has no known progress fraction.
 *
 * @param modifier Layout for this indicator.
 * @param size Preset for use beside text or on its own.
 * @param color Color of this spinning stroke.
 */
@Composable
internal fun Spinner(
    modifier: Modifier = Modifier,
    size: SpinnerSize = SpinnerSize.Inline,
    color: Color = ProgressIndicatorDefaults.circularColor
) = CircularProgressIndicator(
    modifier.size(size.width),
    color,
    size.line
)

/** Size of a spinner. Inline sits beside text, Page stands alone. */
internal enum class SpinnerSize(val width: Dp, val line: Dp) {
    Inline(IconSize.medium, LineSize.thick),
    Page(40.dp, 4.dp)
}

/**
 * Show how much of a task is done as a ring.
 *
 * @param share Finished part, from 0 to 1.
 * @param modifier Layout for this ring.
 * @param strokeWidth Width of its stroke in dp.
 * @param color Color of its completed arc.
 * @param trackColor Color behind its completed arc.
 */
@Composable
internal fun ProgressRing(
    share: () -> Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = ProgressIndicatorDefaults.CircularStrokeWidth,
    color: Color = MomijiTheme.colors.action,
    trackColor: Color = MomijiTheme.colors.raised
) = CircularProgressIndicator(
    share,
    modifier,
    color,
    strokeWidth = strokeWidth,
    trackColor = trackColor
)

/**
 * Show activity across available width while waiting for content.
 *
 * @param modifier Layout for this bar.
 * @param track Color behind this moving indicator.
 */
@Composable
internal fun LoadingBar(
    modifier: Modifier = Modifier,
    track: Color = ProgressIndicatorDefaults.linearTrackColor
) = LinearProgressIndicator(
    modifier.fillMaxWidth(),
    trackColor = track
)

/**
 * Separate neighboring content with a horizontal line.
 *
 * @param modifier Layout for this line.
 * @param color Color of this line.
 */
@Composable
internal fun MomijiDivider(
    modifier: Modifier = Modifier,
    color: Color = DividerDefaults.color
) = HorizontalDivider(modifier, color = color)
