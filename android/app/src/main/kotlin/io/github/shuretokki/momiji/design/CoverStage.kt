package io.github.shuretokki.momiji.design

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Stable

/**
 * Share transition space across pages that move covers.
 *
 * @param scope Shared space for covers on both pages.
 * @param moves Whether a page change now in progress may move covers.
 */
@Stable
internal class CoverStage(
    scope: SharedTransitionScope,
    moves: () -> Boolean
) : SharedTransitionScope by scope {
    val config = object : SharedTransitionScope.SharedContentConfig {
        override val SharedTransitionScope.SharedContentState.isEnabled
            get() = moves()
    }
}
