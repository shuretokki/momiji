package io.github.shuretokki.sonnet.browse

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.CoverBone
import io.github.shuretokki.sonnet.design.CoverSize
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.PageTitle
import io.github.shuretokki.sonnet.design.PinnedPage
import io.github.shuretokki.sonnet.design.PluginIcon
import io.github.shuretokki.sonnet.design.PluginSize
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.Spinner
import io.github.shuretokki.sonnet.design.SpinnerSize
import io.github.shuretokki.sonnet.design.SpokenStatus
import io.github.shuretokki.sonnet.design.TextBone
import io.github.shuretokki.sonnet.design.headerOffset
import io.github.shuretokki.sonnet.design.keyedItems
import io.github.shuretokki.sonnet.design.menuFadeSpring
import io.github.shuretokki.sonnet.design.pulse
import io.github.shuretokki.sonnet.design.searchResultText
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.picture
import io.github.shuretokki.sonnet.shared.Dimens
import io.github.shuretokki.sonnet.source.LoadState
import io.github.shuretokki.sonnet.source.LocalSourceIcon
import io.github.shuretokki.sonnet.source.NovelTile
import io.github.shuretokki.sonnet.source.ProblemNotice

/**
 * Show novels from one source with search, filters and paging.
 *
 * Author views show a source note in place of query controls.
 *
 * @param state Current query, loaded novels and request status.
 * @param actions Actions for changing queries, paging and recovery.
 * @param callbacks Navigation, previews and optional recovery content.
 * @param modifier Layout for this screen.
 */
@Composable
internal fun SourceScreen(
    state: SourceState,
    actions: SourceActions,
    callbacks: SourceCallbacks,
    modifier: Modifier = Modifier
) = Box(modifier.fillMaxSize()) {
    val grid = rememberLazyGridState()
    var filtering by rememberSaveable { mutableStateOf(false) }
    val filter = { filtering = true }
    val seen = key(state.query) {
        animateFloatAsState(
            if (state.novels.isEmpty()) 0f else 1f,
            menuFadeSpring
        )
    }
    LoadAhead(grid, state, actions::loadMore)
    PinnedPage(state.title, callbacks.onBack, {
        grid.headerOffset()
    }) { top ->
        LazyVerticalGrid(
            GridCells.Adaptive(CoverSize.tile),
            Modifier.fillMaxSize(),
            grid,
            PaddingValues(
                start = Dimens.spaceMd,
                end = Dimens.spaceMd,
                bottom = Dimens.spaceSm
            ),
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceMd),
            horizontalArrangement = Arrangement.spacedBy(
                Dimens.spaceTile
            )
        ) {
            wide { SourceTop(state, actions::show, filter, top) }
            novels(state, actions, callbacks, seen)
        }
        SourceStatus(state)
    }
    if (filtering) {
        SourceFilters(state, actions::show) { filtering = false }
    }
}

private const val ITEMS_AHEAD = 9

@Composable
private fun LoadAhead(
    grid: LazyGridState,
    state: SourceState,
    onLoad: () -> Unit
) {
    val load by rememberUpdatedState(onLoad)
    val count by rememberUpdatedState(
        if (state.load is LoadState.Ready) state.novels.size else 0
    )
    LaunchedEffect(grid) {
        snapshotFlow {
            val seen = grid.layoutInfo.visibleItemsInfo
            count to (seen.lastOrNull()?.index ?: 0)
        }.collect { (count, last) ->
            if (count > 0 && last + ITEMS_AHEAD >= count) load()
        }
    }
}

private val SourceState.title
    get() = query.author.ifEmpty { sourceName }

private fun LazyGridScope.wide(content: @Composable () -> Unit) =
    item(span = { GridItemSpan(maxLineSpan) }) { content() }

@Composable
private fun SourceTop(
    state: SourceState,
    onShow: (SourceQuery) -> Unit,
    onFilter: () -> Unit,
    modifier: Modifier = Modifier
) = Column {
    if (state.query.author.isEmpty()) {
        PageTitle(state.title, modifier, icon = {
            PluginIcon(
                state.title,
                LocalSourceIcon.current.orEmpty(),
                Modifier.size(PluginSize.row)
            )
        })
        SourceQueryRow(state, onShow, onFilter)
    } else {
        PageTitle(state.title, modifier)
        AuthorNote(state.sourceName)
    }
}

@Composable
private fun AuthorNote(sourceName: String) = Text(
    stringResource(R.string.author_note, sourceName),
    color = SonnetTheme.colors.textSoft,
    style = SonnetTheme.text.note
)

private fun LazyGridScope.novels(
    state: SourceState,
    actions: SourceActions,
    callbacks: SourceCallbacks,
    seen: State<Float>
) {
    if (state.novels.isEmpty() && state.load is LoadState.Loading) {
        bones()
        return
    }
    keyedItems(state.novels, { it.path.text }) { link ->
        Box(Modifier.graphicsLayer { alpha = seen.value }) {
            NovelTile(
                link.cover.picture(state.sourceKey),
                link.name,
                { callbacks.onOpen(link) },
                state.sourceKey.coverKey(link.path)
            ) { callbacks.onPeek(link) }
        }
    }
    wide { Footer(state, actions, callbacks.recovery) }
}

private const val WAITING_TILES = 12
private const val TITLE_SHARE = 0.8f

private fun LazyGridScope.bones() = items(WAITING_TILES) {
    Column(
        Modifier.pulse(),
        Arrangement.spacedBy(Dimens.spaceSm)
    ) {
        CoverBone(Modifier.fillMaxWidth())
        TextBone(
            SonnetTheme.text.note,
            Modifier.fillMaxWidth(TITLE_SHARE)
        )
    }
}

@Composable
private fun Footer(
    state: SourceState,
    actions: SourceActions,
    recoveryActions: @Composable (() -> Unit)?
) {
    when (val load = state.load) {
        LoadState.Loading -> Box(
            Modifier.fillMaxWidth().padding(Dimens.spaceLg),
            Alignment.Center
        ) { Spinner(size = SpinnerSize.Page) }

        is LoadState.Failed -> ProblemNotice(
            load.error,
            state.sourceName,
            actions::retry,
            { allowed ->
                val request = load.error as? HostApprovalNeeded
                if (request != null) {
                    actions.answerHosts(request, allowed)
                }
            }
        )

        is LoadState.Ready -> if (state.novels.isEmpty()) {
            EmptySource(
                state.query,
                actions::retry,
                recoveryActions
            )
        }
    }
}

@Composable
private fun EmptySource(
    query: SourceQuery,
    onRetry: () -> Unit,
    recovery: @Composable (() -> Unit)?
) {
    if (query.plainPopular) {
        EmptyNotice(
            R.drawable.ph_magnifying_glass,
            stringResource(R.string.health_empty),
            stringResource(R.string.health_empty_note)
        ) {
            SonnetButton(stringResource(R.string.retry), onRetry)
            recovery?.invoke()
        }
    } else {
        EmptyNotice(
            R.drawable.ph_magnifying_glass,
            stringResource(R.string.no_novels),
            stringResource(
                if (query.author.isEmpty()) {
                    R.string.no_novels_note
                } else {
                    R.string.no_author_novels_note
                }
            )
        )
    }
}

@Composable
private fun SourceStatus(state: SourceState) {
    var count by remember(state.query) { mutableStateOf<Int?>(null) }
    val ready = state.load is LoadState.Ready
    if (!state.browsing && state.page == 1 && ready) {
        SideEffect { count = state.novels.size }
    }
    SpokenStatus(count?.let { searchResultText(it) }.orEmpty())
}

@Composable
private fun SourceFilters(
    state: SourceState,
    onShow: (SourceQuery) -> Unit,
    onClose: () -> Unit
) {
    val defaults = state.filters ?: return
    FilterSheet(
        state.query.filters ?: defaults,
        defaults,
        onApply = { onShow(state.query.copy(filters = it)) },
        onDismiss = onClose
    )
}

internal class SourceCallbacks(
    val onBack: () -> Unit,
    val onOpen: (NovelLink) -> Unit,
    val onPeek: (NovelLink) -> Unit,
    val recovery: @Composable (() -> Unit)? = null
)
