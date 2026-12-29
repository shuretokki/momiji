package io.github.shuretokki.momiji.design

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private const val TOP_BAR_SHADE_ALPHA = 0.5f

/**
 * Shade a pinned top bar in proportion to scroll distance.
 *
 * Apply before inset padding to shade behind status icons.
 *
 * @param scrollOffset Distance from page start in pixels.
 * @return Modifier that draws a gradient after content scrolls.
 */
@Composable
internal fun Modifier.topBarShade(scrollOffset: () -> Float): Modifier {
    val page = MomijiTheme.colors.page
    return drawWithCache {
        val fade = Brush.verticalGradient(
            listOf(
                page.copy(alpha = TOP_BAR_SHADE_ALPHA),
                page.copy(alpha = 0f)
            )
        )
        val span = PageSize.strip.toPx() // px
        onDrawBehind {
            val shade = (scrollOffset() / span).coerceIn(0f, 1f)
            if (shade > 0f) drawRect(fade, alpha = shade)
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
