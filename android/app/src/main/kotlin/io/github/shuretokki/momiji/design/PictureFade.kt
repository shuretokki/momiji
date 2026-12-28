package io.github.shuretokki.momiji.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * Blend a picture into page content with a downward fade.
 *
 * A new picture fades in when motion is enabled.
 *
 * @param edge Picture to blend, or null to draw nothing.
 * @param modifier Layout for this picture.
 * @param visible Whether to draw this picture when available.
 */
@Composable
internal fun PictureFade(
    edge: ImageBitmap?,
    modifier: Modifier = Modifier,
    visible: Boolean = true
) {
    val fade = remember(edge) { Animatable(0f) }
    val ctx = rememberCoroutineScope().coroutineContext
    val scale = ctx[MotionDurationScale]
    LaunchedEffect(edge) {
        if (scale?.scaleFactor == 0f) {
            fade.snapTo(1f)
        } else if (edge != null) {
            val spec = timedFade(
                Timing.COVER_FADE_MS,
                easing = LinearOutSlowInEasing
            )
            val _ = fade.animateTo(1f, spec)
        }
    }
    if (edge != null && visible) {
        Box(
            modifier.graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                alpha = if (scale?.scaleFactor == 0f) 1f else fade.value
            }.pictureMask(edge)
        )
    }
}

private fun Modifier.pictureMask(edge: ImageBitmap) = drawWithCache {
    val mask = Brush.verticalGradient(
        listOf(Color.Black, Color.Transparent)
    )
    val dst = IntSize(size.width.roundToInt(), size.height.roundToInt())
    onDrawBehind {
        drawImage(
            edge,
            dstSize = dst,
            filterQuality = FilterQuality.Low
        )
        drawRect(mask, blendMode = BlendMode.DstIn)
    }
}
