package io.github.shuretokki.sonnet.browse.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.browse.PluginLine
import io.github.shuretokki.sonnet.browse.health.healthOutcome
import io.github.shuretokki.sonnet.browse.label
import io.github.shuretokki.sonnet.design.CoverSize
import io.github.shuretokki.sonnet.design.IconSize
import io.github.shuretokki.sonnet.design.PluginIcon
import io.github.shuretokki.sonnet.design.PluginSize
import io.github.shuretokki.sonnet.design.PressRow
import io.github.shuretokki.sonnet.design.PressRowLayout
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.Spinner
import io.github.shuretokki.sonnet.design.SpokenStatus
import io.github.shuretokki.sonnet.design.cardRow
import io.github.shuretokki.sonnet.design.keyedItems
import io.github.shuretokki.sonnet.design.keyedItemsIndexed
import io.github.shuretokki.sonnet.design.mirrorInRtl
import io.github.shuretokki.sonnet.design.searchResultText
import io.github.shuretokki.sonnet.library.CoverOrigin
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.picture
import io.github.shuretokki.sonnet.plugin.source
import io.github.shuretokki.sonnet.routes.NovelPage
import io.github.shuretokki.sonnet.routes.page
import io.github.shuretokki.sonnet.shared.Dimens
import io.github.shuretokki.sonnet.source.NovelTile

private const val SOURCE_ORIGIN = "sources"

/**
 * Add one result row per source, then show progress and misses.
 *
 * @param state Matches, misses and count of sources still searching.
 * @param callbacks Actions for opening sources and opening or
 *     previewing novels.
 * @param origin Cover transition origin to update when a novel opens.
 */
internal fun LazyListScope.sourceResults(
    state: SearchState,
    callbacks: SearchCallbacks,
    origin: CoverOrigin
) {
    keyedItems(state.hits, { it.plugin.rowKey() }) { hit ->
        HitRow(
            hit,
            callbacks,
            origin.isFrom(SOURCE_ORIGIN),
            {
                origin.set(SOURCE_ORIGIN)
                callbacks.shelf.onNovel(it)
            },
            Modifier.animateItem()
        )
    }
    if (state.waiting > 0) item { Waiting(state.waiting) }
    misses(state, callbacks.onSource)
}

private fun InstalledPlugin.rowKey() = "$listUrl $id"

@Composable
private fun HitRow(
    hit: SearchHit,
    callbacks: SearchCallbacks,
    shares: Boolean,
    onOpen: (NovelPage) -> Unit,
    modifier: Modifier = Modifier
) = Column(modifier.padding(top = Dimens.spaceSm)) {
    val p = hit.plugin
    val key = p.source
    HitHeading(p) { callbacks.onSource(p) }
    LazyRow(
        contentPadding = PaddingValues(horizontal = Dimens.spaceMd),
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceTile)
    ) {
        keyedItems(hit.novels, { it.path.text }) { link ->
            Box(Modifier.width(CoverSize.tile)) {
                NovelTile(
                    link.cover.picture(key),
                    link.name,
                    { onOpen(link.page(key)) },
                    key.coverKey(link.path).takeIf { shares }
                ) { callbacks.onPeek(link.page(key)) }
            }
        }
    }
}

@Composable
private fun HitHeading(plugin: InstalledPlugin, onClick: () -> Unit) =
    PressRow(
        onClick,
        layout = PressRowLayout(
            PaddingValues(horizontal = Dimens.spaceMd)
        )
    ) {
        PluginIcon(
            plugin.name,
            plugin.iconUrl,
            Modifier.size(PluginSize.line)
        )
        Text(
            plugin.name,
            Modifier.weight(1f).semantics { heading() },
            color = SonnetTheme.colors.text,
            style = SonnetTheme.text.heading
        )
        Caret()
    }

@Composable
private fun Caret() = Icon(
    painterResource(R.drawable.ph_caret_right),
    null,
    Modifier.size(IconSize.medium).mirrorInRtl(),
    SonnetTheme.colors.textSoft
)

@Composable
private fun Waiting(count: Int) = Row(
    Modifier.padding(Dimens.spaceMd),
    Arrangement.spacedBy(Dimens.spaceSm),
    Alignment.CenterVertically
) {
    Spinner()
    Text(
        pluralStringResource(R.plurals.searching, count, count),
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = SonnetTheme.colors.textSoft,
        style = SonnetTheme.text.note
    )
}

private fun LazyListScope.misses(
    state: SearchState,
    onSource: (InstalledPlugin) -> Unit
) {
    if (state.misses.isEmpty()) return
    item {
        Text(
            stringResource(R.string.search_misses),
            Modifier.padding(Dimens.spaceMd, Dimens.spaceSm)
                .semantics { heading() },
            color = SonnetTheme.colors.text,
            style = SonnetTheme.text.heading
        )
    }
    keyedItemsIndexed(
        state.misses,
        { _, miss -> miss.plugin.rowKey() }
    ) { i, miss ->
        PressRow(
            { onSource(miss.plugin) },
            Modifier.animateItem()
                .padding(horizontal = Dimens.spaceMd)
                .cardRow(i == 0, i == state.misses.lastIndex),
            PressRowLayout.Bare
        ) {
            PluginLine(
                miss.plugin.name,
                { MissNote(miss) },
                miss.plugin.iconUrl
            ) { Caret() }
        }
    }
}

@Composable
private fun MissNote(miss: SearchMiss) = Text(
    miss.error?.healthOutcome()?.label()
        ?: stringResource(R.string.no_novels),
    color = SonnetTheme.colors.textSoft,
    style = SonnetTheme.text.note
)

/**
 * Announce a finished search's total to a screen reader.
 *
 * Stays quiet until at least one source reports a hit or miss.
 *
 * @param state Search progress and results used to count novels.
 */
@Composable
internal fun SearchStatus(state: SearchState) {
    val done = state.waiting == 0 &&
        (state.hits.isNotEmpty() || state.misses.isNotEmpty())
    val count = state.hits.sumOf { it.novels.size }
    SpokenStatus(if (done) searchResultText(count) else "")
}
