package io.github.shuretokki.momiji.home

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageSize
import io.github.shuretokki.momiji.design.WelcomeMark
import io.github.shuretokki.momiji.design.headerOffset
import io.github.shuretokki.momiji.design.shapeHeight
import io.github.shuretokki.momiji.shared.Dimens

private const val BAR_SOLID_FRACTION = 0.5f
private const val STATUS_ICON_SWITCH_LUMINANCE = 0.179f
private const val MARK_MIN_CONTRAST_RATIO = 4.5f
private const val CONTRAST_LUMINANCE_OFFSET = 0.05f

/**
 * Keep Home's mark and status icons readable as artwork scrolls away.
 *
 * @param list Scroll state for Home's rows.
 * @param hasCover Whether Home starts with a cover.
 */
@Composable
internal fun HomeCoverBar(list: LazyListState, hasCover: Boolean) {
    val inset = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
    val strip = with(LocalDensity.current) {
        PageSize.strip.roundToPx() + inset.getTop(this)
    }
    val c = MomijiTheme.colors
    val tint = remember(list, hasCover, strip, c.page) {
        derivedStateOf {
            if (hasCover) {
                coverBarTint(c.page, list.coverBarBlend(strip))
            } else {
                c.page
            }
        }
    }
    val light = remember(tint) {
        derivedStateOf(structuralEqualityPolicy()) {
            needsLightForeground(tint.value)
        }
    }
    val mark = remember(hasCover, tint, c.text) {
        derivedStateOf(structuralEqualityPolicy()) {
            if (hasCover) coverMarkTint(tint.value, c.text) else c.text
        }
    }
    if (hasCover && !c.dark && light.value) CoverStatusIcons()
    Box(
        Modifier.fillMaxWidth()
            .barShade(list, hasCover) { tint.value }
            .windowInsetsPadding(inset).shapeHeight(PageSize.strip)
            .padding(horizontal = Dimens.spaceMd),
        contentAlignment = Alignment.CenterStart
    ) {
        WelcomeMark(mark.value)
    }
}

private fun LazyListState.coverBarBlend(strip: Int): Float {
    val hero = layoutInfo.visibleItemsInfo.firstOrNull() ?: return 0f
    return if (hero.index == 0) {
        coverBarBlend(hero.size, hero.offset, strip)
    } else {
        1f
    }
}

/**
 * Measure cover scroll as a fraction of its travel to pinned controls.
 *
 * If a cover fits inside its strip, use one pixel of travel.
 *
 * @param coverHeight Height of a cover row in pixels.
 * @param coverTop Cover offset from list start in pixels.
 * @param stripHeight Pinned height with status inset in pixels.
 * @return Zero at rest and one once cover and strip bottom edges meet.
 */
internal fun coverBarBlend(
    coverHeight: Int,
    coverTop: Int,
    stripHeight: Int
): Float {
    if (coverTop >= 0) return 0f
    val span = (coverHeight - stripHeight).coerceAtLeast(1) // px
    return (-coverTop.toFloat() / span).coerceAtMost(1f)
}

/**
 * Keep bright covers dark enough for a light mark during initial scroll.
 *
 * @param page Opaque page color.
 * @param scrollFraction Cover travel from zero at rest to one at its strip.
 * @return Scrim at rest and page color after scrolling.
 */
internal fun coverBarTint(page: Color, scrollFraction: Float): Color {
    val scrim = Color.Black.copy(alpha = HOME_COVER_TOP_SHADE)
    if (scrollFraction < BAR_SOLID_FRACTION) {
        val alpha = scrollFraction / BAR_SOLID_FRACTION
        return scrim.compositeOver(page.copy(alpha = alpha))
    }
    val fade =
        (scrollFraction - BAR_SOLID_FRACTION) /
            (1f - BAR_SOLID_FRACTION)
    return lerp(scrim.compositeOver(page), page, fade)
}

private fun coverMarkTint(scrim: Color, mark: Color): Color {
    val bg = scrim.luminance()
    val shade = bg + CONTRAST_LUMINANCE_OFFSET
    val text = mark.luminance() + CONTRAST_LUMINANCE_OFFSET
    val ratio = maxOf(shade, text) / minOf(shade, text)
    return when {
        scrim.alpha == 1f && ratio >= MARK_MIN_CONTRAST_RATIO -> mark
        needsLightForeground(scrim) -> Color.White
        else -> Color.Black
    }
}

private fun needsLightForeground(tint: Color) =
    tint.alpha < 1f || tint.luminance() < STATUS_ICON_SWITCH_LUMINANCE

private fun Modifier.barShade(
    list: LazyListState,
    hasCover: Boolean,
    tint: () -> Color
) = drawWithCache {
    val end = size.height + Dimens.spaceLg.toPx()
    val fade = Brush.verticalGradient(
        listOf(Color.Black, Color.Transparent),
        startY = size.height,
        endY = end
    )
    val edge = Dimens.spaceSm.toPx()
    onDrawBehind {
        val alpha = if (hasCover) {
            1f
        } else {
            (list.headerOffset() / edge).coerceIn(0f, 1f)
        }
        drawRect(
            fade,
            size = size.copy(height = end),
            alpha = alpha,
            colorFilter = ColorFilter.tint(tint())
        )
    }
}

@Composable
private fun CoverStatusIcons() {
    val win = LocalActivity.current?.window ?: return
    val light = !MomijiTheme.colors.dark
    LifecycleResumeEffect(win, light) {
        val bars = WindowCompat.getInsetsController(win, win.decorView)
        bars.isAppearanceLightStatusBars = false
        onPauseOrDispose { bars.isAppearanceLightStatusBars = light }
    }
}
