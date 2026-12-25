package io.github.shuretokki.sonnet.browse

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntSize
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.SwitchRow
import io.github.shuretokki.sonnet.design.menuSpring
import io.github.shuretokki.sonnet.plugin.SourceFilter
import io.github.shuretokki.sonnet.shared.Dimens

private const val EXPANDED_CARET_DEG = 180f
private val foldSpring = spring<IntSize>(
    dampingRatio = menuSpring.dampingRatio,
    stiffness = menuSpring.stiffness
)

@Composable
internal fun FilterRow(
    line: FilterLine,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    onChange: (SourceFilter) -> Unit
) = Column(modifier) {
    val filter = line.filter
    if (filter is SourceFilter.Switch) {
        SwitchRow(
            filter.label,
            filter.value,
            Modifier.padding(horizontal = Dimens.spaceMd)
        ) { onChange(filter.copy(value = it)) }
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
    val turn by animateFloatAsState(
        if (line.expanded) EXPANDED_CARET_DEG else 0f,
        menuSpring,
        label = "caret"
    )
    val state = stringResource(
        if (line.expanded) {
            R.string.filter_expanded
        } else {
            R.string.filter_collapsed
        }
    )
    Row(
        Modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { stateDescription = state }
            .padding(Dimens.spaceMd),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                line.filter.label,
                style = SonnetTheme.text.body,
                color = SonnetTheme.colors.text
            )
            FilterSummaryText(line.filter, line.changed)
        }
        Icon(
            painterResource(R.drawable.ph_caret_down),
            null,
            Modifier.rotate(turn),
            SonnetTheme.colors.textSoft
        )
    }
}

internal class FilterLine(
    val filter: SourceFilter,
    val changed: Boolean,
    val expanded: Boolean
)
