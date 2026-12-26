package io.github.shuretokki.sonnet.design

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Stable

/**
 * Space that covers travel in.
 *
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
