package io.github.shuretokki.momiji.source

/**
 * Control cover transitions and labels for one title in a list.
 *
 * @property shareKey Transition key, or null for a standalone cover.
 * @property shownKind Kind to label, or null when labels are hidden.
 * @property loadingColor Opaque ARGB fill, or null for default fill.
 */
internal data class ListCoverOptions(
    val shareKey: String? = null,
    val shownKind: ListedKind? = null,
    val loadingColor: Int? = null
)
