package io.github.shuretokki.momiji.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.CountBadge
import io.github.shuretokki.momiji.design.FoldRow
import io.github.shuretokki.momiji.design.MomijiIconButton
import io.github.shuretokki.momiji.design.SearchField
import io.github.shuretokki.momiji.design.WordTabs
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Choose what a source page lists.
 *
 * A search replaces both an order and filters, because plugins take
 * neither with a search.
 *
 * @param state Active query and available browse controls.
 * @param onShow Action that applies a search or a browse order.
 * @param onFilter Action that opens available filters.
 */
@Composable
internal fun SourceQueryRow(
    state: SourceState,
    onShow: (SourceQuery) -> Unit,
    onFilter: () -> Unit
) = Column(verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)) {
    val query = state.query
    Row(
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NovelSearch(query, onShow, Modifier.weight(1f))
        if (state.canFilter) {
            FilterButton(state.filterCount, onFilter)
        }
    }
    FoldRow(query.takeIf { state.browsing }) { order ->
        WordTabs(
            stringArrayResource(R.array.source_orders),
            if (order.latest) 1 else 0,
            onSelect = { onShow(query.copy(latest = it == 1)) },
            hasLast = state.hasLatest
        )
    }
}

@Composable
private fun NovelSearch(
    query: SourceQuery,
    onShow: (SourceQuery) -> Unit,
    modifier: Modifier = Modifier
) {
    val field = rememberTextFieldState(query.term)
    SearchField(
        field,
        stringResource(R.string.search_novels),
        modifier
    ) { onShow(query.copy(term = field.text.toString())) }
}

@Composable
private fun FilterButton(count: Int, onClick: () -> Unit) = Box {
    val label = if (count == 0) {
        stringResource(R.string.filters)
    } else {
        pluralStringResource(R.plurals.filters_on, count, count)
    }
    MomijiIconButton(R.drawable.ph_sliders_horizontal, label, onClick)
    CountBadge(count, Modifier.align(Alignment.TopEnd))
}
