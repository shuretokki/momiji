package io.github.shuretokki.sonnet.chapters

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.design.ProblemNotice
import io.github.shuretokki.sonnet.design.SearchField
import io.github.shuretokki.sonnet.design.SonnetIconButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.overCover
import io.github.shuretokki.sonnet.novel.ChapterPages
import io.github.shuretokki.sonnet.reader.ReaderActions
import io.github.shuretokki.sonnet.reader.ReaderState
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
internal fun ChapterBar(
    state: ChapterBrowserState,
    onBack: () -> Unit
) {
    val shown = state.pinned
    val size = Modifier.onSizeChanged { state.barHeightPx = it.height }
    if (!shown) {
        ChapterBack(onBack, size.overCover().statusBarsPadding())
    }
    AnimatedVisibility(shown, enter = fadeIn(), exit = fadeOut()) {
        Row(
            size.background(SonnetTheme.colors.page)
                .statusBarsPadding(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChapterBack(onBack)
            ChapterSearch(state, inBar = true, Modifier.weight(1f))
            ChapterSort(state.newestFirst, state::toggleSort)
        }
    }
}

@Composable
private fun ChapterBack(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) = SonnetIconButton(
    R.drawable.ph_arrow_left,
    stringResource(R.string.back),
    onBack,
    modifier.padding(Dimens.spaceSm),
    mirrorInRtl = true
)

@Composable
private fun ChapterSearch(
    state: ChapterBrowserState,
    inBar: Boolean,
    modifier: Modifier = Modifier
) {
    val req = remember { FocusRequester() }
    val shown = state.pinned == inBar
    LaunchedEffect(shown) {
        if (shown && state.focused) {
            val _ = req.requestFocus()
        }
    }
    SearchField(
        state.field,
        stringResource(R.string.search_chapters),
        modifier.focusRequester(req).onFocusChanged { focus ->
            if (state.pinned == inBar) state.focused = focus.hasFocus
        }
    )
}

@Composable
private fun ChapterSort(
    newest: Boolean,
    onSort: () -> Unit,
    modifier: Modifier = Modifier
) = TextButton(onSort, modifier) {
    val order =
        if (newest) R.string.newest_first else R.string.oldest_first
    Text(stringResource(order))
}

@Composable
internal fun ChapterTools(
    title: String?,
    state: ChapterBrowserState,
    shown: ChapterLinks,
    modifier: Modifier = Modifier
) = Column(
    modifier.fillMaxWidth()
        .padding(horizontal = Dimens.spaceMd)
) {
    title?.let {
        Text(
            it,
            Modifier.padding(vertical = Dimens.spaceSm),
            style = SonnetTheme.text.heading
        )
    }
    ChapterSearch(state, inBar = false)
    val count = shown.links.size
    val ready = count > 0
    Row {
        ChapterSort(
            state.newestFirst,
            state::toggleSort,
            Modifier.weight(1f)
        )
        TextButton(
            { state.jumpToEdge(count, false) },
            Modifier.weight(1f),
            ready
        ) { Text(stringResource(R.string.first_chapter)) }
        TextButton(
            { state.jumpToEdge(count, true) },
            Modifier.weight(1f),
            ready
        ) { Text(stringResource(R.string.last_chapter)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChapterSheet(
    state: ReaderState,
    actions: ReaderActions,
    onDismiss: () -> Unit
) = ModalBottomSheet(
    onDismiss,
    sheetState = rememberBottomSheetState(
        SheetValue.Hidden,
        setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
) {
    ChapterPages(
        state.list.page,
        state.list.totalPages,
        actions::showListPage
    )
    when (val load = state.listLoad) {
        LoadState.Loading -> LinearProgressIndicator(
            Modifier.fillMaxWidth().padding(Dimens.spaceMd)
        )

        is LoadState.Failed -> ProblemNotice(
            load.error,
            state.sourceName,
            actions::retry,
            actions::answerHosts
        )

        is LoadState.Ready -> ReaderChapters(
            ChapterLinks(state.list.chapters),
            state.path
        ) { link ->
            actions.open(link.path)
            onDismiss()
        }
    }
}
