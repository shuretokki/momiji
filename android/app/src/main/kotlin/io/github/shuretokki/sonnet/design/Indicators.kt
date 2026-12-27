package io.github.shuretokki.sonnet.design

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
 */
@Composable
internal fun ProgressRing(
    share: () -> Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = ProgressIndicatorDefaults.CircularStrokeWidth,
    color: Color = SonnetTheme.colors.action,
    trackColor: Color = SonnetTheme.colors.raised
) = CircularProgressIndicator(
    share,
    modifier,
    color,
    strokeWidth = strokeWidth,
    trackColor = trackColor
)

@Composable
internal fun LoadingBar(
    modifier: Modifier = Modifier,
    track: Color = ProgressIndicatorDefaults.linearTrackColor
) = LinearProgressIndicator(
    modifier.fillMaxWidth(),
    trackColor = track
)

@Composable
internal fun SonnetDivider(
    modifier: Modifier = Modifier,
    color: Color = DividerDefaults.color
) = HorizontalDivider(modifier, color = color)
