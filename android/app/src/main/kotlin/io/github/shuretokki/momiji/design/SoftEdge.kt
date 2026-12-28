package io.github.shuretokki.momiji.design

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Fade scrolling content into a strip at its top edge.
 *
 * @param scrollOffset Distance in pixels. Shading grows with distance.
 * @param height Vertical fade length in dp.
 * @return Modifier that shades its content's top edge.
 */
@Composable
internal fun Modifier.softTopEdge(
    scrollOffset: () -> Float,
    height: Dp = Dimens.spaceSm
): Modifier {
    val page = MomijiTheme.colors.page
    return drawWithCache {
        val edge = Size(size.width, height.toPx())
        val fade = Brush.verticalGradient(
            listOf(page, page.copy(alpha = 0f)),
            endY = edge.height
        )
        onDrawWithContent {
            drawContent()
            val shade = (scrollOffset() / edge.height).coerceIn(0f, 1f)
            drawRect(fade, size = edge, alpha = shade)
        }
    }
}

private val BAR_FADE = 28.dp

/**
 * Extend a bar's solid background into a fade below its content.
 *
 * @param page Color of its page.
 * @return Modifier that adds its fade to a bar's height. A fade drawn
 *     outside would stay hidden while its bar appears.
 */
internal fun Modifier.softBar(page: Color) = drawBehind {
    val solid = 1f - BAR_FADE.toPx() / size.height
    drawRect(
        Brush.verticalGradient(
            0f to page,
            solid to page,
            1f to page.copy(alpha = 0f)
        )
    )
}.padding(bottom = BAR_FADE)
