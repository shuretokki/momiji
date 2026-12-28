package io.github.shuretokki.momiji.browse

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.CoverBone
import io.github.shuretokki.momiji.design.CoverSize
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageTitle
import io.github.shuretokki.momiji.design.PinnedPage
import io.github.shuretokki.momiji.design.PluginIcon
import io.github.shuretokki.momiji.design.PluginSize
import io.github.shuretokki.momiji.design.SpokenStatus
import io.github.shuretokki.momiji.design.TextBone
import io.github.shuretokki.momiji.design.headerOffset
import io.github.shuretokki.momiji.design.keyedItems
import io.github.shuretokki.momiji.design.menuFadeSpring
import io.github.shuretokki.momiji.design.pulse
import io.github.shuretokki.momiji.design.searchResultText
import io.github.shuretokki.momiji.library.KindChoice
import io.github.shuretokki.momiji.library.KindFilter
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.library.filterLinks
import io.github.shuretokki.momiji.library.hasBothKinds
import io.github.shuretokki.momiji.library.rememberKindChoice
import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.ListCoverOptions
import io.github.shuretokki.momiji.source.LocalSourceIcon
import io.github.shuretokki.momiji.source.NovelTile
import io.github.shuretokki.momiji.source.shownWhen

/**
 * Show novels from one source with search, filters and paging.
 *
 * Author views show a source note in place of query controls.
 *
 * @param state Current query, loaded novels and request status.
 * @param actions Actions for changing queries, paging and recovery.
 * @param callbacks Navigation, previews and optional recovery content.
 * @param shelf Saved and started titles used to resolve kinds.
 * @param modifier Layout for this screen.
 */
@Composable
internal fun SourceScreen(
    state: SourceState,
    actions: SourceActions,
    callbacks: SourceCallbacks,
    shelf: NovelShelf,
    modifier: Modifier = Modifier
) = Box(modifier.fillMaxSize()) {
    var filtering by rememberSaveable { mutableStateOf(false) }
    val choice = rememberKindChoice(shelf.hasBothKinds)
    val visible = remember(state, shelf, choice?.picked) {
        state.copy(
            novels = shelf.filterLinks(
                state.novels,
                state.sourceKey,
                choice?.picked
            )
        )
    }
    SourceGrid(visible, actions, callbacks, choice) { filtering = true }
    if (filtering) {
        SourceFilters(state, actions::show) { filtering = false }
    }
}

@Composable
private fun SourceGrid(
    state: SourceState,
    actions: SourceActions,
    callbacks: SourceCallbacks,
    choice: KindChoice?,
    onFilter: () -> Unit
) {
    val grid = rememberLazyGridState()
    val seen = key(state.query) {
        animateFloatAsState(
            if (state.novels.isEmpty()) 0f else 1f,
            menuFadeSpring
        )
    }
    val picked = choice?.picked
    val paused = rememberPagingPaused(
        grid,
        state,
        picked,
        actions::loadMore
    )
    val status = catalogStatus(state, picked, paused)
    PinnedPage(state.title, callbacks.onBack, {
        grid.headerOffset()
    }) { top ->
        CatalogGrid(grid) {
            wide { SourceTop(state, actions::show, onFilter, top) }
            if (choice != null) wide { KindFilter(choice) }
            if (status == CatalogStatus.Skeleton) {
                bones()
            } else {
                novels(state, callbacks, seen, choice != null)
            }
            wide {
                SourceFooter(
                    status,
                    state,
                    actions,
                    callbacks.recovery,
                    choice
                )
            }
        }
        SourceStatus(state, picked, status)
    }
}

@Composable
private fun CatalogGrid(
    grid: LazyGridState,
    content: LazyGridScope.() -> Unit
) = LazyVerticalGrid(
    GridCells.Adaptive(CoverSize.tile),
    Modifier.fillMaxSize(),
    grid,
    PaddingValues(
        start = Dimens.spaceMd,
        end = Dimens.spaceMd,
        bottom = Dimens.spaceSm
    ),
    verticalArrangement = Arrangement.spacedBy(Dimens.spaceMd),
    horizontalArrangement = Arrangement.spacedBy(Dimens.spaceTile),
    content = content
)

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
    color = MomijiTheme.colors.textSoft,
    style = MomijiTheme.text.note
)

private fun LazyGridScope.novels(
    state: SourceState,
    callbacks: SourceCallbacks,
    seen: State<Float>,
    showKindLabels: Boolean
) {
    keyedItems(state.novels, { it.path.text }) { link ->
        Box(Modifier.graphicsLayer { alpha = seen.value }) {
            NovelTile(
                link,
                state.sourceKey,
                { callbacks.onOpen(link) },
                ListCoverOptions(
                    state.sourceKey.coverKey(link.path),
                    link.kind.shownWhen(showKindLabels)
                )
            ) { callbacks.onPeek(link) }
        }
    }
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
            MomijiTheme.text.note,
            Modifier.fillMaxWidth(TITLE_SHARE)
        )
    }
}

@Composable
private fun SourceStatus(
    state: SourceState,
    picked: TitleKind?,
    status: CatalogStatus
) {
    var count by remember(state.query, picked) {
        mutableStateOf<Int?>(null)
    }
    val track = state.page == 1 || picked != null
    val speak = (status as? CatalogStatus.Ready)?.announceCount == true
    if (!state.browsing && track && speak) {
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
