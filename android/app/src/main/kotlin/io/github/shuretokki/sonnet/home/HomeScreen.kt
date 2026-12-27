package io.github.shuretokki.sonnet.home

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
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.FoldRow
import io.github.shuretokki.sonnet.design.PageSize
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.TabFrame
import io.github.shuretokki.sonnet.design.TabPage
import io.github.shuretokki.sonnet.design.keyedItems
import io.github.shuretokki.sonnet.design.menuFadeSpring
import io.github.shuretokki.sonnet.design.options
import io.github.shuretokki.sonnet.design.quickLook
import io.github.shuretokki.sonnet.design.tabScroll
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
    val onSettings: () -> Unit
)

@Composable
internal fun HomeScreen(
    state: HomeState,
    callbacks: HomeCallbacks,
    modifier: Modifier = Modifier,
    frame: TabFrame = TabFrame()
) {
    val origin = rememberCoverOrigin()
    val list = rememberLazyListState()
    TabPage(
        remember(list) { list.tabScroll() },
        modifier,
        frame,
        { HomeNews(state, callbacks) }
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            list,
            contentPadding =
                PaddingValues(
                    bottom = frame.bottomPadding + Dimens.spaceSm
                )
        ) {
            homeRows(state, callbacks, origin)
        }
    }
}

private fun LazyListScope.homeRows(
    state: HomeState,
    callbacks: HomeCallbacks,
    origin: CoverOrigin
) {
    val shelf = state.shelf
    val current = shelf.current
    val also = shelf.reading(state.today)
        .filter { it.key != current?.key }
        .distinctBy { it.key }.take(ALSO_READING_COUNT)
    item { HomeTop(state) }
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
    alsoReading(also, callbacks.shelf)
    val prior = recordShelves(state, callbacks.shelf, origin)
    suggestions(state.suggestions, callbacks, origin, prior)
    sourceStatus(state, callbacks.onRetry, prior)
    state.step?.let { step ->
        item("first-step:$step") {
            NextStep(
                step,
                callbacks.onPlugins,
                Modifier.animateItem()
            )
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
        item("waiting-for-picks") {
            val mod = Modifier.animateItem(
                fadeInSpec = menuFadeSpring,
                placementSpec = null,
                fadeOutSpec = menuFadeSpring
            )
            Box(mod.shelfGap(afterContent)) { WaitingShelf() }
        }
    }
    item("missing-sources") {
        FoldRow(offers.missing.takeIf { it.isNotEmpty() }) { rows ->
            MissingSources(
                rows.joinToString { it.name },
                rows.size,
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
    for ((i, rail) in picks.rails.withIndex()) {
        val gap = afterContent || picks.mixed.isNotEmpty() || i > 0
        if (rail.novels.none { it.hasCover }) {
            titleShelf(
                rail,
                callbacks,
                if (gap) PageSize.shelf else 0.dp
            )
        } else {
            item(rail.plugin.source.toString()) {
                val mod = Modifier.animateItem().shelfGap(gap)
                PopularShelf(rail, callbacks, origin, mod)
            }
        }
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
    Shelf(
        stringResource(R.string.popular_on, plugin.name),
        modifier,
        { callbacks.onSource(plugin) }
    ) {
        keyedItems(rail.novels, { it.path.text }) {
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
private fun NextStep(
    step: FirstStep,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) = EmptyNotice(
    R.drawable.ph_house,
    stringResource(R.string.home_empty),
    stringResource(step.note),
    modifier
) {
    SonnetButton(stringResource(step.action), onClick)
}
