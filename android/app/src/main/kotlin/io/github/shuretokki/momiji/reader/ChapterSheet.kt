package io.github.shuretokki.momiji.reader

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.shuretokki.momiji.chapters.ChapterBones
import io.github.shuretokki.momiji.chapters.ChapterLinks
import io.github.shuretokki.momiji.chapters.ChapterPages
import io.github.shuretokki.momiji.chapters.ReaderChapters
import io.github.shuretokki.momiji.design.MomijiSheet
import io.github.shuretokki.momiji.design.pulse
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.source.LoadState
import io.github.shuretokki.momiji.source.ProblemNotice

/**
 * Offer a paged chapter list that closes before opening a choice.
 *
 * @param state Loaded list, active chapter, and finished chapters.
 * @param actions Loads list pages, handles errors, and opens choices.
 * @param onDismiss Closes this sheet when dismissed.
 */
@Composable
internal fun ChapterSheet(
    state: ReaderState,
    actions: ReaderActions,
    onDismiss: () -> Unit
) = MomijiSheet(onDismiss) { end ->
    ChapterChoices(state, actions) { path ->
        end { actions.open(path) }
    }
}

@Composable
private fun ChapterChoices(
    state: ReaderState,
    actions: ReaderActions,
    onOpen: (ChapterPath) -> Unit
) {
    ChapterPages(
        state.list.page,
        state.list.totalPages,
        actions::showListPage
    )
    when (val load = state.listLoad) {
        LoadState.Loading -> ChapterBones(Modifier.pulse())

        is LoadState.Failed -> ProblemNotice(
            load.error,
            state.sourceName,
            actions::retry,
            actions::answerHosts
        )

        is LoadState.Ready -> ReaderChapters(
            ChapterLinks(
                state.list.chapters,
                state.finished,
                state.path
            )
        ) { onOpen(it.path) }
    }
}
