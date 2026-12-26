package io.github.shuretokki.sonnet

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
import io.github.shuretokki.sonnet.design.keyedItems
import io.github.shuretokki.sonnet.design.options
import io.github.shuretokki.sonnet.design.quickLook
import io.github.shuretokki.sonnet.home.AlsoReading
import io.github.shuretokki.sonnet.home.ContinueCard
import io.github.shuretokki.sonnet.home.MissingSources
import io.github.shuretokki.sonnet.home.Popular
import io.github.shuretokki.sonnet.home.Suggestions
import io.github.shuretokki.sonnet.home.TitleShelf
import io.github.shuretokki.sonnet.home.WaitingShelf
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
import io.github.shuretokki.sonnet.navigation.NovelPage
import io.github.shuretokki.sonnet.navigation.page
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.source
import io.github.shuretokki.sonnet.shared.Dimens

private const val ALSO_READING_COUNT = 4
private const val FRESH = "fresh"
private const val MIXED = "mixed"

/**
 * What Home shows.
 *
 * @property today Days since 1970, for ranking.
 * @property step What a new person has to do next, or null.
 * @property waiting Whether some sources have not answered yet.
 * @property missing Sources that failed.
 */
internal data class HomeState(
    val shelf: NovelShelf,
    val suggestions: Suggestions,
    val today: Long,
    val step: FirstStep?,
    val waiting: Boolean = false,
    val missing: List<InstalledPlugin> = emptyList()
)

internal class HomeCallbacks(
    val shelf: ShelfCallbacks,
    val onSource: (InstalledPlugin) -> Unit,
    val onPeek: (NovelPage) -> Unit,
    val onPlugins: () -> Unit,
    val onRetry: () -> Unit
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
    val also = shelf.reading(state.today)
        .filter { it.key != shelf.current?.key }.take(
            ALSO_READING_COUNT
        )
    val origin = rememberCoverOrigin()
    LazyColumn(
        modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(edges)),
        contentPadding =
            PaddingValues(bottom = bottomPadding + Dimens.spaceSm)
    ) {
        item {
            PageHeader(
                stringResource(R.string.home),
                Modifier.padding(horizontal = Dimens.spaceMd)
            )
        }
        shelf.current?.let {
            item { ContinueCard(it, callbacks.shelf, origin) }
        }
        if (also.isNotEmpty()) {
            item { AlsoReading(Started(also), callbacks.shelf) }
        }
        freshShelf(shelf.fresh, callbacks.shelf, origin)
        suggestions(state.suggestions, callbacks, origin)
        sourceStatus(state, callbacks.onRetry)
        state.step?.let {
            item { NextStep(it, callbacks.onPlugins) }
        }
    }
}

/** Say which sources still load, and which ones failed. */
private fun LazyListScope.sourceStatus(
    state: HomeState,
    onRetry: () -> Unit
) {
    if (state.waiting && state.suggestions == Suggestions()) {
        item { WaitingShelf() }
    }
    if (state.missing.isNotEmpty()) {
        item {
            MissingSources(
                state.missing.joinToString { it.name },
                state.missing.size,
                onRetry
            )
        }
    }
}

/** Started novels, in ranked order. */
internal data class Started(val novels: List<NovelRecord>)

private fun LazyListScope.freshShelf(
    novels: List<NovelRecord>,
    callbacks: ShelfCallbacks,
    origin: CoverOrigin
) {
    if (novels.isEmpty()) return
    item(FRESH) {
        Shelf(
            stringResource(R.string.new_chapters),
            Modifier.animateItem(),
            { callbacks.onList(ShelfKind.New) }
        ) {
            keyedItems(novels, { it.key.toString() }) {
                Box(Modifier.animateItem()) {
                    ShelfTile(
                        it.page(),
                        {
                            origin.set(FRESH)
                            callbacks.onNovel(it.page())
                        },
                        shares = origin.isFrom(FRESH),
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
    origin: CoverOrigin
) {
    if (picks.mixed.isNotEmpty()) {
        item(MIXED) {
            Shelf(
                stringResource(R.string.new_to_you),
                Modifier.animateItem()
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
    keyedItems(picks.rails, { it.plugin.source.toString() }) {
        PopularShelf(it, callbacks, origin, Modifier.animateItem())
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
        Button(onClick) {
            Text(stringResource(step.action))
        }
    }
