package io.github.shuretokki.sonnet

import androidx.annotation.StringRes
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
import io.github.shuretokki.sonnet.home.AlsoReading
import io.github.shuretokki.sonnet.home.ContinueCard
import io.github.shuretokki.sonnet.home.Popular
import io.github.shuretokki.sonnet.home.Suggestions
import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.library.RecordNote
import io.github.shuretokki.sonnet.library.ShelfCallbacks
import io.github.shuretokki.sonnet.library.ShelfHeading
import io.github.shuretokki.sonnet.library.ShelfKind
import io.github.shuretokki.sonnet.library.ShelfRow
import io.github.shuretokki.sonnet.library.ShelfTile
import io.github.shuretokki.sonnet.library.SoftNote
import io.github.shuretokki.sonnet.library.page
import io.github.shuretokki.sonnet.navigation.page
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.shared.Dimens

private const val ALSO_READING_COUNT = 4

/**
 * What Home shows.
 *
 * @property today Days since 1970, for ranking.
 * @property step What a new person has to do next, or null.
 */
internal data class HomeState(
    val shelf: NovelShelf,
    val suggestions: Suggestions,
    val today: Long,
    val step: FirstStep?
)

/** Setup that must happen before Home can show novels. */
internal enum class FirstStep(
    @StringRes val note: Int,
    @StringRes val action: Int
) {
    AddList(R.string.first_list_note, R.string.plugins_add_list),
    Install(R.string.first_plugin_note, R.string.first_plugin)
}

internal class HomeCallbacks(
    val shelf: ShelfCallbacks,
    val onSource: (InstalledPlugin) -> Unit,
    val onPlugins: () -> Unit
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
            item { ContinueCard(it, callbacks.shelf) }
        }
        if (also.isNotEmpty()) {
            item { AlsoReading(Started(also), callbacks.shelf) }
        }
        freshShelf(shelf.fresh, callbacks.shelf)
        suggestions(state.suggestions, callbacks)
        state.step?.let {
            item { NextStep(it, callbacks.onPlugins) }
        }
    }
}

/** Started novels, in ranked order. */
internal data class Started(val novels: List<NovelRecord>)

private fun LazyListScope.freshShelf(
    novels: List<NovelRecord>,
    callbacks: ShelfCallbacks
) {
    if (novels.isEmpty()) return
    item {
        ShelfHeading(
            stringResource(R.string.new_chapters),
            onMore = { callbacks.onList(ShelfKind.New) }
        )
        ShelfRow {
            items(novels) {
                ShelfTile(
                    it.page(),
                    { callbacks.onNovel(it.page()) },
                    onHold = { callbacks.onHold(it) }
                ) { RecordNote(it) }
            }
        }
    }
}

private fun LazyListScope.suggestions(
    picks: Suggestions,
    callbacks: HomeCallbacks
) {
    val open = callbacks.shelf.onNovel
    if (picks.mixed.isNotEmpty()) {
        item {
            ShelfHeading(stringResource(R.string.new_to_you))
            ShelfRow {
                items(picks.mixed) {
                    val novel = it.link.page(it.source)
                    ShelfTile(novel, { open(novel) }) {
                        SoftNote(it.plugin.name)
                    }
                }
            }
        }
    }
    items(picks.rails) { PopularShelf(it, callbacks) }
}

@Composable
private fun PopularShelf(rail: Popular, callbacks: HomeCallbacks) {
    val plugin = rail.plugin
    val key = SourceKey(plugin.listUrl, plugin.id)
    ShelfHeading(
        stringResource(R.string.popular_on, plugin.name),
        onMore = { callbacks.onSource(plugin) }
    )
    ShelfRow {
        items(rail.novels) {
            val novel = it.page(key)
            ShelfTile(novel, { callbacks.shelf.onNovel(novel) })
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
