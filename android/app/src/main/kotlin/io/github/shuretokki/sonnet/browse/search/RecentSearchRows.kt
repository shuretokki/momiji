package io.github.shuretokki.sonnet.browse.search

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ButtonLook
import io.github.shuretokki.sonnet.design.IconSize
import io.github.shuretokki.sonnet.design.PlainIconButton
import io.github.shuretokki.sonnet.design.PressRow
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.keyedItems
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Add reusable search terms with individual and bulk clear controls.
 *
 * Adds no heading or rows when history is empty.
 *
 * @param recent Saved search terms in display order.
 * @param onEdit Action that applies a change to this history.
 * @param onSearch Action that submits a chosen term again.
 */
internal fun LazyListScope.recentRows(
    recent: RecentSearches,
    onEdit: ((RecentSearches) -> RecentSearches) -> Unit,
    onSearch: (String) -> Unit
) {
    if (recent.terms.isEmpty()) return
    item {
        SearchHeading(R.string.search_recent) {
            SonnetButton(
                stringResource(R.string.clear),
                { onEdit(RecentSearches::clear) },
                look = ButtonLook.Plain
            )
        }
    }
    keyedItems(recent.terms, { it }) { term ->
        RecentRow(term, { onSearch(term) }) {
            onEdit { it.without(term) }
        }
    }
}

/**
 * Mark a search section heading for accessibility.
 *
 * @param title String resource for this section's heading.
 * @param action Optional content at this heading's trailing edge.
 */
@Composable
internal fun SearchHeading(
    @StringRes title: Int,
    action: @Composable () -> Unit = {}
) = Row(
    Modifier.padding(end = Dimens.spaceMd),
    verticalAlignment = Alignment.CenterVertically
) {
    Text(
        stringResource(title),
        Modifier.weight(1f).padding(Dimens.spaceMd, Dimens.spaceSm)
            .semantics { heading() },
        color = SonnetTheme.colors.text,
        style = SonnetTheme.text.heading
    )
    action()
}

@Composable
private fun RecentRow(
    term: String,
    onSearch: () -> Unit,
    onRemove: () -> Unit
) = Row(
    Modifier.padding(end = Dimens.spaceMd),
    verticalAlignment = Alignment.CenterVertically
) {
    PressRow(onSearch, Modifier.weight(1f)) {
        Icon(
            painterResource(R.drawable.ph_clock_counter_clockwise),
            null,
            Modifier.size(IconSize.medium),
            SonnetTheme.colors.textSoft
        )
        Text(
            term,
            color = SonnetTheme.colors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = SonnetTheme.text.body
        )
    }
    PlainIconButton(
        R.drawable.ph_x,
        stringResource(R.string.search_remove_recent, term),
        onRemove
    )
}
