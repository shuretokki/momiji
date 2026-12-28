package io.github.shuretokki.momiji.library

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
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.EmptyNotice
import io.github.shuretokki.momiji.design.LinkSetting
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.PageSize
import io.github.shuretokki.momiji.design.PageTop
import io.github.shuretokki.momiji.design.SettingGroup
import io.github.shuretokki.momiji.design.SettingsGear
import io.github.shuretokki.momiji.design.TabFrame
import io.github.shuretokki.momiji.design.TabPage
import io.github.shuretokki.momiji.design.keyedItems
import io.github.shuretokki.momiji.design.options
import io.github.shuretokki.momiji.design.tabScroll
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.ListCoverOptions
import io.github.shuretokki.momiji.source.shownWhen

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
    val choice = rememberKindChoice(shelf.hasBothKinds)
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
            item { LibraryTitle() }
            if (shelf.novels.isEmpty()) {
                item { EmptyLibrary(actions.onBrowse) }
            } else {
                item { LibraryLists(shelf, callbacks) }
            }
            libraryRows(shelf, today, callbacks, origin, choice)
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
    choice: KindChoice?
) {
    if (choice != null) {
        item {
            KindFilter(
                choice,
                Modifier.padding(horizontal = Dimens.spaceMd)
                    .padding(top = Dimens.spaceMd)
            )
        }
    }
    val picked = choice?.picked
    val rails = shelfKinds.associateWith { kind ->
        kind.pick(shelf, today).asSequence()
            .filter { picked.matchesKind(it.kind) }
            .take(SHELF_SIZE).toList()
    }.filterValues { it.isNotEmpty() }
    for ((kind, novels) in rails) {
        libraryShelf(kind, novels, callbacks, origin, choice != null)
    }
    if (choice != null && picked != null && rails.isEmpty()) {
        item { EmptyKind { choice.onPick(null) } }
    }
}

@Composable
private fun LibraryTitle() = PageTop(
    stringResource(R.string.library),
    Modifier.padding(horizontal = Dimens.spaceMd)
)

@Composable
private fun EmptyLibrary(onBrowse: () -> Unit) = EmptyNotice(
    R.drawable.solar_notebook_bookmark,
    stringResource(R.string.library_empty),
    stringResource(R.string.library_empty_note)
) {
    MomijiButton(stringResource(R.string.browse_novels), onBrowse)
}

@Composable
private fun LibraryLists(shelf: NovelShelf, callbacks: ShelfCallbacks) =
    SettingGroup(
        null,
        Modifier.padding(horizontal = Dimens.spaceMd)
    ) {
        ListRow(
            R.drawable.solar_notebook_bookmark,
            ShelfKind.All,
            shelf.saved.size,
            callbacks
        )
        ListRow(
            R.drawable.solar_history,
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
    origin: CoverOrigin,
    showKindLabels: Boolean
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
                    cover = ListCoverOptions(
                        it.key.source.coverKey(it.key.path)
                            .takeIf { origin.isFrom(kind.name) },
                        it.kind.shownWhen(showKindLabels),
                        it.loadingColor
                    ),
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
