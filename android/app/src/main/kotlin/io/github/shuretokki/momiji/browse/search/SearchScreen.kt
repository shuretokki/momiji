package io.github.shuretokki.momiji.browse.search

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
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.browse.PluginLine
import io.github.shuretokki.momiji.browse.health.healthOutcome
import io.github.shuretokki.momiji.browse.label
import io.github.shuretokki.momiji.design.CoverSize
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PluginIcon
import io.github.shuretokki.momiji.design.PluginSize
import io.github.shuretokki.momiji.design.PressRow
import io.github.shuretokki.momiji.design.PressRowLayout
import io.github.shuretokki.momiji.design.Spinner
import io.github.shuretokki.momiji.design.SpokenStatus
import io.github.shuretokki.momiji.design.cardRow
import io.github.shuretokki.momiji.design.keyedItems
import io.github.shuretokki.momiji.design.keyedItemsIndexed
import io.github.shuretokki.momiji.design.mirrorInRtl
import io.github.shuretokki.momiji.design.searchResultText
import io.github.shuretokki.momiji.library.CoverOrigin
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.library.filterLinks
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.plugin.source
import io.github.shuretokki.momiji.routes.NovelPage
import io.github.shuretokki.momiji.routes.page
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.ListCoverOptions
import io.github.shuretokki.momiji.source.NovelTile
import io.github.shuretokki.momiji.source.shownWhen

private const val SOURCE_ORIGIN = "sources"

/**
 * Add one result row per source, then show progress and misses.
 *
 * @param state Matches, misses and count of sources still searching.
 * @param callbacks Actions for opening sources and opening or
 *     previewing novels.
 * @param origin Cover transition origin to update when a novel opens.
 * @param showKindLabels Whether this search shows its format filter.
 */
internal fun LazyListScope.sourceResults(
    state: SearchState,
    callbacks: SearchCallbacks,
    origin: CoverOrigin,
    showKindLabels: Boolean
) {
    keyedItems(state.hits, { it.plugin.rowKey() }) { hit ->
        Box(Modifier.animateItem()) {
            HitRow(
                hit,
                callbacks,
                origin.isFrom(SOURCE_ORIGIN),
                showKindLabels
            ) {
                origin.set(SOURCE_ORIGIN)
                callbacks.shelf.onNovel(it)
            }
        }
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
    showKindLabels: Boolean,
    onOpen: (NovelPage) -> Unit
) = Column(Modifier.padding(top = Dimens.spaceSm)) {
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
                    link,
                    key,
                    { onOpen(link.page(key)) },
                    ListCoverOptions(
                        key.coverKey(link.path).takeIf { shares },
                        link.kind.shownWhen(showKindLabels)
                    )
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
            color = MomijiTheme.colors.text,
            style = MomijiTheme.text.heading
        )
        Caret()
    }

@Composable
private fun Caret() = Icon(
    painterResource(R.drawable.solar_alt_arrow_right),
    null,
    Modifier.size(IconSize.medium).mirrorInRtl(),
    MomijiTheme.colors.textSoft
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
        color = MomijiTheme.colors.textSoft,
        style = MomijiTheme.text.note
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
            color = MomijiTheme.colors.text,
            style = MomijiTheme.text.heading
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
    color = MomijiTheme.colors.textSoft,
    style = MomijiTheme.text.note
)

/**
 * Announce a finished search's total to a screen reader.
 *
 * Stays quiet until at least one source reports a hit or miss.
 *
 * @param state Search progress and results used to count novels.
 * @param visible Search results after applying a title format filter.
 */
@Composable
internal fun SearchStatus(state: SearchState, visible: SearchState) {
    val done = state.waiting == 0 &&
        (state.hits.isNotEmpty() || state.misses.isNotEmpty())
    val count = visible.hits.sumOf { it.novels.size }
    SpokenStatus(if (done) searchResultText(count) else "")
}

/**
 * Hide result groups that have no matches for a selected kind.
 *
 * @param shelf Saved and started records used to resolve kinds.
 * @param picked Selected kind, or null for All.
 * @return Matching groups with original search progress and failures.
 */
internal fun SearchState.filterByKind(
    shelf: NovelShelf,
    picked: TitleKind?
) = copy(
    hits = hits.mapNotNull { hit ->
        val links =
            shelf.filterLinks(hit.novels, hit.plugin.source, picked)
        if (links.isEmpty()) null else hit.copy(novels = links)
    }
)
