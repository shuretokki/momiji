package io.github.shuretokki.sonnet.navigation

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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.pageFadeSpring

private val TAB_RISE = 12.dp

/** Track how much of a navigation bar shows while pages change. */
internal class BarMotion {
    private val tabs = mutableStateListOf<State<Float>>()
    private val others = mutableStateListOf<State<Float>>()

    val betweenTabs get() = others.isEmpty()

    fun shown(): Float = when {
        betweenTabs -> 1f
        else -> tabs.maxOfOrNull { it.value } ?: 0f
    }

    fun track(page: State<Float>, isTab: Boolean): () -> Unit {
        val pages = if (isTab) tabs else others
        val _ = pages.add(page)
        return { val _ = pages.remove(page) }
    }
}

@Composable
internal fun PageContent(
    bar: BarMotion,
    isTab: Boolean,
    content: @Composable () -> Unit
) {
    val nav = LocalNavAnimatedContentScope.current.transition
    val seen = nav.animateFloat({ pageFadeSpring }, "Page") {
        if (it == EnterExitState.Visible) 1f else 0f
    }
    DisposableEffect(bar, seen, isTab) {
        val stop = bar.track(seen, isTab)
        onDispose { stop() }
    }
    Box(
        Modifier.fillMaxSize().tabSwitch(nav) {
            isTab && bar.betweenTabs
        }
    ) { content() }
}

@Composable
private fun Modifier.tabSwitch(
    nav: Transition<EnterExitState>,
    active: () -> Boolean
): Modifier {
    val rise by nav.animateFloat({ pageFadeSpring }, "Tab rise") {
        if (it == EnterExitState.PreEnter) 1f else 0f
    }
    val leaving = nav.targetState == EnterExitState.PostExit
    return graphicsLayer {
        // hide a left tab at once. Two sets of text would overlap.
        alpha = if (leaving && active()) 0f else 1f
    }.background(SonnetTheme.colors.pageFill).graphicsLayer {
        if (active()) {
            alpha = 1f - rise
            translationY = TAB_RISE.toPx() * rise
        }
    }
}
