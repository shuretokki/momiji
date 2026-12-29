package io.github.shuretokki.momiji.source

import io.github.shuretokki.momiji.plugin.TitleKind

/**
 * Supply cover options and a label format for one title.
 *
 * @property shareKey Transition key, or null for a standalone cover.
 * @property loadingColor Opaque ARGB fill, or null for default fill.
 * @property kind Resolved format for a shelf tile. Defaults to Novel.
 */
internal data class ListCoverOptions(
    val shareKey: String? = null,
    val loadingColor: Int? = null,
    val kind: TitleKind = TitleKind.Novel
)
