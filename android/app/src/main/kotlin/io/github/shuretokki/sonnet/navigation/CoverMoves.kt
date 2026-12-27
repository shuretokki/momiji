package io.github.shuretokki.sonnet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.routes.NovelPage

/**
 * Remember both ends of a page change.
 *
 * Two lists can show one novel. Its cover may move only when a novel
 * page opens or closes, and stays still between lists.
 *
 * @param first Starting route before any change.
 */
internal class CoverMoves(first: NavKey) {
    private var ends by mutableStateOf(first to first)

    /**
     * Preserve a route change's origin when its top repeats.
     *
     * @param top Route now on top of this stack.
     */
    fun show(top: NavKey) {
        if (ends.second != top) ends = ends.second to top
    }

    /**
     * Check whether to allow shared covers for this route change.
     *
     * @return True if either recorded route is a novel page.
     */
    fun allowed() = ends.first is NovelPage || ends.second is NovelPage
}

/**
 * Track route changes across recomposition for shared cover motion.
 *
 * @param top Route now on top of this stack.
 * @return Stable callback that reads whether covers may move right now.
 */
@Composable
internal fun rememberCoverMoves(top: NavKey): () -> Boolean {
    val moves = remember { CoverMoves(top) }
    moves.show(top)
    return remember(moves) { moves::allowed }
}
