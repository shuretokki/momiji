package io.github.shuretokki.momiji.source

/**
 * Control cover transitions and labels for one title in a list.
 *
 * @property shareKey Transition key, or null for a standalone cover.
 * @property shownKind Kind to label, or null when labels are hidden.
 */
internal data class ListCoverOptions(
    val shareKey: String? = null,
    val shownKind: ListedKind? = null
)
