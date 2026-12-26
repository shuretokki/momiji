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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.EntryField
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.plugin.SourceFilter
import io.github.shuretokki.sonnet.shared.Dimens
import kotlinx.coroutines.flow.dropWhile

private const val SHOW_MORE_THRESHOLD_COUNT = 60
private const val INITIAL_OPTION_COUNT = 40

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FilterSheet(
    choices: FilterChoices,
    defaults: FilterChoices,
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
    FilterHeading { onApply(null) }
    Column(
        Modifier.weight(1f, fill = false)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.spaceMd)
    ) {
        FilterRows(defaults, picked) { picked = it }
    }
    SonnetButton(
        stringResource(R.string.show_novels),
        { onApply(picked) },
        Modifier.fillMaxWidth().padding(Dimens.spaceMd)
    )
}

@Composable
private fun FilterHeading(reset: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(Dimens.spaceMd),
        Arrangement.SpaceBetween,
        Alignment.CenterVertically
    ) {
        Text(
            stringResource(R.string.filters),
            Modifier.weight(1f).semantics { heading() },
            color = SonnetTheme.colors.text,
            style = SonnetTheme.text.heading
        )
        TextButton(reset) {
            Text(
                stringResource(R.string.reset),
                color = SonnetTheme.colors.textSoft
            )
        }
    }
}

@Composable
private fun FilterRows(
    defaults: FilterChoices,
    picked: FilterChoices,
    onChange: (FilterChoices) -> Unit
) {
    var open by remember { mutableStateOf<String?>(null) }
    for ((idx, entry) in picked.entries.entries.withIndex()) {
        val (id, filter) = entry
        val last = idx == picked.entries.size - 1
        key(id) {
            FilterRow(
                FilterLine(
                    filter,
                    filter != defaults.entries[id],
                    open == id
                ),
                { open = if (open == id) null else id },
                Modifier.pluginCardRow(idx == 0, last)
            ) { next ->
                onChange(
                    FilterChoices(picked.entries + (id to next))
                )
            }
        }
    }
}

@Composable
internal fun FilterEntry(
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

    is SourceFilter.Switch -> Unit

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
    val options = filter.options()
    var showAll by remember { mutableStateOf(false) }
    val limited = options.size > SHOW_MORE_THRESHOLD_COUNT && !showAll
    if (filter is SourceFilter.XCheckbox) {
        Text(
            stringResource(R.string.filter_hint),
            color = SonnetTheme.colors.textSoft,
            style = SonnetTheme.text.note
        )
    }
    val count = if (limited) INITIAL_OPTION_COUNT else options.size
    OptionChips(filter, count, onChange)
    if (limited) {
        TextButton({ showAll = true }) {
            Text(stringResource(R.string.show_more))
        }
    }
}

@Composable
private fun OptionChips(
    filter: SourceFilter,
    count: Int,
    onChange: (SourceFilter) -> Unit
) = FlowRow(
    horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
) {
    for (opt in filter.options().take(count)) {
        val choice = filter.choice(opt)
        FilterChip(opt.label, choice.pick) {
            onChange(choice.next())
        }
    }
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
        snapshotFlow { field.text.toString() }
            .dropWhile { it == text }.collect { send(it) }
    }
    EntryField(field, label)
}
