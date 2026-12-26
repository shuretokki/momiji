package io.github.shuretokki.sonnet.library

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.Cover
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.PageHeader
import io.github.shuretokki.sonnet.design.SonnetIconButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.pressFeedback
import io.github.shuretokki.sonnet.home.PinMark
import io.github.shuretokki.sonnet.plugin.picture
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
internal fun ShelfListScreen(
    kind: ShelfKind,
    shelf: NovelShelf,
    today: Long,
    callbacks: ShelfCallbacks,
    onBack: () -> Unit
) = LazyColumn(
    Modifier.fillMaxSize().safeDrawingPadding(),
    contentPadding = PaddingValues(bottom = Dimens.spaceMd)
) {
    val novels = kind.pick(shelf, today)
    item {
        PageHeader(
            stringResource(kind.title),
            Modifier.padding(horizontal = Dimens.spaceMd)
        ) {
            SonnetIconButton(
                R.drawable.ph_arrow_left,
                stringResource(R.string.back),
                onBack,
                mirrorInRtl = true
            )
        }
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
    items(novels, { it.key.toString() }) {
        NovelRow(it, callbacks, Modifier.animateItem())
    }
}

@Composable
private fun NovelRow(
    novel: NovelRecord,
    callbacks: ShelfCallbacks,
    modifier: Modifier = Modifier
) = Row(
    modifier.fillMaxWidth().combinedClickable(
        role = Role.Button,
        onLongClickLabel = stringResource(R.string.options),
        onLongClick = { callbacks.onHold(novel) },
        onClick = { callbacks.onNovel(novel.page()) }
    ).pressFeedback().padding(Dimens.spaceMd, Dimens.spaceSm),
    Arrangement.spacedBy(14.dp),
    Alignment.CenterVertically
) {
    val source = novel.key.source
    Cover(
        novel.cover.picture(source),
        novel.name,
        Modifier.width(48.dp),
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
            style = SonnetTheme.text.body
        )
        RecordNote(novel)
    }
    if (novel.pinned) PinMark()
}
