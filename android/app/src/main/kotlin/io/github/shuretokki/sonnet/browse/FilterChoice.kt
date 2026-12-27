package io.github.shuretokki.sonnet.browse

import io.github.shuretokki.sonnet.plugin.CheckboxSelection
import io.github.shuretokki.sonnet.plugin.FilterOption
import io.github.shuretokki.sonnet.plugin.SourceFilter

/**
 * Prepare an option's display state and its action on a press.
 *
 * Call only for a picker or a checkbox filter.
 *
 * @param opt Option whose value identifies a choice in this filter.
 * @return Current pick and an action that produces a new filter.
 */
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

private fun wantedIf(picked: Boolean) =
    if (picked) Pick.Wanted else Pick.None

private fun List<String>.toggle(entry: String) =
    if (entry in this) this - entry else this + entry

/**
 * Cycle an option from neutral to wanted to avoided and back.
 *
 * @param entry Stored value of an option in this filter.
 * @return New selection with this option advanced one state.
 */
internal fun CheckboxSelection.next(entry: String) = when (entry) {
    in include -> CheckboxSelection(include - entry, exclude + entry)
    in exclude -> copy(exclude = exclude - entry)
    else -> copy(include = include + entry)
}

internal enum class Pick { None, Wanted, Avoided }

internal class Choice(val pick: Pick, val next: () -> SourceFilter)

/**
 * List choices that a filter can show as option chips.
 *
 * @return Choices in source order, or an empty list if there are none.
 */
internal fun SourceFilter.options(): List<FilterOption> = when (this) {
    is SourceFilter.Picker -> options
    is SourceFilter.Checkbox -> options
    is SourceFilter.XCheckbox -> options
    else -> emptyList()
}
