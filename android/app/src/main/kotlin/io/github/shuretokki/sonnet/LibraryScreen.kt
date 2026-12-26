package io.github.shuretokki.sonnet

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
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
import io.github.shuretokki.sonnet.design.keyedItems
import io.github.shuretokki.sonnet.design.options
import io.github.shuretokki.sonnet.library.CoverOrigin
import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.library.RecordNote
import io.github.shuretokki.sonnet.library.Shelf
import io.github.shuretokki.sonnet.library.ShelfCallbacks
import io.github.shuretokki.sonnet.library.ShelfKind
import io.github.shuretokki.sonnet.library.ShelfTile
import io.github.shuretokki.sonnet.library.page
import io.github.shuretokki.sonnet.library.rememberCoverOrigin
import io.github.shuretokki.sonnet.shared.Dimens

private const val SHELF_SIZE = 12
private val shelfKinds =
    listOf(ShelfKind.Reading, ShelfKind.New, ShelfKind.Unread)

@Composable
internal fun LibraryScreen(
    shelf: NovelShelf,
    today: Long,
    callbacks: ShelfCallbacks,
    onBrowse: () -> Unit,
    bottomPadding: Dp = 0.dp
) {
    val edges = WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    val origin = rememberCoverOrigin()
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
        for (kind in shelfKinds) {
            val novels = kind.pick(shelf, today).take(SHELF_SIZE)
            if (novels.isNotEmpty()) {
                libraryShelf(kind, novels, callbacks, origin)
            }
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

private fun LazyListScope.libraryShelf(
    kind: ShelfKind,
    novels: List<NovelRecord>,
    callbacks: ShelfCallbacks,
    origin: CoverOrigin
) = item(kind) {
    Shelf(
        stringResource(kind.title),
        Modifier.animateItem(),
        { callbacks.onList(kind) }
    ) {
        keyedItems(novels, { it.key.toString() }) {
            Box(Modifier.animateItem()) {
                ShelfTile(
                    it.page(),
                    {
                        origin.set(kind.name)
                        callbacks.onNovel(it.page())
                    },
                    shares = origin.isFrom(kind.name),
                    hold = options { callbacks.onHold(it) }
                ) { RecordNote(it) }
            }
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
