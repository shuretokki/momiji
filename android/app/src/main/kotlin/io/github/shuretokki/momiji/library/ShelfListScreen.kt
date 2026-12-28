package io.github.shuretokki.momiji.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.CoverSize
import io.github.shuretokki.momiji.design.EmptyNotice
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageTitle
import io.github.shuretokki.momiji.design.PinnedPage
import io.github.shuretokki.momiji.design.PressRow
import io.github.shuretokki.momiji.design.PressRowLayout
import io.github.shuretokki.momiji.design.RowPress
import io.github.shuretokki.momiji.design.headerOffset
import io.github.shuretokki.momiji.design.keyedItems
import io.github.shuretokki.momiji.design.options
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.plugin.picture
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.Cover
import io.github.shuretokki.momiji.source.ListCoverOptions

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
    val choice = rememberKindChoice(
        kind != ShelfKind.History && shelf.hasBothKinds
    )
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
            shelfRows(novels, callbacks, choice)
        }
    }
}

private fun LazyListScope.shelfRows(
    novels: List<NovelRecord>,
    callbacks: ShelfCallbacks,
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
    val visible = novels.filter { picked.matchesKind(it.kind) }
    if (visible.isEmpty()) {
        item {
            if (choice != null && picked != null) {
                EmptyKind { choice.onPick(null) }
            } else {
                EmptyNotice(
                    R.drawable.ph_books,
                    stringResource(R.string.shelf_empty),
                    stringResource(R.string.library_empty_note)
                )
            }
        }
    }
    keyedItems(visible, { it.key.toString() }) {
        NovelRow(
            it,
            callbacks,
            ListCoverOptions(
                it.key.source.coverKey(it.key.path),
                choice != null && it.kind == TitleKind.Comic
            ),
            Modifier.animateItem()
        )
    }
}

/**
 * Show a shelf record with its cover, status, and long-press options.
 *
 * @param novel Record with display data and reading status.
 * @param callbacks Actions for opening a novel page or record options.
 * @param cover Cover transition key and label visibility.
 * @param modifier Layout for this row.
 * @param onClick Action on press, which opens this novel by default.
 */
@Composable
internal fun NovelRow(
    novel: NovelRecord,
    callbacks: ShelfCallbacks,
    cover: ListCoverOptions,
    modifier: Modifier = Modifier,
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
        cover.shareKey
    )
    Column(
        Modifier.weight(1f),
        Arrangement.spacedBy(Dimens.spaceXs)
    ) {
        Text(
            novel.name,
            color = MomijiTheme.colors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MomijiTheme.text.name
        )
        Row {
            if (cover.showComicLabel) {
                SoftNote("${stringResource(R.string.kind_comic)} · ")
            }
            RecordNote(novel)
        }
    }
    PinMark(pinned = novel.pinned)
}
