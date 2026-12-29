package io.github.shuretokki.momiji.chapters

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.AnchoredMenu
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.ButtonSize
import io.github.shuretokki.momiji.design.MenuRow
import io.github.shuretokki.momiji.design.MenuRows
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiDivider
import io.github.shuretokki.momiji.design.MomijiIconButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageBack
import io.github.shuretokki.momiji.design.PageSize
import io.github.shuretokki.momiji.design.RowSize
import io.github.shuretokki.momiji.design.SearchField
import io.github.shuretokki.momiji.design.menuFadeSpring
import io.github.shuretokki.momiji.design.overCover
import io.github.shuretokki.momiji.design.softBar
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Keep Back visible as a reader scrolls past a novel's cover.
 *
 * Show novel details when cover text reaches this bar. Add search
 * and order controls once its chapter heading scrolls under this bar.
 *
 * @param state Scroll and search state. Receives bar height in pixels.
 * @param heading Novel name, author, and chapter heading position.
 * @param count Number of chapters after filtering.
 * @param onBack Action when a reader taps Back.
 */
@Composable
internal fun ChapterBar(
    state: ChapterBrowserState,
    heading: NovelChapterHeading,
    count: Int,
    onBack: () -> Unit
) {
    val shown = state.pinned || state.behindBar
    val size = Modifier.onSizeChanged { state.barHeightPx = it.height }
    AnimatedVisibility(
        shown,
        enter = fadeIn(menuFadeSpring),
        exit = fadeOut(menuFadeSpring)
    ) {
        Row(
            Modifier.softBar(MomijiTheme.colors.page).then(size)
                .fillMaxWidth().statusBarsPadding()
                .heightIn(min = PageSize.strip)
                .padding(start = NAME_START, end = Dimens.spaceMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.pinned) {
                ChapterTools(state, count, inBar = true) {
                    NovelName(heading.name, heading.author)
                }
            } else {
                NovelName(heading.name, heading.author)
            }
        }
    }
    // one button stays through this change. a second one would blink.
    val back = if (shown) Modifier else size
    val layer = if (heading.fromHomeCover) back else back.overCover()
    PageBack(onBack, layer.statusBarsPadding())
}

/** Room for Back, then a gap. */
private val NAME_START =
    Dimens.spaceMd + PageSize.button + Dimens.spaceSm

@Composable
private fun NovelName(
    name: String,
    author: String,
    modifier: Modifier = Modifier
) = Column(modifier) {
    val c = MomijiTheme.colors
    Text(
        name,
        color = c.text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MomijiTheme.text.name
    )
    if (author.isNotBlank()) {
        Text(
            author,
            color = c.action,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MomijiTheme.text.label
        )
    }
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
    modifier.fillMaxWidth()
        .heightIn(min = if (inBar) PageSize.strip else RowSize.tall),
    Arrangement.spacedBy(Dimens.spaceSm),
    Alignment.CenterVertically
) {
    if (state.searching) {
        BackHandler(onBack = state::closeSearch)
        ChapterSearch(state, inBar, Modifier.weight(1f))
        MomijiButton(
            stringResource(R.string.plugins_cancel),
            state::closeSearch,
            look = ButtonLook.Plain,
            size = ButtonSize.Compact
        )
    } else {
        Box(Modifier.weight(1f)) { title() }
        MomijiIconButton(
            R.drawable.solar_magnifier,
            stringResource(R.string.search_chapters),
            state::openSearch
        )
        ChapterMenu(state, count)
    }
}

@Composable
private fun ChapterSearch(
    state: ChapterBrowserState,
    inBar: Boolean,
    modifier: Modifier = Modifier
) {
    val req = remember { FocusRequester() }
    val shown = state.pinned == inBar
    var hadFocus by remember { mutableStateOf(false) }
    SideEffect(shown) {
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

@Composable
private fun ChapterMenu(state: ChapterBrowserState, count: Int) {
    val title = stringResource(R.string.chapter_order)
    AnchoredMenu({ open ->
        MomijiIconButton(
            R.drawable.solar_sort_from_bottom_to_top,
            title,
            open
        )
    }, title = title) { close ->
        val orders = listOf(
            R.string.oldest_first to false,
            R.string.newest_first to true
        )
        MenuRows(orders) { (label, newest) ->
            MenuRow(
                stringResource(label),
                {
                    close()
                    state.sort(newest)
                },
                selected = state.newestFirst == newest
            )
        }
        MomijiDivider(Modifier.padding(Dimens.spaceMd, Dimens.spaceXs))
        val edges = listOf(
            R.string.first_chapter to false,
            R.string.last_chapter to true
        )
        MenuRows(edges) { (label, last) ->
            MenuRow(
                stringResource(label),
                {
                    close()
                    state.jumpToEdge(count, last)
                }
            )
        }
    }
}

/**
 * Mark a one-line chapter label as an accessibility heading.
 *
 * @param text Label to display, such as a chapter count.
 * @param modifier Layout for this heading.
 */
@Composable
internal fun ChapterCount(text: String, modifier: Modifier = Modifier) =
    Text(
        text,
        modifier.semantics { heading() },
        color = MomijiTheme.colors.text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MomijiTheme.text.heading
    )
