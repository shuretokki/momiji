package io.github.shuretokki.sonnet.chapters

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.AnchoredMenu
import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.design.MenuRow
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
    heading: NovelChapterHeading,
    count: Int,
    onBack: () -> Unit
) {
    val shown = state.pinned || state.behindBar
    val size = Modifier.onSizeChanged { state.barHeightPx = it.height }
    if (!shown) {
        ChapterBack(onBack, size.overCover().statusBarsPadding())
    }
    AnimatedVisibility(shown, enter = fadeIn(), exit = fadeOut()) {
        Row(
            size.fillMaxWidth().barFade(SonnetTheme.colors.page)
                .statusBarsPadding().padding(end = Dimens.spaceMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChapterBack(onBack)
            if (state.pinned) {
                ChapterTools(state, count, inBar = true) {
                    NovelName(heading.name, heading.author)
                }
            } else {
                NovelName(heading.name, heading.author)
            }
        }
    }
}

private val FADE_BELOW_BAR = 28.dp
private const val SOLID_PART = 0.55f
private const val BAR_ALPHA = 0.96f

private fun Modifier.barFade(page: Color) = drawBehind {
    val height = size.height + FADE_BELOW_BAR.toPx()
    drawRect(
        Brush.verticalGradient(
            0f to page,
            SOLID_PART to page.copy(alpha = BAR_ALPHA),
            1f to page.copy(alpha = 0f),
            endY = height
        ),
        size = Size(size.width, height)
    )
}

@Composable
private fun NovelName(
    name: String,
    author: String,
    modifier: Modifier = Modifier
) = Column(modifier) {
    val c = SonnetTheme.colors
    Text(
        name,
        color = c.text,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.body
    )
    if (author.isNotBlank()) {
        Text(
            author,
            color = c.action,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = SonnetTheme.text.label
        )
    }
}

@Composable
internal fun ChapterCount(text: String, modifier: Modifier = Modifier) =
    Text(
        text,
        modifier.semantics { heading() },
        color = SonnetTheme.colors.text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.heading
    )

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
    var hadFocus by remember { mutableStateOf(false) }
    LaunchedEffect(shown) {
        if (shown && state.focused) {
            val _ = req.requestFocus()
        }
    }
    SearchField(
        state.field,
        stringResource(R.string.search_chapters),
        modifier.focusRequester(req).onFocusChanged { focus ->
            // a new field reports no focus before its first request.
            if (state.pinned == inBar && (hadFocus || focus.hasFocus)) {
                state.focused = focus.hasFocus
            }
            hadFocus = focus.hasFocus
        }
    )
}

/**
 * Show search and order beside a heading, or an open search field.
 *
 * @param state List that these tools control.
 * @param count Number of chapters shown now.
 * @param modifier Modifier for this row.
 * @param inBar Whether this row sits in a pinned bar.
 * @param title Heading beside both buttons.
 */
@Composable
internal fun ChapterTools(
    state: ChapterBrowserState,
    count: Int,
    modifier: Modifier = Modifier,
    inBar: Boolean = false,
    title: @Composable () -> Unit
) = Row(
    modifier.fillMaxWidth().heightIn(min = 64.dp),
    Arrangement.spacedBy(Dimens.spaceSm),
    Alignment.CenterVertically
) {
    if (state.searching) {
        BackHandler(onBack = state::closeSearch)
        ChapterSearch(state, inBar, Modifier.weight(1f))
        TextButton(state::closeSearch) {
            Text(stringResource(R.string.plugins_cancel))
        }
    } else {
        Box(Modifier.weight(1f)) { title() }
        SonnetIconButton(
            R.drawable.ph_magnifying_glass,
            stringResource(R.string.search_chapters),
            state::openSearch
        )
        ChapterMenu(state, count)
    }
}

@Composable
private fun ChapterMenu(state: ChapterBrowserState, count: Int) =
    AnchoredMenu({ open ->
        SonnetIconButton(
            R.drawable.ph_sort_ascending,
            stringResource(R.string.chapter_order),
            open
        )
    }) { close ->
        val orders = listOf(
            R.string.oldest_first to false,
            R.string.newest_first to true
        )
        for ((label, newest) in orders) {
            MenuRow(
                stringResource(label),
                {
                    close()
                    state.sort(newest)
                },
                selected = state.newestFirst == newest
            )
        }
        HorizontalDivider(
            Modifier.padding(Dimens.spaceMd, Dimens.spaceXs)
        )
        val edges = listOf(
            R.string.first_chapter to false,
            R.string.last_chapter to true
        )
        for ((label, last) in edges) {
            MenuRow(
                stringResource(label),
                {
                    close()
                    state.jumpToEdge(count, last)
                }
            )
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
