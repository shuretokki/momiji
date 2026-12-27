package io.github.shuretokki.sonnet.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.CoverSize
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.PageTitle
import io.github.shuretokki.sonnet.design.PinnedPage
import io.github.shuretokki.sonnet.design.PressRow
import io.github.shuretokki.sonnet.design.PressRowLayout
import io.github.shuretokki.sonnet.design.RowPress
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.headerOffset
import io.github.shuretokki.sonnet.design.keyedItems
import io.github.shuretokki.sonnet.design.options
import io.github.shuretokki.sonnet.plugin.picture
import io.github.shuretokki.sonnet.shared.Dimens
import io.github.shuretokki.sonnet.source.Cover

/**
 * Show a full shelf list with a back button and an empty state.
 *
 * @param kind Shelf to show and name in this page's header.
 * @param shelf Library snapshot to select novels from.
 * @param today Local date as days since January 1, 1970, for ranking.
 * @param callbacks Actions for opening novel pages and record options.
 * @param onBack Action to leave this list.
 */
@Composable
internal fun ShelfListScreen(
    kind: ShelfKind,
    shelf: NovelShelf,
    today: Long,
    callbacks: ShelfCallbacks,
    onBack: () -> Unit
) {
    val novels = kind.pick(shelf, today)
    val list = rememberLazyListState()
    val title = stringResource(kind.title)
    PinnedPage(title, onBack, { list.headerOffset() }) { top ->
        LazyColumn(
            Modifier.fillMaxSize(),
            list,
            PaddingValues(bottom = Dimens.spaceMd)
        ) {
            item {
                PageTitle(
                    title,
                    top.padding(horizontal = Dimens.spaceMd)
                )
            }
            if (novels.isEmpty()) {
                item {
                    EmptyNotice(
                        R.drawable.ph_books,
                        stringResource(R.string.shelf_empty),
                        stringResource(R.string.library_empty_note)
                    )
                }
            }
            keyedItems(novels, { it.key.toString() }) {
                NovelRow(it, callbacks, Modifier.animateItem())
            }
        }
    }
}

/**
 * Show a shelf record with its cover, status, and long-press options.
 *
 * @param novel Record with display data and reading status.
 * @param callbacks Actions for opening a novel page or record options.
 * @param modifier Layout for this row.
 * @param shares Whether this cover can move into its novel page.
 * @param onClick Action on press, which opens this novel by default.
 */
@Composable
internal fun NovelRow(
    novel: NovelRecord,
    callbacks: ShelfCallbacks,
    modifier: Modifier = Modifier,
    shares: Boolean = true,
    onClick: () -> Unit = { callbacks.onNovel(novel.page()) }
) = PressRow(
    onClick,
    modifier,
    PressRowLayout(gap = Dimens.spaceTile),
    RowPress(hold = options { callbacks.onHold(novel) })
) {
    val source = novel.key.source
    Cover(
        novel.cover.picture(source),
        novel.name,
        Modifier.width(CoverSize.line),
        source.coverKey(novel.key.path).takeIf { shares }
    )
    Column(
        Modifier.weight(1f),
        Arrangement.spacedBy(Dimens.spaceXs)
    ) {
        Text(
            novel.name,
            color = SonnetTheme.colors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = SonnetTheme.text.name
        )
        RecordNote(novel)
    }
    PinMark(pinned = novel.pinned)
}
