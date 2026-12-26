package io.github.shuretokki.sonnet.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SearchField
import io.github.shuretokki.sonnet.design.SonnetIconButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.WordTabs
import io.github.shuretokki.sonnet.shared.Dimens

private val BADGE_SIZE = 18.dp

/**
 * Choose what a source page lists.
 *
 * A search replaces both an order and filters, because plugins take
 * neither with a search.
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
    if (state.browsing) {
        WordTabs(
            stringArrayResource(R.array.source_orders),
            if (query.latest) 1 else 0,
            hasLast = state.hasLatest
        ) { onShow(query.copy(latest = it == 1)) }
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
    SonnetIconButton(R.drawable.ph_sliders_horizontal, label, onClick)
    if (count > 0) {
        val c = SonnetTheme.colors
        Text(
            count.toString(),
            Modifier.align(Alignment.TopEnd).clearAndSetSemantics { }
                .background(c.action, CircleShape)
                .widthIn(min = BADGE_SIZE).heightIn(min = BADGE_SIZE)
                .padding(horizontal = Dimens.spaceXs),
            color = c.page,
            style = SonnetTheme.text.note
        )
    }
}
