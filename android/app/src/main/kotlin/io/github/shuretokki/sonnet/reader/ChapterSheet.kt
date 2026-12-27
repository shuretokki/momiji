package io.github.shuretokki.sonnet.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.shuretokki.sonnet.chapters.ChapterBones
import io.github.shuretokki.sonnet.chapters.ChapterLinks
import io.github.shuretokki.sonnet.chapters.ChapterPages
import io.github.shuretokki.sonnet.chapters.ReaderChapters
import io.github.shuretokki.sonnet.design.SonnetSheet
import io.github.shuretokki.sonnet.design.pulse
import io.github.shuretokki.sonnet.sourceui.LoadState
import io.github.shuretokki.sonnet.sourceui.ProblemNotice

@Composable
internal fun ChapterSheet(
    state: ReaderState,
    actions: ReaderActions,
    onDismiss: () -> Unit
) {
    var closing by remember { mutableStateOf(false) }
    SonnetSheet(onDismiss, closing = closing) {
        ChapterChoices(state, actions) { path ->
            if (!closing) {
                closing = true
                actions.open(path)
            }
        }
    }
}

@Composable
private fun ChapterChoices(
    state: ReaderState,
    actions: ReaderActions,
    onOpen: (String) -> Unit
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
