package io.github.shuretokki.sonnet.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.MotionDurationScale
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.design.CoverStage
import io.github.shuretokki.sonnet.design.LocalSharedCover
import io.github.shuretokki.sonnet.design.Timing
import io.github.shuretokki.sonnet.design.timedFade
import io.github.shuretokki.sonnet.routes.NovelPage
import io.github.shuretokki.sonnet.routes.SourcePage

internal const val ROUTE_KEY = "sonnet.route"

internal val NavEntry<*>.route get() = metadata[ROUTE_KEY]

private val Any?.isShelf
    get() = this == Home || this == Library || this is ShelfPage

/** Whether a cover or a chapter opens in place, without a slide. */
internal fun isFadeMotion(from: Any?, to: Any?, pop: Boolean): Boolean {
    val lower = if (pop) to else from
    val upper = if (pop) from else to
    return when (upper) {
        is NovelPage ->
            lower.isShelf || lower is SearchPage ||
                (lower as? SourcePage)?.source == upper.source

        is ReadPage ->
            lower.isShelf ||
                (lower as? NovelPage)?.source == upper.novel.source

        else -> false
    }
}

internal fun AnimatedContentTransitionScope<*>.routeFade(
    pop: Boolean
): ContentTransform {
    val fade = timedFade(
        if (pop) Timing.PAGE_LEAVE_MS else Timing.PAGE_FADE_MS
    )
    return if (pop) {
        EnterTransition.None togetherWith fadeOut(fade)
    } else {
        fadeIn(fade) togetherWith
            ExitTransition.KeepUntilTransitionsFinished
    }
}

@Composable
internal fun CoverTransitions(
    top: NavKey,
    content: @Composable () -> Unit
) {
    val ctx = rememberCoroutineScope().coroutineContext
    val scale = ctx[MotionDurationScale]
    val moves = rememberCoverMoves(top)
    SharedTransitionLayout {
        val stage = remember(this, moves) { CoverStage(this, moves) }
        val still = scale?.scaleFactor == 0f
        CompositionLocalProvider(
            LocalSharedCover provides stage.takeUnless { still },
            content = content
        )
    }
}
