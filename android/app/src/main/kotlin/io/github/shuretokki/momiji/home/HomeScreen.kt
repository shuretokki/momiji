package io.github.shuretokki.momiji.home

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.appearance.HomeTop
import io.github.shuretokki.momiji.design.EmptyNotice
import io.github.shuretokki.momiji.design.FoldRow
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.PageSize
import io.github.shuretokki.momiji.design.TabFrame
import io.github.shuretokki.momiji.design.TabPage
import io.github.shuretokki.momiji.design.keyedItems
import io.github.shuretokki.momiji.design.menuFadeSpring
import io.github.shuretokki.momiji.design.options
import io.github.shuretokki.momiji.design.quickLook
import io.github.shuretokki.momiji.design.tabScroll
import io.github.shuretokki.momiji.library.CoverOrigin
import io.github.shuretokki.momiji.library.KindFilter
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.RecordNote
import io.github.shuretokki.momiji.library.Shelf
import io.github.shuretokki.momiji.library.ShelfCallbacks
import io.github.shuretokki.momiji.library.ShelfKind
import io.github.shuretokki.momiji.library.ShelfTile
import io.github.shuretokki.momiji.library.page
import io.github.shuretokki.momiji.library.rememberCoverOrigin
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.source
import io.github.shuretokki.momiji.routes.NovelPage
import io.github.shuretokki.momiji.routes.page
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.FirstStep
import io.github.shuretokki.momiji.source.ListCoverOptions

/**
 * Show reading shortcuts and suggestions on a refreshable Home tab.
 *
 * @param state Shelf, suggestions, and notices to show.
 * @param callbacks Actions for novels, sources, news, and refresh.
 * @param refresh Status for gesture availability and refresh feedback.
 * @param modifier Layout for this tab page.
 * @param frame Tab layout with bottom padding for its navigation bar.
 */
@Composable
internal fun HomeScreen(
    state: HomeState,
    callbacks: HomeCallbacks,
    refresh: HomeRefreshState,
    modifier: Modifier = Modifier,
    frame: TabFrame = TabFrame()
) {
    val cover = when (state.top) {
        HomeTop.Cover -> state.shelf.latestHomeTitle(null) != null
        HomeTop.Card -> false
    }
    val origin = rememberCoverOrigin()
    val list = rememberLazyListState()
    val reading = rememberHomeReading(state.shelf, list, cover)
    TrackContinueCard(list, callbacks.pages.onContinueCardVisible)
    val busy = refresh is HomeRefreshState.Checking
    val pull = rememberHomePull(busy, callbacks.requests.refresh)
    val hasHero = reading?.hero != null
    TabPage(
        remember(list, cover) { list.tabScroll(cover) },
        modifier,
        frame,
        { HomeBar(state, callbacks, refreshPill(refresh, pull)) }
    ) {
        LazyColumn(
            Modifier.fillMaxSize()
                .homeRefresh(pull, busy, callbacks.requests.refresh)
                .graphicsLayer {
                    if (!hasHero) translationY = pull.offset
                },
            list,
            contentPadding = PaddingValues(
                bottom = frame.bottomPadding + Dimens.spaceSm
            )
        ) {
            val check = refresh as? HomeRefreshState.Checking
            val wait = check?.manual != true
            homeRows(state, callbacks, origin, reading, wait)
        }
        if (cover) HomeCoverBar(list, hasHero)
    }
}

private const val ALSO_READING_COUNT = 4

private fun LazyListScope.homeRows(
    state: HomeState,
    callbacks: HomeCallbacks,
    origin: CoverOrigin,
    reading: HomeReading?,
    showWaiting: Boolean
) {
    if (reading == null) {
        cardRows(state, callbacks.shelf, origin)
    } else {
        coverRows(state, callbacks.shelf, origin, reading)
    }
    val shown = state.forKind(reading?.choice?.picked)
    val prior = recordShelves(
        shown,
        callbacks.shelf,
        origin,
        reading != null
    )
    suggestions(shown.suggestions, callbacks, origin, prior)
    sourceStatus(state, callbacks.requests.retry, prior, showWaiting)
    state.step?.let { step ->
        item("first-step:$step") {
            NextStep(
                step,
                callbacks.pages.onPlugins,
                Modifier.animateItem()
            )
        }
    }
}

private fun LazyListScope.cardRows(
    state: HomeState,
    callbacks: ShelfCallbacks,
    origin: CoverOrigin
) {
    val shelf = state.shelf
    val current = shelf.current
    val also = shelf.reading(state.today)
        .filter { it.key != current?.key }
        .distinctBy { it.key }.take(ALSO_READING_COUNT)
    item { HomeGreeting(state) }
    current?.let {
        item("continue:${it.key}") {
            ContinueCard(
                it,
                callbacks,
                origin,
                Modifier.animateItem()
            )
        }
    }
    alsoReading(also, callbacks)
}

private fun LazyListScope.coverRows(
    state: HomeState,
    callbacks: ShelfCallbacks,
    origin: CoverOrigin,
    reading: HomeReading
) {
    val hero = reading.hero
    if (hero != null) homeCover(hero, callbacks, origin)
    val choice = reading.choice
    if (choice != null) {
        item("home-kind-filter") {
            val top = WindowInsets.safeDrawing
                .only(WindowInsetsSides.Top)
            val place = if (hero == null) {
                Modifier.windowInsetsPadding(top)
                    .padding(top = PageSize.strip)
            } else {
                Modifier.padding(top = Dimens.spaceSm)
            }
            KindFilter(
                choice,
                place.padding(horizontal = Dimens.spaceMd)
            )
        }
    }
    val novels = state.shelf.jumpBackTitles(
        state.today,
        hero,
        choice?.picked
    )
    jumpBackGrid(novels, callbacks)
}

private const val MAX_UNREAD_TILES = 15

private fun LazyListScope.recordShelves(
    state: HomeState,
    callbacks: ShelfCallbacks,
    origin: CoverOrigin,
    afterContent: Boolean
): Boolean {
    val shelf = state.shelf
    val fresh = shelf.fresh
    val next = ShelfKind.Unread.pick(shelf, state.today)
        .take(MAX_UNREAD_TILES)
    val read = afterContent || shelf.current != null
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
                        cover = ListCoverOptions(
                            it.key.source.coverKey(it.key.path)
                                .takeIf { origin.isFrom(key) },
                            loadingColor = it.loadingColor,
                            kind = it.kind
                        ),
                        hold = options { callbacks.onHold(it) }
                    ) { label -> RecordNote(it, label) }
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
    pickedShelf(picks, callbacks, origin, afterContent)
    for ((i, rail) in picks.rails.withIndex()) {
        val gap = afterContent || picks.mixed.isNotEmpty() || i > 0
        if (rail.novels.none { it.hasCover }) {
            titleShelf(rail, callbacks, gap)
        } else {
            item(rail.plugin.source.toString()) {
                val mod = Modifier.animateItem().shelfGap(gap)
                PopularShelf(rail, callbacks, origin, mod)
            }
        }
    }
}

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
                    hold = quickLook { callbacks.onPeek(novel, false) }
                )
            }
        }
    }
}

/**
 * Show loading placeholders or a retry row for Home suggestions.
 *
 * @param state Source replies and suggestions already available.
 * @param onRetry Action to ask failed sources again.
 * @param afterContent Whether to add space above loading placeholders.
 * @param showWaiting Whether to allow placeholders if picks are absent.
 */
private fun LazyListScope.sourceStatus(
    state: HomeState,
    onRetry: () -> Unit,
    afterContent: Boolean,
    showWaiting: Boolean
) {
    val offers = state.offers
    if (showWaiting && offers.waiting > 0 &&
        state.suggestions == Suggestions()
    ) {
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

@Composable
private fun NextStep(
    step: FirstStep,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) = EmptyNotice(
    R.drawable.solar_home_2,
    stringResource(R.string.home_empty),
    stringResource(step.note),
    modifier
) {
    MomijiButton(stringResource(step.action), onClick)
}

/**
 * Add top space between shelves when this shelf follows content.
 *
 * @param shown Whether a preceding section needs separation.
 * @return Modifier with shelf spacing above, or zero top padding.
 */
internal fun Modifier.shelfGap(shown: Boolean) =
    padding(top = if (shown) PageSize.shelf else 0.dp)

internal class HomeCallbacks(
    val shelf: ShelfCallbacks,
    val onSource: (InstalledPlugin) -> Unit,
    val onPeek: (NovelPage, Boolean) -> Unit,
    val requests: HomeRequests,
    val pages: HomePageActions
)

internal class HomeRequests(
    val refresh: () -> Unit,
    val retry: () -> Unit
)

internal class HomePageActions(
    val onPlugins: () -> Unit,
    val onSettings: () -> Unit,
    val onContinueCardVisible: ((Boolean) -> Unit)? = null
)
