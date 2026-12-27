package io.github.shuretokki.sonnet.reader

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.shuretokki.sonnet.chapters.ChapterBones
import io.github.shuretokki.sonnet.chapters.ChapterLinks
import io.github.shuretokki.sonnet.chapters.ChapterPages
import io.github.shuretokki.sonnet.chapters.ReaderChapters
import io.github.shuretokki.sonnet.design.SonnetSheet
import io.github.shuretokki.sonnet.design.pulse
import io.github.shuretokki.sonnet.plugin.ChapterPath
import io.github.shuretokki.sonnet.source.LoadState
import io.github.shuretokki.sonnet.source.ProblemNotice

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
) = SonnetSheet(onDismiss) { end ->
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
