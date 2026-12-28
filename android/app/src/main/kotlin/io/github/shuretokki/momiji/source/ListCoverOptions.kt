package io.github.shuretokki.momiji.source

/**
 * Control cover transitions and labels for one title in a list.
 *
 * @property shareKey Transition key, or null for a standalone cover.
 * @property showComicLabel Whether to mark this title as a comic.
 */
internal data class ListCoverOptions(
    val shareKey: String? = null,
    val showComicLabel: Boolean = false
)
