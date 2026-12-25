package io.github.shuretokki.sonnet.novel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.chapters.ChapterLinks
import io.github.shuretokki.sonnet.chapters.NovelChapterHeading
import io.github.shuretokki.sonnet.chapters.NovelChapters
import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.design.ProblemNotice
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
internal fun NovelScreen(
    state: NovelState,
    actions: NovelActions,
    onBack: () -> Unit,
    onRead: (ChapterLink) -> Unit,
    modifier: Modifier = Modifier
) = Box(modifier.fillMaxSize()) {
    val count = state.chapters.size
    val total = state.totalPages
    val title = if (total == 1 && count > 0) {
        pluralStringResource(R.plurals.chapters, count, count)
    } else {
        stringResource(R.string.chapters_title)
    }
    NovelChapters(
        ChapterLinks(state.chapters),
        NovelChapterHeading(
            title.takeIf { state.novel != null },
            NOVEL_HEADER_COUNT,
            showEmpty = state.load is LoadState.Ready
        ),
        onRead,
        onBack
    ) {
        item { NovelBanner(state, onRead) }
        item { state.novel?.let { About(it) } }
        item { Loading(state, actions) }
        item { ChapterPages(state.page, total, actions::selectPage) }
    }
}

private const val NOVEL_HEADER_COUNT = 4

@Composable
private fun Loading(state: NovelState, actions: NovelActions) =
    when (val load = state.load) {
        LoadState.Loading -> LinearProgressIndicator(
            Modifier.fillMaxWidth().padding(Dimens.spaceMd)
        )

        is LoadState.Failed -> ProblemNotice(
            load.error,
            state.sourceName,
            actions::retry,
            actions::answerHosts
        )

        is LoadState.Ready -> Unit
    }

@Composable
internal fun ChapterPages(
    selectedPage: Int,
    totalPages: Int,
    onSelect: (Int) -> Unit
) {
    if (totalPages == 1) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = Dimens.spaceMd),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
    ) {
        items(totalPages) { index ->
            val page = index + 1
            FilterChip(
                page == selectedPage,
                { onSelect(page) },
                { Text(stringResource(R.string.chapter_page, page)) }
            )
        }
    }
}
