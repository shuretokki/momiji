package io.github.shuretokki.sonnet.novel

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.EntryField
import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.design.ProblemNotice
import io.github.shuretokki.sonnet.design.SonnetIconButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
internal fun NovelScreen(
    state: NovelState,
    actions: NovelActions,
    onBack: () -> Unit,
    onRead: (ChapterLink) -> Unit,
    modifier: Modifier = Modifier
) {
    var newestFirst by rememberSaveable { mutableStateOf(false) }
    val field = rememberTextFieldState()
    val shown by remember(state.chapters) {
        derivedStateOf {
            val term = field.text.toString()
            state.chapters.visibleChapters(term, newestFirst)
        }
    }
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding =
                WindowInsets.navigationBars.asPaddingValues()
        ) {
            item { NovelBanner(state, onRead) }
            state.novel?.let { novel -> item { About(novel) } }
            item { Loading(state, actions) }
            if (state.novel != null) {
                item {
                    ChapterTools(state, field, newestFirst) {
                        newestFirst = !newestFirst
                    }
                }
                item { ChapterPages(state, actions::selectPage) }
            }
            chapters(shown, onRead)
            if (shown.isEmpty() && state.load is LoadState.Ready) {
                item { NoChapters() }
            }
        }
        SonnetIconButton(
            R.drawable.ph_arrow_left,
            stringResource(R.string.back),
            onBack,
            Modifier.statusBarsPadding()
                .padding(Dimens.spaceMd, Dimens.spaceSm),
            mirrorInRtl = true
        )
    }
}

private fun LazyListScope.chapters(
    links: List<ChapterLink>,
    onRead: (ChapterLink) -> Unit
) = items(links, { it.path }) { link ->
    Column(
        Modifier.fillMaxWidth().heightIn(min = 60.dp)
            .clickable(role = Role.Button) { onRead(link) }
            .padding(Dimens.spaceMd, Dimens.spaceSm),
        Arrangement.Center
    ) {
        Text(
            link.name,
            color = SonnetTheme.colors.text,
            style = SonnetTheme.text.body
        )
        val released = link.releaseTime
        if (!released.isNullOrBlank()) {
            Text(
                released,
                color = SonnetTheme.colors.textSoft,
                style = SonnetTheme.text.note
            )
        }
    }
}

@Composable
private fun NoChapters() = Text(
    stringResource(R.string.no_chapters),
    Modifier.padding(Dimens.spaceMd),
    color = SonnetTheme.colors.textSoft,
    style = SonnetTheme.text.body
)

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
private fun ChapterTools(
    state: NovelState,
    field: TextFieldState,
    newestFirst: Boolean,
    onSort: () -> Unit
) = Column(
    Modifier.padding(Dimens.spaceMd, Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceSm)
) {
    val count = state.chapters.size
    val title = if (state.totalPages == 1 && count > 0) {
        pluralStringResource(R.plurals.chapters, count, count)
    } else {
        stringResource(R.string.chapters_title)
    }
    val order = if (newestFirst) {
        R.string.newest_first
    } else {
        R.string.oldest_first
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            Modifier.weight(1f).semantics { heading() },
            color = SonnetTheme.colors.text,
            style = SonnetTheme.text.heading
        )
        TextButton(onSort) { Text(stringResource(order)) }
    }
    EntryField(field, stringResource(R.string.search_chapters))
}

@Composable
private fun ChapterPages(state: NovelState, onSelect: (Int) -> Unit) {
    if (state.totalPages == 1) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = Dimens.spaceMd),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
    ) {
        items(state.totalPages) { index ->
            val page = index + 1
            FilterChip(
                page == state.page,
                { onSelect(page) },
                { Text(stringResource(R.string.chapter_page, page)) }
            )
        }
    }
}
