package io.github.shuretokki.momiji.navigation

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import io.github.shuretokki.momiji.design.LocalSharedCover
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.dockFadeSpring
import io.github.shuretokki.momiji.design.dockSpring
import io.github.shuretokki.momiji.design.pageMoveSpring
import io.github.shuretokki.momiji.novel.supportsBlurEffect
import io.github.shuretokki.momiji.novel.transitionBlur
import io.github.shuretokki.momiji.routes.NovelPage

/** Track how much of a navigation bar shows while pages change. */
internal class BarMotion {
    private val tabs = mutableStateListOf<State<Float>>()
    private val others = mutableStateListOf<State<Float>>()
    private var ends by mutableStateOf<Pair<NavKey?, NavKey?>>(
        null to null
    )

    val betweenTabs get() = others.isEmpty()

    /**
     * Track a cover return even before its opening scene settles.
     */
    val closingCover: Boolean
        get() = isCoverReturn(ends.first, ends.second)

    val novelUnderlay: NavKey?
        get() {
            val (from, to) = ends
            val pop = from is NovelPage
            val page = if (pop) to else from
            val novel = if (pop) from else to
            return page.takeIf {
                novel is NovelPage && isFadeMotion(from, to, pop) &&
                    !isFeaturedHomeMotion(page, novel)
            }
        }

    /**
     * Keep both ends of a route change to find a novel page's underlay.
     *
     * @param top Top route after navigation.
     * @param below Route a Back gesture would reveal, or null at root.
     */
    fun recordTopPage(top: NavKey, below: NavKey?) {
        if (top is NovelPage) {
            ends = below to top
        } else if (ends.second != top) {
            ends = ends.second to top
        }
    }

    /**
     * Match dock visibility to tab presence across page changes.
     *
     * @return Visible fraction. Use 1 between tabs, or zero when a
     *     non-tab page is present and no tab is visible.
     */
    fun shown(): Float = when {
        betweenTabs -> 1f
        else -> tabs.maxOfOrNull { it.value } ?: 0f
    }

    /**
     * Include a page in navigation bar motion until its content leaves.
     *
     * @param page Animated visibility from 0 hidden to 1 fully shown.
     * @param isTab Whether this page is one of Momiji's main tabs.
     * @return Cleanup action to call when this page leaves composition.
     */
    fun track(page: State<Float>, isTab: Boolean): () -> Unit {
        val pages = if (isTab) tabs else others
        val _ = pages.add(page)
        return { val _ = pages.remove(page) }
    }
}

/**
 * Connect a route's content to tab and shared cover transitions.
 *
 * @param bar Tracker that receives this page's visibility.
 * @param isTab Whether to treat this page as a main tab.
 * @param blurUnderlay Whether this page can blur behind a moving cover.
 * @param content Page content to place inside its navigation entry.
 */
@Composable
internal fun PageContent(
    bar: BarMotion,
    isTab: Boolean,
    blurUnderlay: Boolean,
    content: @Composable () -> Unit
) {
    val nav = LocalNavAnimatedContentScope.current.transition
    val seen = nav.animateFloat({ pageMoveSpring }, "Page") {
        if (it == EnterExitState.Visible) 1f else 0f
    }
    DisposableEffect(bar, seen, isTab) {
        val stop = bar.track(seen, isTab)
        onDispose { stop() }
    }
    val mod = Modifier.fillMaxSize()
        .tabSwitch(nav) { isTab && bar.betweenTabs }
        .underlayBlur(nav, blurUnderlay)
    Box(mod) { content() }
}

private val TAB_RISE = 12.dp

@Composable
private fun Modifier.tabSwitch(
    nav: Transition<EnterExitState>,
    active: () -> Boolean
): Modifier {
    val move by nav.animateFloat({ dockSpring }, "Tab rise") {
        tabProgress(it)
    }
    val seen by nav.animateFloat({ dockFadeSpring }, "Tab fade") {
        tabProgress(it)
    }
    val leaving = nav.targetState == EnterExitState.PostExit
    return graphicsLayer {
        // hide a left tab at once. Two sets of text would overlap.
        alpha = if (leaving && active()) 0f else 1f
    }.background(MomijiTheme.colors.page).graphicsLayer {
        if (active()) {
            alpha = seen
            translationY = TAB_RISE.toPx() * (1f - move)
        }
    }
}

private fun tabProgress(state: EnterExitState) =
    if (state == EnterExitState.PreEnter) 0f else 1f

private val UNDERLAY_BLUR_RADIUS = 16.dp

@Composable
private fun Modifier.underlayBlur(
    nav: Transition<EnterExitState>,
    active: Boolean
): Modifier {
    val cover = LocalSharedCover.current
    if (cover == null || !active || !supportsBlurEffect) return this
    val ratio by nav.animateFloat(
        { pageMoveSpring },
        "Novel underlay"
    ) { if (it == EnterExitState.Visible) 0f else 1f }
    val back = nav.targetState == EnterExitState.Visible
    return graphicsLayer {
        val shown = back || ratio < 1f
        renderEffect = if (shown && cover.isTransitionActive) {
            transitionBlur(
                UNDERLAY_BLUR_RADIUS.toPx() * ratio,
                TileMode.Clamp
            )
        } else {
            null
        }
    }
}
