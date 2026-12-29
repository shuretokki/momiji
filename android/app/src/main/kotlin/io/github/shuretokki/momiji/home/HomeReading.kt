package io.github.shuretokki.momiji.home

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import io.github.shuretokki.momiji.library.KindChoice
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.library.filterLinks
import io.github.shuretokki.momiji.library.hasBothKinds
import io.github.shuretokki.momiji.library.matchesKind
import io.github.shuretokki.momiji.library.rememberKindChoice
import io.github.shuretokki.momiji.library.resolveLinkKind
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.plugin.source

/**
 * Describe reading shortcuts when Home uses a full-width cover.
 *
 * @property hero Featured title, or null if none matches a format.
 * @property choice Format controls, or null without both kinds.
 */
internal class HomeReading(
    val hero: NovelRecord?,
    val choice: KindChoice?
)

/**
 * Keep a format choice and find a matching title by last reading time.
 *
 * @param shelf Records that determine available formats and artwork.
 * @param list Scroll state to reset when a format changes.
 * @param enabled Whether Home uses its cover layout.
 * @return Cover and controls, or null for greeting and card layout.
 */
@Composable
internal fun rememberHomeReading(
    shelf: NovelShelf,
    list: LazyListState,
    enabled: Boolean
): HomeReading? {
    if (!enabled) return null
    val choice = rememberKindChoice(shelf.hasBothKinds)
    val pick = choice?.let {
        KindChoice(it.picked) { kind ->
            it.onPick(kind)
            list.requestScrollToItem(0)
        }
    }
    return HomeReading(shelf.latestHomeTitle(choice?.picked), pick)
}

/**
 * Report whether Home's own Continue button is on screen.
 *
 * If at least half of a Continue row is visible, report true.
 * Keep prior visibility until Home measures and after Home leaves.
 *
 * @param list Scroll state of Home's rows.
 * @param emit Receives visibility changes, or null to skip reports.
 */
@Composable
internal fun TrackContinueCard(
    list: LazyListState,
    emit: ((Boolean) -> Unit)?
) {
    if (emit == null) return
    LaunchedEffect(list, emit) {
        snapshotFlow {
            val info = list.layoutInfo
            if (info.viewportSize.height == 0) return@snapshotFlow null
            info.visibleItemsInfo.any { row ->
                val key = row.key as? String
                val top = maxOf(row.offset, info.viewportStartOffset)
                val end = minOf(
                    row.offset + row.size,
                    info.viewportEndOffset
                )
                key?.startsWith("continue:") == true && row.size > 0 &&
                    (end - top) * 2 >= row.size
            }
        }.collect { if (it != null) emit(it) }
    }
}

/**
 * Keep matching Home titles in their original order.
 *
 * @receiver Full Home state, including both formats and source notices.
 * @param kind Selected format, or null to keep every title.
 * @return Home state with matching titles and all source notices.
 */
internal fun HomeState.forKind(kind: TitleKind?): HomeState {
    val mixed = suggestions.mixed.mapNotNull { offer ->
        val found = shelf.resolveLinkKind(offer.link, offer.source)
        if (kind.matchesKind(found)) {
            offer.copy(link = offer.link.copy(kind = found))
        } else {
            null
        }
    }
    val rails = suggestions.rails.mapNotNull {
        val links = shelf.filterLinks(it.novels, it.plugin.source, kind)
        if (links.isEmpty()) null else it.copy(novels = links)
    }
    return copy(
        shelf = shelf.copy(
            novels = shelf.novels.filter { kind.matchesKind(it.kind) }
        ),
        suggestions = Suggestions(mixed, rails)
    )
}
