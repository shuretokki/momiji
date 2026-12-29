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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    val over by remember(list, hasCover, strip) {
        derivedStateOf {
            val first = list.layoutInfo.visibleItemsInfo.firstOrNull()
            hasCover && (
                first == null ||
                    (
                        first.index == 0 &&
                            first.offset + first.size > strip
                        )
                )
        }
    }
    if (over) CoverStatusIcons()
    val c = MomijiTheme.colors
    Box(
        Modifier.fillMaxWidth()
            .barShade(list, hasCover, over, c.page)
            .windowInsetsPadding(inset).shapeHeight(PageSize.strip)
            .padding(horizontal = Dimens.spaceMd),
        contentAlignment = Alignment.CenterStart
    ) {
        WelcomeMark(if (over) Color.White else c.text)
    }
}

private fun Modifier.barShade(
    list: LazyListState,
    hasCover: Boolean,
    overCover: Boolean,
    page: Color
) = drawWithCache {
    val tint = if (overCover) {
        Color.Black.copy(alpha = BAR_SHADE)
    } else {
        page
    }
    val end = size.height + Dimens.spaceLg.toPx()
    val fade = Brush.verticalGradient(
        listOf(tint, tint.copy(alpha = 0f)),
        startY = size.height,
        endY = end
    )
    onDrawBehind {
        val alpha = if (hasCover && !overCover) {
            1f
        } else {
            (list.headerOffset() / Dimens.spaceSm.toPx())
                .coerceIn(0f, 1f)
        }
        drawRect(fade, size = size.copy(height = end), alpha = alpha)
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
