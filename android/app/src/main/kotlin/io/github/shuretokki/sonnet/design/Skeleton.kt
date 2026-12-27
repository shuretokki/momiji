package io.github.shuretokki.sonnet.design

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

private const val PULSE_MS = 1100
private const val PULSE_LOW = 0.45f
private const val LINE_HEIGHT_EM = 1.25f
private const val LINE_GAP_EM = 0.3f

/**
 * Repeat an opacity fade for a loading placeholder.
 *
 * @return Modifier that animates opacity and uses full opacity
 *     when animation is disabled.
 */
@Composable
internal fun Modifier.pulse(): Modifier {
    val alpha by rememberInfiniteTransition("pulse").animateFloat(
        PULSE_LOW,
        1f,
        infiniteRepeatable(tween(PULSE_MS), RepeatMode.Reverse),
        "pulse"
    )
    return graphicsLayer { this.alpha = alpha }
}

/**
 * Stand in for one line of text that still loads.
 *
 * @param style Text style with a font size for this placeholder.
 * @param modifier Supplies a width for this one-line shape.
 */
@Composable
internal fun TextBone(style: TextStyle, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val font = with(density) { style.fontSize.toDp() }
    Box(
        modifier.height(font * LINE_HEIGHT_EM)
            .padding(vertical = font * LINE_GAP_EM)
            .background(boneColor(), SonnetTheme.shapes.small)
    )
}

/**
 * Stand in for a capsule that holds one line of text.
 *
 * @param modifier Supplies a width for this placeholder.
 */
@Composable
internal fun CapsuleBone(modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val text = with(density) { SonnetTheme.text.label.fontSize.toDp() }
    Box(
        modifier.height(text * LINE_HEIGHT_EM + 12.dp)
            .background(boneColor(), SonnetTheme.shapes.small)
    )
}

/**
 * Stand in for a missing cover at its normal aspect ratio.
 *
 * @param modifier Layout that gives this cover bounded space.
 */
@Composable
internal fun CoverBone(modifier: Modifier = Modifier) = Box(
    modifier.aspectRatio(COVER_RATIO)
        .background(boneColor(), SonnetTheme.shapes.medium)
)

@Composable
@ReadOnlyComposable
private fun boneColor() =
    SonnetTheme.colors.text.copy(alpha = Fade.FAINT)

internal const val COVER_RATIO = 2f / 3f
