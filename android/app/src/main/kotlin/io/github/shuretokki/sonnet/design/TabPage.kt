package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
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
import io.github.shuretokki.sonnet.shared.Dimens
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Keep a main tab's buttons in place while its content scrolls below.
 *
 * @param scroll Page offset reader and action to scroll to top.
 * @param modifier Layout for this page within its system insets.
 * @param frame Supplies taps that return this page to its top.
 * @param action Pinned controls at top end, or null for no controls.
 * @param content Scrolling content that starts with an empty strip.
 */
@Composable
internal fun TabPage(
    scroll: TabScroll,
    modifier: Modifier = Modifier,
    frame: TabFrame = TabFrame(),
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val edges = WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    LaunchedEffect(frame.taps, scroll) {
        frame.taps.collect { scroll.toTop() }
    }
    Box(
        modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(edges))
    ) {
        Box(Modifier.softTopEdge(scroll.offset, PageSize.strip)) {
            content()
        }
        if (action != null) {
            Box(
                Modifier.align(Alignment.TopEnd)
                    .padding(horizontal = Dimens.spaceMd)
                    .height(PageSize.strip),
                Alignment.Center
            ) {
                Box(Modifier.height(PageSize.button)) { action() }
            }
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

/** What a tab page needs to know about its scrolling content. */
internal class TabScroll(
    val offset: () -> Float,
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
 * @return Tab scroll that uses [headerOffset] and animates back to
 *     its first row.
 */
internal fun LazyListState.tabScroll() =
    TabScroll(::headerOffset) { animateScrollToItem(0) }
