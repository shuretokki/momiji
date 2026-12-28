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

private const val BAR_SHADE = 0.65f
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
    val blend = remember(list, hasCover, strip) {
        derivedStateOf {
            if (hasCover) list.coverBarBlend(strip) else 1f
        }
    }
    val tint = remember(blend, c.page) {
        derivedStateOf { coverBarTint(c.page, blend.value) }
    }
    val light = remember(tint) {
        derivedStateOf(structuralEqualityPolicy()) {
            tint.value.luminance() < STATUS_ICON_SWITCH_LUMINANCE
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
            .barShade(list, hasCover, { tint.value }) { blend.value }
            .windowInsetsPadding(inset).shapeHeight(PageSize.strip)
            .padding(horizontal = Dimens.spaceMd),
        contentAlignment = Alignment.CenterStart
    ) {
        WelcomeMark(mark.value)
    }
}

private fun LazyListState.coverBarBlend(strip: Int): Float {
    val first = layoutInfo.visibleItemsInfo.firstOrNull()
    val above = (first?.let { it.offset + it.size } ?: 0) - strip
    return when {
        strip == 0 -> 1f
        first == null -> 0f
        first.index != 0 -> 1f
        else -> 1f - (above.toFloat() / strip).coerceIn(0f, 1f)
    }
}

private fun coverBarTint(page: Color, mix: Float): Color {
    val scrim = Color.Black.copy(alpha = BAR_SHADE)
    val base = scrim.compositeOver(page)
    if (mix < BAR_SOLID_FRACTION) {
        return lerp(scrim, base, mix / BAR_SOLID_FRACTION)
    }
    val fade = (mix - BAR_SOLID_FRACTION) / (1f - BAR_SOLID_FRACTION)
    return lerp(base, page, fade)
}

private fun coverMarkTint(scrim: Color, mark: Color): Color {
    val bg = scrim.luminance()
    val shade = bg + CONTRAST_LUMINANCE_OFFSET
    val text = mark.luminance() + CONTRAST_LUMINANCE_OFFSET
    val ratio = maxOf(shade, text) / minOf(shade, text)
    return when {
        scrim.alpha == 1f && ratio >= MARK_MIN_CONTRAST_RATIO -> mark
        bg < STATUS_ICON_SWITCH_LUMINANCE -> Color.White
        else -> Color.Black
    }
}

private fun Modifier.barShade(
    list: LazyListState,
    hasCover: Boolean,
    tint: () -> Color,
    blend: () -> Float
) = drawWithCache {
    val end = size.height + Dimens.spaceLg.toPx()
    val fade = Brush.verticalGradient(
        listOf(Color.Black, Color.Transparent),
        startY = size.height,
        endY = end
    )
    onDrawBehind {
        val shade = (list.headerOffset() / Dimens.spaceSm.toPx())
            .coerceIn(0f, 1f)
        val alpha = if (hasCover) maxOf(blend(), shade) else shade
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
