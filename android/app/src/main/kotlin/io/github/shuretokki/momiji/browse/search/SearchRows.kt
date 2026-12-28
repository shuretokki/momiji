package io.github.shuretokki.momiji.browse.search

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.EmptyNotice
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.keyedItems
import io.github.shuretokki.momiji.library.CoverOrigin
import io.github.shuretokki.momiji.library.EmptyKind
import io.github.shuretokki.momiji.library.KindChoice
import io.github.shuretokki.momiji.library.KindFilter
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.NovelRow
import io.github.shuretokki.momiji.library.ShelfCallbacks
import io.github.shuretokki.momiji.library.page
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.FirstStep
import io.github.shuretokki.momiji.source.ListCoverOptions
import io.github.shuretokki.momiji.source.shownWhen

private const val LIBRARY_ORIGIN = "library"

/**
 * Show filtered library and source matches for a nonempty search term.
 *
 * @param term Text in this page's search field.
 * @param state Library records and filtered results from sources.
 * @param callbacks Actions for titles, sources, and plugin setup.
 * @param origin Result group used for cover transitions.
 * @param choice Format filter, or null when hidden.
 */
internal fun LazyListScope.searchRows(
    term: String,
    state: SearchTabState,
    callbacks: SearchCallbacks,
    origin: CoverOrigin,
    choice: KindChoice?
) {
    if (choice != null) {
        item {
            KindFilter(
                choice,
                Modifier.padding(horizontal = Dimens.spaceMd)
            )
        }
    }
    val picked = choice?.picked
    val novels = state.shelf.matches(term, picked)
    libraryRows(novels, callbacks.shelf, origin, choice != null)

    val remote = state.remote.takeIf { term == it.term }
    if (choice != null &&
        shouldShowEmptyKind(picked, novels.isEmpty(), remote)
    ) {
        item { EmptyKind { choice.onPick(null) } }
    }
    if (remote != null) {
        val step =
            state.step.takeIf { picked == null && novels.isEmpty() }
        remoteRows(remote, step, callbacks, origin, choice != null)
    }
}

/**
 * Keep an empty format notice hidden while any source still searches.
 *
 * @param picked Selected kind, or null for All.
 * @param libraryEmpty Whether there are no library matches.
 * @param remote Source matches for this term, or null before submission.
 * @return True if a selected kind has no matches and no pending replies.
 */
internal fun shouldShowEmptyKind(
    picked: TitleKind?,
    libraryEmpty: Boolean,
    remote: SearchState?
): Boolean {
    if (picked == null || !libraryEmpty) return false
    return remote == null ||
        (remote.hits.isEmpty() && remote.waiting == 0)
}

private fun LazyListScope.libraryRows(
    novels: List<NovelRecord>,
    callbacks: ShelfCallbacks,
    origin: CoverOrigin,
    showKindLabels: Boolean
) {
    if (novels.isEmpty()) return
    item { SearchHeading(R.string.search_library) }
    keyedItems(novels, { it.key.toString() }) {
        val key = it.key.source.coverKey(it.key.path)
        NovelRow(
            it,
            callbacks,
            ListCoverOptions(
                key.takeIf { origin.isFrom(LIBRARY_ORIGIN) },
                it.kind.shownWhen(showKindLabels)
            )
        ) {
            origin.set(LIBRARY_ORIGIN)
            callbacks.onNovel(it.page())
        }
    }
}

private fun LazyListScope.remoteRows(
    remote: SearchState,
    step: FirstStep?,
    callbacks: SearchCallbacks,
    origin: CoverOrigin,
    showKindLabels: Boolean
) {
    if (step != null) {
        item { EmptySearch(step, callbacks.onPlugins) }
    } else {
        sourceResults(remote, callbacks, origin, showKindLabels)
    }
}

@Composable
private fun EmptySearch(step: FirstStep, onPlugins: () -> Unit) =
    EmptyNotice(
        R.drawable.ph_magnifying_glass,
        stringResource(R.string.search_empty),
        stringResource(step.note)
    ) {
        MomijiButton(stringResource(step.action), onPlugins)
    }
