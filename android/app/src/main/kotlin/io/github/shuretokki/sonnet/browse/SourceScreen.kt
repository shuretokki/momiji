package io.github.shuretokki.sonnet.browse

import androidx.annotation.StringRes
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.Cover
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.EntryField
import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.design.PageHeader
import io.github.shuretokki.sonnet.design.ProblemNotice
import io.github.shuretokki.sonnet.design.SonnetIconButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.shared.Dimens

private const val ITEMS_AHEAD = 9

@Composable
internal fun SourceScreen(
    state: SourceState,
    actions: SourceActions,
    onBack: () -> Unit,
    onOpen: (NovelLink) -> Unit,
    modifier: Modifier = Modifier
) {
    val grid = rememberLazyGridState()
    var filtering by rememberSaveable { mutableStateOf(false) }
    LoadAhead(grid, actions::loadMore)
    LazyVerticalGrid(
        GridCells.Adaptive(104.dp),
        modifier.fillMaxSize().safeDrawingPadding(),
        grid,
        PaddingValues(Dimens.spaceMd, Dimens.spaceSm),
        verticalArrangement = Arrangement.spacedBy(Dimens.spaceMd),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        wide { SourceHeader(state, onBack, { filtering = true }) }
        wide { QueryRow(state.query, actions::show) }
        items(state.novels, { it.path }) { link ->
            NovelCell(link, onOpen, actions::openQuickLook)
        }
        wide { Footer(state, actions) }
    }
    val filters = state.filters
    if (filtering && filters != null) {
        FilterSheet(
            state.query.filters ?: filters,
            onApply = {
                filtering = false
                actions.show(state.query.copy(filters = it))
            },
            onDismiss = { filtering = false }
        )
    }
    state.quickLook?.let { QuickLookSheet(it, state, actions, onOpen) }
}

private fun LazyGridScope.wide(content: @Composable () -> Unit) =
    item(span = { GridItemSpan(maxLineSpan) }) { content() }

@Composable
private fun LoadAhead(grid: LazyGridState, onLoad: () -> Unit) {
    val load by rememberUpdatedState(onLoad)
    LaunchedEffect(grid) {
        snapshotFlow {
            val info = grid.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount to last
        }.collect { (count, last) ->
            if (last >= count - ITEMS_AHEAD) load()
        }
    }
}

@Composable
private fun SourceHeader(
    state: SourceState,
    onBack: () -> Unit,
    onFilter: () -> Unit
) = Row(verticalAlignment = Alignment.CenterVertically) {
    PageHeader(state.sourceName, Modifier.weight(1f)) {
        SonnetIconButton(
            R.drawable.ph_arrow_left,
            stringResource(R.string.back),
            onBack,
            mirrorInRtl = true
        )
    }
    val usable = state.filters?.entries.orEmpty().isNotEmpty()
    if (usable && state.query.term.isBlank()) {
        SonnetIconButton(
            R.drawable.ph_sliders_horizontal,
            stringResource(R.string.filters),
            onFilter
        )
    }
}

@Composable
private fun QueryRow(
    query: SourceQuery,
    onShow: (SourceQuery) -> Unit
) = Column {
    val field = rememberTextFieldState(query.term)
    EntryField(
        field,
        stringResource(R.string.search_novels),
        onDone = { onShow(query.copy(term = field.text.toString())) }
    )
    if (query.term.isBlank()) {
        Row(
            Modifier.padding(top = Dimens.spaceSm),
            Arrangement.spacedBy(Dimens.spaceSm)
        ) {
            OrderChip(R.string.popular, latest = false, query, onShow)
            OrderChip(R.string.latest, latest = true, query, onShow)
        }
    }
}

@Composable
private fun OrderChip(
    @StringRes label: Int,
    latest: Boolean,
    query: SourceQuery,
    onShow: (SourceQuery) -> Unit
) = FilterChip(
    latest == query.latest,
    { onShow(query.copy(latest = latest)) },
    { Text(stringResource(label)) }
)

@Composable
private fun NovelCell(
    link: NovelLink,
    onOpen: (NovelLink) -> Unit,
    onQuickLook: (NovelLink) -> Unit
) = Column(
    Modifier.combinedClickable(
        onLongClickLabel = stringResource(R.string.quick_look),
        onLongClick = { onQuickLook(link) },
        onClick = { onOpen(link) }
    ),
    Arrangement.spacedBy(Dimens.spaceSm)
) {
    Cover(link.cover, link.name, Modifier.fillMaxWidth())
    Text(
        link.name,
        color = SonnetTheme.colors.text,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.note
    )
}

@Composable
private fun Footer(state: SourceState, actions: SourceActions) {
    when (val load = state.load) {
        LoadState.Loading -> Box(
            Modifier.fillMaxWidth().padding(Dimens.spaceLg),
            Alignment.Center
        ) { CircularProgressIndicator() }

        is LoadState.Failed -> ProblemNotice(
            load.error,
            state.sourceName,
            actions::retry,
            { allowed ->
                val request = load.error as? HostApprovalNeeded
                if (request !=
                    null
                ) {
                    actions.answerHosts(request, allowed)
                }
            }
        )

        is LoadState.Ready -> if (state.novels.isEmpty()) {
            EmptyNotice(
                R.drawable.ph_magnifying_glass,
                stringResource(R.string.no_novels),
                stringResource(R.string.no_novels_note)
            )
        }
    }
}
