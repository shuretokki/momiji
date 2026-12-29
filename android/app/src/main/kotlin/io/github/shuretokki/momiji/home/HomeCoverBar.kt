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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageSize
import io.github.shuretokki.momiji.design.WelcomeMark
import io.github.shuretokki.momiji.design.headerOffset
import io.github.shuretokki.momiji.design.shapeHeight
import io.github.shuretokki.momiji.design.topBarShade
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Pin Home's mark above its cover and shade its bar on scroll.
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
    val shown = remember(list, strip) {
        derivedStateOf {
            val hero = list.layoutInfo.visibleItemsInfo.firstOrNull()
            hero == null || (
                hero.index == 0 &&
                    coverBehindBar(hero.size, hero.offset, strip)
                )
        }
    }
    val white = hasCover && shown.value
    if (white && !c.dark) CoverStatusIcons()
    Box(
        Modifier.fillMaxWidth()
            .topBarShade(list::headerOffset)
            .windowInsetsPadding(inset).shapeHeight(PageSize.strip)
            .padding(horizontal = Dimens.spaceMd),
        contentAlignment = Alignment.CenterStart
    ) {
        WelcomeMark(if (white) Color.White else c.text)
    }
}

/**
 * Check whether a cover still needs white foreground.
 *
 * @param coverHeight Measured cover row height in pixels.
 * @param coverTop Cover row offset from list start in pixels.
 * @param stripHeight Pinned height with status inset in pixels.
 * @return True while a cover is at rest or fills its pinned strip.
 */
internal fun coverBehindBar(
    coverHeight: Int,
    coverTop: Int,
    stripHeight: Int
): Boolean = coverTop >= 0 || coverHeight + coverTop > stripHeight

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
