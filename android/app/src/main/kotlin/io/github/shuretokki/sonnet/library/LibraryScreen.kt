package io.github.shuretokki.sonnet.library

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.LinkSetting
import io.github.shuretokki.sonnet.design.PageSize
import io.github.shuretokki.sonnet.design.PageTop
import io.github.shuretokki.sonnet.design.SettingGroup
import io.github.shuretokki.sonnet.design.SettingsGear
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.TabFrame
import io.github.shuretokki.sonnet.design.TabPage
import io.github.shuretokki.sonnet.design.keyedItems
import io.github.shuretokki.sonnet.design.options
import io.github.shuretokki.sonnet.design.tabScroll
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Show saved and started novels, with a Browse shortcut when empty.
 *
 * @param shelf Records behind shelf previews and full list counts.
 * @param today Local date as days since January 1, 1970, for ranking.
 * @param callbacks Actions for opening novels, options, and full lists.
 * @param actions Shortcuts to Browse and Settings.
 * @param frame Tab layout with bottom padding for its navigation bar.
 */
@Composable
internal fun LibraryScreen(
    shelf: NovelShelf,
    today: Long,
    callbacks: ShelfCallbacks,
    actions: LibraryActions,
    frame: TabFrame = TabFrame()
) {
    val origin = rememberCoverOrigin()
    val list = rememberLazyListState()
    TabPage(
        remember(list) { list.tabScroll() },
        frame = frame,
        action = { SettingsGear(actions.onSettings) }
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            list,
            contentPadding =
                PaddingValues(
                    bottom = frame.bottomPadding + Dimens.spaceSm
                )
        ) {
            libraryRows(
                shelf,
                today,
                callbacks,
                origin,
                actions.onBrowse
            )
        }
    }
}

private const val SHELF_SIZE = 12
private val shelfKinds =
    listOf(ShelfKind.Reading, ShelfKind.New, ShelfKind.Unread)

private fun LazyListScope.libraryRows(
    shelf: NovelShelf,
    today: Long,
    callbacks: ShelfCallbacks,
    origin: CoverOrigin,
    onBrowse: () -> Unit
) {
    item {
        PageTop(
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

@Composable
private fun EmptyLibrary(onBrowse: () -> Unit) = EmptyNotice(
    R.drawable.ph_books,
    stringResource(R.string.library_empty),
    stringResource(R.string.library_empty_note)
) {
    SonnetButton(stringResource(R.string.browse_novels), onBrowse)
}

@Composable
private fun LibraryLists(shelf: NovelShelf, callbacks: ShelfCallbacks) =
    SettingGroup(
        null,
        Modifier.padding(horizontal = Dimens.spaceMd)
    ) {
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
) = LinkSetting(
    stringResource(kind.title),
    { callbacks.onList(kind) },
    icon,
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
        Modifier.animateItem().padding(top = PageSize.shelf),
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

internal class LibraryActions(
    val onBrowse: () -> Unit,
    val onSettings: () -> Unit
)
