package io.github.shuretokki.sonnet

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.PageHeader
import io.github.shuretokki.sonnet.design.SettingsGroup
import io.github.shuretokki.sonnet.design.SettingsRow
import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.library.RecordNote
import io.github.shuretokki.sonnet.library.ShelfCallbacks
import io.github.shuretokki.sonnet.library.ShelfHeading
import io.github.shuretokki.sonnet.library.ShelfKind
import io.github.shuretokki.sonnet.library.ShelfRow
import io.github.shuretokki.sonnet.library.ShelfTile
import io.github.shuretokki.sonnet.library.page
import io.github.shuretokki.sonnet.shared.Dimens

private const val SHELF_SIZE = 12

@Composable
internal fun LibraryScreen(
    shelf: NovelShelf,
    today: Long,
    callbacks: ShelfCallbacks,
    onBrowse: () -> Unit,
    bottomPadding: Dp = 0.dp
) {
    val edges = WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    LazyColumn(
        Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(edges)),
        contentPadding =
            PaddingValues(bottom = bottomPadding + Dimens.spaceSm)
    ) {
        item {
            PageHeader(
                stringResource(R.string.library),
                Modifier.padding(horizontal = Dimens.spaceMd)
            )
        }
        if (shelf.novels.isEmpty()) {
            item { EmptyLibrary(onBrowse) }
        } else {
            item { LibraryLists(shelf, callbacks) }
        }
        items(
            listOf(ShelfKind.Reading, ShelfKind.New, ShelfKind.Unread)
        ) {
            LibraryShelf(it, shelf, today, callbacks)
        }
    }
}

@Composable
private fun LibraryLists(shelf: NovelShelf, callbacks: ShelfCallbacks) =
    SettingsGroup(Modifier.padding(horizontal = Dimens.spaceMd)) {
        ListRow(
            R.drawable.ph_books,
            ShelfKind.All,
            shelf.saved.size,
            callbacks
        )
        ListRow(
            R.drawable.ph_clock_counter_clockwise,
            ShelfKind.History,
            shelf.history.size,
            callbacks
        )
    }

@Composable
private fun ListRow(
    @DrawableRes icon: Int,
    kind: ShelfKind,
    count: Int,
    callbacks: ShelfCallbacks
) = SettingsRow(
    icon,
    stringResource(kind.title),
    { callbacks.onList(kind) },
    note = count.toString()
)

@Composable
private fun LibraryShelf(
    kind: ShelfKind,
    shelf: NovelShelf,
    today: Long,
    callbacks: ShelfCallbacks
) {
    val novels = kind.pick(shelf, today).take(SHELF_SIZE)
    if (novels.isEmpty()) return
    ShelfHeading(
        stringResource(kind.title),
        onMore = { callbacks.onList(kind) }
    )
    ShelfRow {
        items(novels) {
            // two shelves can hold a novel. Only one moves its cover.
            val elsewhere = when (kind) {
                ShelfKind.New -> it.place != null
                ShelfKind.Unread -> it.newCount > 0
                else -> false
            }
            ShelfTile(
                it.page(),
                { callbacks.onNovel(it.page()) },
                shares = !elsewhere,
                onHold = { callbacks.onHold(it) }
            ) { RecordNote(it) }
        }
    }
}

@Composable
private fun EmptyLibrary(onBrowse: () -> Unit) = EmptyNotice(
    R.drawable.ph_books,
    stringResource(R.string.library_empty),
    stringResource(R.string.library_empty_note)
) {
    Button(onBrowse) { Text(stringResource(R.string.browse_novels)) }
}
