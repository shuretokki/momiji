package io.github.shuretokki.sonnet.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.EntryField
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.SwitchRow
import io.github.shuretokki.sonnet.plugin.CheckboxSelection
import io.github.shuretokki.sonnet.plugin.SourceFilter
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Let a person change filters of one source.
 *
 * @param choices Filters with their current values.
 * @param onApply Receives changed filters, or null to go back to defaults.
 * @param onDismiss Called when this sheet closes without a change.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilterSheet(
    choices: FilterChoices,
    onApply: (FilterChoices?) -> Unit,
    onDismiss: () -> Unit
) = ModalBottomSheet(
    onDismiss,
    sheetState = rememberBottomSheetState(
        SheetValue.Hidden,
        setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
) {
    var picked by remember(choices) { mutableStateOf(choices) }
    Column(
        Modifier.weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.spaceMd),
        Arrangement.spacedBy(Dimens.spaceMd)
    ) {
        for ((key, filter) in picked.entries) {
            FilterEntry(filter) {
                picked = FilterChoices(picked.entries + (key to it))
            }
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(Dimens.spaceMd),
        Arrangement.spacedBy(Dimens.spaceSm, Alignment.End)
    ) {
        TextButton({ onApply(null) }) {
            Text(stringResource(R.string.reset))
        }
        Button({ onApply(picked) }) {
            Text(stringResource(R.string.apply))
        }
    }
}

@Composable
private fun FilterEntry(
    filter: SourceFilter,
    onChange: (SourceFilter) -> Unit
) = when (filter) {
    is SourceFilter.Text -> TextEntry(filter.label, filter.value) {
        onChange(filter.copy(value = it))
    }

    is SourceFilter.MultiText -> TextEntry(
        stringResource(R.string.comma_separated, filter.label),
        filter.value.joinToString()
    ) { onChange(filter.copy(value = it.commaSeparated())) }

    is SourceFilter.Switch -> SwitchRow(filter.label, filter.value) {
        onChange(filter.copy(value = it))
    }

    is SourceFilter.Picker,
    is SourceFilter.Checkbox,
    is SourceFilter.XCheckbox -> Options(filter, onChange)
}

private fun String.commaSeparated() =
    split(',').map(String::trim).filter(String::isNotEmpty)

@Composable
private fun Options(
    filter: SourceFilter,
    onChange: (SourceFilter) -> Unit
) = Column {
    Text(
        filter.label,
        color = SonnetTheme.colors.text,
        style = SonnetTheme.text.body
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
    ) {
        for (choice in filter.choices()) {
            val name = if (choice.without) {
                stringResource(R.string.without, choice.label)
            } else {
                choice.label
            }
            FilterChip(
                choice.selected,
                { onChange(choice.picked) },
                { Text(name) }
            )
        }
    }
}

private class Choice(
    val label: String,
    val selected: Boolean,
    val picked: SourceFilter,
    val without: Boolean = false
)

private fun SourceFilter.choices(): List<Choice> = when (this) {
    is SourceFilter.Picker -> options.map {
        Choice(it.label, it.value == value, copy(value = it.value))
    }

    is SourceFilter.Checkbox -> options.map {
        val next = value.toggle(it.value)
        Choice(it.label, it.value in value, copy(value = next))
    }

    is SourceFilter.XCheckbox -> options.map {
        val without = it.value in value.exclude
        Choice(
            it.label,
            without || it.value in value.include,
            copy(value = value.next(it.value)),
            without
        )
    }

    else -> emptyList()
}

private fun List<String>.toggle(entry: String) =
    if (entry in this) this - entry else this + entry

internal fun CheckboxSelection.next(entry: String) = when (entry) {
    in include -> CheckboxSelection(include - entry, exclude + entry)
    in exclude -> copy(exclude = exclude - entry)
    else -> copy(include = include + entry)
}

@Composable
private fun TextEntry(
    label: String,
    text: String,
    onChange: (String) -> Unit
) {
    val field = rememberTextFieldState(text)
    val send by rememberUpdatedState(onChange)
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.collect { send(it) }
    }
    EntryField(field, label)
}
