package io.github.shuretokki.sonnet.home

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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.PageSize
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.keyedItems
import io.github.shuretokki.sonnet.design.keyedItemsIndexed
import io.github.shuretokki.sonnet.design.options
import io.github.shuretokki.sonnet.design.quickLook
import io.github.shuretokki.sonnet.library.CoverOrigin
import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.library.RecordNote
import io.github.shuretokki.sonnet.library.Shelf
import io.github.shuretokki.sonnet.library.ShelfCallbacks
import io.github.shuretokki.sonnet.library.ShelfKind
import io.github.shuretokki.sonnet.library.ShelfTile
import io.github.shuretokki.sonnet.library.SoftNote
import io.github.shuretokki.sonnet.library.page
import io.github.shuretokki.sonnet.library.rememberCoverOrigin
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.source
import io.github.shuretokki.sonnet.routes.NovelPage
import io.github.shuretokki.sonnet.routes.page
import io.github.shuretokki.sonnet.shared.Dimens
import io.github.shuretokki.sonnet.sourceui.FirstStep

private const val ALSO_READING_COUNT = 4
private const val MAX_UNREAD_TILES = 15
private const val MIXED = "mixed"

/**
 * What Home shows.
 *
 * @property today Days since 1970, for ranking.
 * @property step What a new person has to do next, or null.
 * @property offers What sources answered so far.
 * @property updates Plugins with a newer version in their list.
 */
internal data class HomeState(
    val shelf: NovelShelf,
    val suggestions: Suggestions,
    val today: Long,
    val step: FirstStep?,
    val offers: Offers,
    val updates: List<InstalledPlugin>
) {
    val newsCount get() =
        shelf.fresh.size + updates.size + offers.needsCheck.size
}

internal class HomeCallbacks(
    val shelf: ShelfCallbacks,
    val onSource: (InstalledPlugin) -> Unit,
    val onPeek: (NovelPage) -> Unit,
    val onPlugins: () -> Unit,
    val onRetry: () -> Unit,
    val onSearch: () -> Unit
)

@Composable
internal fun HomeScreen(
    state: HomeState,
    callbacks: HomeCallbacks,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp
) {
    val edges = WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    val shelf = state.shelf
    val current = shelf.current
    val also = shelf.reading(state.today)
        .filter { it.key != current?.key }
        .take(ALSO_READING_COUNT)
    val origin = rememberCoverOrigin()
    LazyColumn(
        modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(edges)),
        contentPadding =
            PaddingValues(bottom = bottomPadding + Dimens.spaceSm)
    ) {
        item { HomeTop(state, callbacks) }
        current?.let {
            item("continue:${it.key}") {
                ContinueCard(
                    it,
                    callbacks.shelf,
                    origin,
                    Modifier.animateItem()
                )
            }
        }
        if (also.isNotEmpty()) {
            item("also-reading") {
                val gap = Modifier.animateItem().shelfGap(true)
                AlsoReading(Started(also), callbacks.shelf, gap)
            }
        }
        val prior = recordShelves(state, callbacks.shelf, origin)
        suggestions(state.suggestions, callbacks, origin, prior)
        sourceStatus(state, callbacks.onRetry, prior)
        state.step?.let {
            item { NextStep(it, callbacks.onPlugins) }
        }
    }
}

/** Say which sources still load, and which ones failed. */
private fun LazyListScope.sourceStatus(
    state: HomeState,
    onRetry: () -> Unit,
    afterContent: Boolean
) {
    val offers = state.offers
    if (offers.waiting > 0 && state.suggestions == Suggestions()) {
        item { Box(Modifier.shelfGap(afterContent)) { WaitingShelf() } }
    }
    if (offers.missing.isNotEmpty()) {
        item {
            MissingSources(
                offers.missing.joinToString { it.name },
                offers.missing.size,
                onRetry
            )
        }
    }
}

/** Started novels, in ranked order. */
internal data class Started(val novels: List<NovelRecord>)

private fun LazyListScope.recordShelves(
    state: HomeState,
    callbacks: ShelfCallbacks,
    origin: CoverOrigin
): Boolean {
    val shelf = state.shelf
    val fresh = shelf.fresh
    val next = ShelfKind.Unread.pick(shelf, state.today)
        .take(MAX_UNREAD_TILES)
    val read = shelf.current != null
    val shown = read || fresh.isNotEmpty()
    recordShelf(ShelfKind.New, fresh, callbacks, origin, read)
    recordShelf(ShelfKind.Unread, next, callbacks, origin, shown)
    return shown || next.isNotEmpty()
}

private fun LazyListScope.recordShelf(
    kind: ShelfKind,
    novels: List<NovelRecord>,
    callbacks: ShelfCallbacks,
    origin: CoverOrigin,
    afterContent: Boolean
) {
    if (novels.isEmpty()) return
    val key = kind.name
    item(key) {
        Shelf(
            stringResource(kind.title),
            Modifier.animateItem().shelfGap(afterContent),
            { callbacks.onList(kind) }
        ) {
            keyedItems(novels, { it.key.toString() }) {
                Box(Modifier.animateItem()) {
                    ShelfTile(
                        it.page(),
                        {
                            origin.set(key)
                            callbacks.onNovel(it.page())
                        },
                        shares = origin.isFrom(key),
                        hold = options { callbacks.onHold(it) }
                    ) { RecordNote(it) }
                }
            }
        }
    }
}

private fun LazyListScope.suggestions(
    picks: Suggestions,
    callbacks: HomeCallbacks,
    origin: CoverOrigin,
    afterContent: Boolean
) {
    if (picks.mixed.isNotEmpty()) {
        item(MIXED) {
            Shelf(
                stringResource(R.string.picked_for_you),
                Modifier.animateItem().shelfGap(afterContent)
            ) {
                keyedItems(picks.mixed, { it.key.toString() }) {
                    val novel = it.link.page(it.source)
                    Box(Modifier.animateItem()) {
                        ShelfTile(
                            novel,
                            {
                                origin.set(MIXED)
                                callbacks.shelf.onNovel(novel)
                            },
                            shares = origin.isFrom(MIXED),
                            hold = quickLook { callbacks.onPeek(novel) }
                        ) { SoftNote(it.plugin.name) }
                    }
                }
            }
        }
    }
    keyedItemsIndexed(
        picks.rails,
        { _, rail -> rail.plugin.source.toString() }
    ) { i, rail ->
        val gap = afterContent || picks.mixed.isNotEmpty() || i > 0
        val mod = Modifier.animateItem().shelfGap(gap)
        PopularShelf(rail, callbacks, origin, mod)
    }
}

private fun Modifier.shelfGap(shown: Boolean) =
    padding(top = if (shown) PageSize.shelf else 0.dp)

@Composable
private fun PopularShelf(
    rail: Popular,
    callbacks: HomeCallbacks,
    origin: CoverOrigin,
    modifier: Modifier = Modifier
) {
    val plugin = rail.plugin
    val key = plugin.source
    val shelf = key.toString()
    if (rail.novels.none { it.hasCover }) {
        TitleShelf(rail, callbacks, modifier)
        return
    }
    Shelf(
        stringResource(R.string.popular_on, plugin.name),
        modifier,
        { callbacks.onSource(plugin) }
    ) {
        keyedItems(rail.novels, { it.path }) {
            val novel = it.page(key)
            Box(Modifier.animateItem()) {
                ShelfTile(
                    novel,
                    {
                        origin.set(shelf)
                        callbacks.shelf.onNovel(novel)
                    },
                    shares = origin.isFrom(shelf),
                    hold = quickLook { callbacks.onPeek(novel) }
                )
            }
        }
    }
}

@Composable
private fun NextStep(step: FirstStep, onClick: () -> Unit) =
    EmptyNotice(
        R.drawable.ph_house,
        stringResource(R.string.home_empty),
        stringResource(step.note)
    ) {
        SonnetButton(stringResource(step.action), onClick)
    }
