package io.github.shuretokki.momiji.source

import io.github.shuretokki.momiji.plugin.TitleKind

@JvmInline
internal value class ListedKind(val kind: TitleKind?)

/**
 * Keep unknown titles distinct from titles on pages without labels.
 *
 * @receiver Kind of a listed title, or null when unknown.
 * @param filterVisible Whether this list shows its format filter.
 * @return A wrapper for any kind, or null if labels are hidden.
 */
internal fun TitleKind?.shownWhen(filterVisible: Boolean): ListedKind? =
    if (filterVisible) ListedKind(this) else null
