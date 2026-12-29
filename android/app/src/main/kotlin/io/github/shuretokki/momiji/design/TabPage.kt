package io.github.shuretokki.momiji.design

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.shared.Dimens
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Keep a main tab's buttons in place while its content scrolls below.
 *
 * @param scroll Page offset reader and action to scroll to top.
 * @param modifier Layout for this page within its system insets.
 * @param frame Supplies taps that return this page to its top.
 * @param action Pinned controls at top end, or null for no controls.
 * @param content Scrolling content below or behind pinned controls.
 */
@Composable
internal fun TabPage(
    scroll: TabScroll,
    modifier: Modifier = Modifier,
    frame: TabFrame = TabFrame(),
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val top = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
    LaunchedEffect(frame.taps, scroll) {
        frame.taps.collect { scroll.toTop() }
    }
    val sides = WindowInsets.safeDrawing
        .only(WindowInsetsSides.Horizontal)
    Box(modifier.fillMaxSize().windowInsetsPadding(sides)) {
        val body = if (scroll.underStatusBar) {
            Modifier
        } else {
            Modifier.windowInsetsPadding(top)
        }
        Box(body) { content() }
        val shade = if (scroll.underStatusBar) {
            Modifier
        } else {
            Modifier.topBarShade(scroll.offset)
        }
        TabControls(action, shade.windowInsetsPadding(top))
    }
}

@Composable
private fun TabControls(
    action: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier.fillMaxWidth().height(PageSize.strip)
            .padding(horizontal = Dimens.spaceMd),
        Alignment.CenterEnd
    ) {
        if (action != null) {
            Box(Modifier.height(PageSize.button)) { action() }
        }
    }
}

/**
 * What surrounds a main tab.
 *
 * @property bottomPadding Room in dp for navigation below content.
 * @property taps Taps on a tab that is already open.
 */
@Immutable
internal class TabFrame(
    val bottomPadding: Dp = 0.dp,
    val taps: Flow<Unit> = emptyFlow()
)

/**
 * Supply scroll behavior for a tab page and its pinned controls.
 *
 * @property offset Scroll distance from page start in pixels.
 * @property underStatusBar Whether content draws behind system icons.
 * @property toTop Action that returns to page start.
 */
internal class TabScroll(
    val offset: () -> Float,
    val underStatusBar: Boolean = false,
    val toTop: suspend () -> Unit
)

/**
 * Connect a continuously scrolling column to a tab's header.
 *
 * @return Tab scroll with an offset in pixels and an animated return
 *     to its top.
 */
internal fun ScrollState.tabScroll() =
    TabScroll({ value.toFloat() }) { animateScrollTo(0) }

/**
 * Connect a lazy list to a tab's header and repeat taps on its tab.
 *
 * @receiver List to scroll when a person taps an open tab.
 * @param underStatusBar Whether content draws behind system icons.
 * @return Scroll behavior with an infinite offset past item zero.
 */
internal fun LazyListState.tabScroll(underStatusBar: Boolean = false) =
    TabScroll(::headerOffset, underStatusBar) { animateScrollToItem(0) }
