package io.github.shuretokki.momiji.navigation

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
import io.github.shuretokki.momiji.design.CoverStage
import io.github.shuretokki.momiji.design.LocalSharedCover
import io.github.shuretokki.momiji.design.Timing
import io.github.shuretokki.momiji.design.pageMoveSpring
import io.github.shuretokki.momiji.design.timedFade
import io.github.shuretokki.momiji.routes.NovelPage
import io.github.shuretokki.momiji.routes.SourcePage

/**
 * Choose whether a novel or reader opens or closes without a slide.
 *
 * @param from Route being left, or null if its metadata has no route.
 * @param to Route coming into view, or null if metadata has no route.
 * @param pop Whether this change goes back to a lower route.
 * @return True between a shelf and a novel or reader, or between Search
 *     and a novel. Also true for a novel and its source catalog, or
 *     for a novel and a reader on that source.
 */
internal fun isFadeMotion(from: Any?, to: Any?, pop: Boolean): Boolean {
    val lower = if (pop) to else from
    val upper = if (pop) from else to
    return when (upper) {
        is NovelPage ->
            lower.isShelf || lower == Search ||
                (lower as? SourcePage)?.source == upper.source

        is ReadPage ->
            lower.isShelf ||
                (lower as? NovelPage)?.source == upper.novel.source

        else -> false
    }
}

private val Any?.isShelf
    get() = this == Home || this == Library || this is ShelfPage

/**
 * Identify cover returns independently of navigation phase.
 *
 * @param top Page being closed, or null before navigation.
 * @param below Page behind it, or null at root.
 * @return True for a title returning to its shelf or catalog.
 */
internal fun isCoverReturn(top: Any?, below: Any?) =
    top is NovelPage && isFadeMotion(top, below, pop = true)

/**
 * Identify navigation between Home and details opened from Home artwork.
 *
 * @param lower Route closer to stack root.
 * @param upper Route farther from stack root.
 * @return True if Home is below details opened from Home artwork.
 */
internal fun isFeaturedHomeMotion(lower: Any?, upper: Any?) =
    lower == Home && (upper as? NovelPage)?.fromHomeCover == true

/**
 * Fade an upper page in place while its lower page stays in view.
 *
 * @param pop True to fade out a closing upper page.
 * @param cover True for a title opening or returning to its cover.
 * @return Enter and exit motion for this route change.
 */
internal fun AnimatedContentTransitionScope<*>.routeFade(
    pop: Boolean,
    cover: Boolean
): ContentTransform {
    val fade = if (cover) {
        pageMoveSpring
    } else {
        timedFade(
            if (pop) Timing.PAGE_LEAVE_MS else Timing.PAGE_FADE_MS
        )
    }
    return if (pop) {
        EnterTransition.None togetherWith fadeOut(fade)
    } else {
        fadeIn(fade) togetherWith
            ExitTransition.KeepUntilTransitionsFinished
    }
}

/**
 * Let matching covers move when a novel page opens or closes.
 *
 * Skip shared covers when Android's animation scale is zero.
 *
 * @param top Route now on top of this stack.
 * @param content Navigation content that can draw shared covers.
 */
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

internal const val ROUTE_KEY = "momiji.route"

internal val NavEntry<*>.route get() = metadata[ROUTE_KEY]
