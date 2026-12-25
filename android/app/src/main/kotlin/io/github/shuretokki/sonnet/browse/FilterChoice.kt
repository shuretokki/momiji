package io.github.shuretokki.sonnet.browse

import io.github.shuretokki.sonnet.plugin.CheckboxSelection
import io.github.shuretokki.sonnet.plugin.FilterOption
import io.github.shuretokki.sonnet.plugin.SourceFilter

internal enum class Pick { None, Wanted, Avoided }

internal class Choice(val pick: Pick, val next: () -> SourceFilter)

internal fun SourceFilter.options(): List<FilterOption> = when (this) {
    is SourceFilter.Picker -> options
    is SourceFilter.Checkbox -> options
    is SourceFilter.XCheckbox -> options
    else -> emptyList()
}

private fun wantedIf(picked: Boolean) =
    if (picked) Pick.Wanted else Pick.None

internal fun SourceFilter.choice(opt: FilterOption): Choice =
    when (this) {
        is SourceFilter.Picker -> Choice(
            wantedIf(opt.value == value)
        ) {
            copy(value = opt.value)
        }

        is SourceFilter.Checkbox -> Choice(
            wantedIf(opt.value in value)
        ) {
            copy(value = value.toggle(opt.value))
        }

        is SourceFilter.XCheckbox -> Choice(
            when (opt.value) {
                in value.exclude -> Pick.Avoided
                in value.include -> Pick.Wanted
                else -> Pick.None
            }
        ) { copy(value = value.next(opt.value)) }

        else -> error("Filter has no options")
    }

private fun List<String>.toggle(entry: String) =
    if (entry in this) this - entry else this + entry

internal fun CheckboxSelection.next(entry: String) = when (entry) {
    in include -> CheckboxSelection(include - entry, exclude + entry)
    in exclude -> copy(exclude = exclude - entry)
    else -> copy(include = include + entry)
}
