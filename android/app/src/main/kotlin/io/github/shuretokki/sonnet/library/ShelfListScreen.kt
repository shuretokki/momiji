package io.github.shuretokki.sonnet.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.CoverSize
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.Hold
import io.github.shuretokki.sonnet.design.PageTitle
import io.github.shuretokki.sonnet.design.PinnedPage
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.headerOffset
import io.github.shuretokki.sonnet.design.keyedItems
import io.github.shuretokki.sonnet.design.pressRow
import io.github.shuretokki.sonnet.plugin.picture
import io.github.shuretokki.sonnet.shared.Dimens
import io.github.shuretokki.sonnet.sourceui.Cover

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

@Composable
private fun NovelRow(
    novel: NovelRecord,
    callbacks: ShelfCallbacks,
    modifier: Modifier = Modifier
) = Row(
    modifier.fillMaxWidth().pressRow(
        hold = Hold(stringResource(R.string.options)) {
            callbacks.onHold(novel)
        }
    ) {
        callbacks.onNovel(novel.page())
    }.padding(Dimens.spaceMd, Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceTile),
    Alignment.CenterVertically
) {
    val source = novel.key.source
    Cover(
        novel.cover.picture(source),
        novel.name,
        Modifier.width(CoverSize.line),
        source.coverKey(novel.key.path)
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
    if (novel.pinned) PinMark()
}
