package io.github.shuretokki.momiji.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.TitleKind

/**
 * Pass a format choice to a list without sharing mutable state.
 *
 * @property picked Selected kind, or null for All.
 * @property onPick Action that updates a page's selected kind.
 */
@Immutable
internal class KindChoice(
    val picked: TitleKind?,
    val onPick: (TitleKind?) -> Unit
)

internal object TitleKinds {
    val known = listOf(TitleKind.Novel, TitleKind.Comic)
    val choices = listOf(null) + known
}

internal val NovelShelf.hasBothKinds: Boolean
    get() = TitleKinds.known.all { kind ->
        novels.any { it.kept && it.kind == kind }
    }

/**
 * Resolve a title's kind before requesting details for that title.
 *
 * @param link Listed title with an optional kind and plugin default.
 * @param source Plugin that serves this title.
 * @return First available kind from this link, its record, its default,
 *     or [NovelShelf.sourceKind].
 */
internal fun NovelShelf.resolveLinkKind(
    link: NovelLink,
    source: SourceKey
): TitleKind = link.kind ?: find(NovelKey(source, link.path))?.knownKind
    ?: link.defaultKind ?: sourceKind(source)

/**
 * Decide whether All or a specific kind includes a title.
 *
 * @receiver Selected kind, or null for All.
 * @param kind Kind of this title.
 * @return True for All or a matching known kind.
 */
internal fun TitleKind?.matchesKind(kind: TitleKind) =
    this == null || this == kind

/**
 * Resolve kinds and keep matching links in their original order.
 *
 * @param links Titles from one catalog or search result group.
 * @param source Plugin that serves these titles.
 * @param picked Selected kind, or null for All.
 * @return Matching links with resolved kinds, or an empty list.
 */
internal fun NovelShelf.filterLinks(
    links: List<NovelLink>,
    source: SourceKey,
    picked: TitleKind?
) = links.mapNotNull { link ->
    val kind = resolveLinkKind(link, source)
    if (picked.matchesKind(kind)) link.copy(kind = kind) else null
}

/**
 * Keep a page's choice while its format filter is available.
 *
 * @param shown Whether saved or started titles include both kinds.
 * @return Choice that starts at All, or null if this filter is hidden.
 */
@Composable
internal fun rememberKindChoice(shown: Boolean): KindChoice? {
    if (!shown) return null
    val choice = rememberSaveable { mutableStateOf<TitleKind?>(null) }
    return KindChoice(choice.value) { choice.value = it }
}
