package io.github.shuretokki.momiji.browse

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PressRow
import io.github.shuretokki.momiji.design.PressRowLayout
import io.github.shuretokki.momiji.design.SwitchSetting
import io.github.shuretokki.momiji.design.TurnCaret
import io.github.shuretokki.momiji.design.foldSpring
import io.github.shuretokki.momiji.plugin.SourceFilter
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Show a switch or a row that expands to reveal filter choices.
 *
 * @param line Filter value and its expanded and changed states.
 * @param onToggle Action to open or close a row with choices.
 * @param onChange Action that receives this filter after an edit.
 * @param modifier Layout for this row.
 */
@Composable
internal fun FilterRow(
    line: FilterLine,
    onToggle: () -> Unit,
    onChange: (SourceFilter) -> Unit,
    modifier: Modifier = Modifier
) = Column(modifier) {
    val filter = line.filter
    if (filter is SourceFilter.Switch) {
        SwitchSetting(
            filter.label,
            filter.value,
            onChange = { onChange(filter.copy(value = it)) },
            line = false
        )
    } else {
        FilterHeader(line, onToggle)
        AnimatedVisibility(
            line.expanded,
            enter = expandVertically(foldSpring, Alignment.Top),
            exit = shrinkVertically(foldSpring, Alignment.Top)
        ) {
            Column(Modifier.padding(Dimens.spaceMd, Dimens.spaceSm)) {
                FilterEntry(filter, onChange)
            }
        }
    }
}

@Composable
private fun FilterHeader(line: FilterLine, onToggle: () -> Unit) {
    val state = stringResource(
        if (line.expanded) {
            R.string.filter_expanded
        } else {
            R.string.filter_collapsed
        }
    )
    PressRow(
        onToggle,
        Modifier.semantics { stateDescription = state },
        PressRowLayout(PaddingValues(Dimens.spaceMd), 0.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                line.filter.label,
                style = MomijiTheme.text.setting,
                color = MomijiTheme.colors.text
            )
            FilterSummaryText(line.filter, line.changed)
        }
        TurnCaret(line.expanded)
    }
}

internal class FilterLine(
    val filter: SourceFilter,
    val changed: Boolean,
    val expanded: Boolean
)
