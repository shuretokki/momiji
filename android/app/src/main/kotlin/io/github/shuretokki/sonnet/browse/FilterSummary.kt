package io.github.shuretokki.sonnet.browse

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.plugin.FilterOption
import io.github.shuretokki.sonnet.plugin.SourceFilter

/**
 * Show wanted and avoided choices on one line, or show Any if empty.
 *
 * @param filter Filter whose choices appear in this line.
 * @param changed Whether to highlight wanted choices as modified.
 */
@Composable
internal fun FilterSummaryText(filter: SourceFilter, changed: Boolean) {
    val summary = remember(filter) { filter.summary() }
    val empty = summary.wanted.isEmpty() && summary.avoided.isEmpty()
    val label = if (empty) {
        stringResource(R.string.filter_any)
    } else {
        summary.wanted
    }
    val res = LocalResources.current
    val error = SonnetTheme.colors.error
    val text = buildAnnotatedString {
        append(label)
        if (summary.avoided.isNotEmpty()) {
            if (label.isNotEmpty()) append(" · ")
            withStyle(SpanStyle(color = error)) {
                append(
                    summary.avoided.joinToString(" · ") {
                        res.getString(R.string.filter_no, it)
                    }
                )
            }
        }
    }
    val c = SonnetTheme.colors
    Text(
        text,
        color = if (changed) c.action else c.textSoft,
        style = SonnetTheme.text.note,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/**
 * Format filter values for a collapsed row.
 *
 * @return Wanted text and avoided labels, both empty for switches
 *     or when no values can be shown.
 */
internal fun SourceFilter.summary(): FilterSummary = when (this) {
    is SourceFilter.Picker -> FilterSummary(
        options.firstOrNull { it.value == value }?.label.orEmpty()
    )

    is SourceFilter.Checkbox -> FilterSummary(
        labels(options, value).joinToString()
    )

    is SourceFilter.XCheckbox -> FilterSummary(
        labels(options, value.include).joinToString(),
        labels(options, value.exclude)
    )

    is SourceFilter.Text -> FilterSummary(value)

    is SourceFilter.MultiText -> FilterSummary(value.joinToString())

    is SourceFilter.Switch -> FilterSummary()
}

private fun labels(options: List<FilterOption>, picked: List<String>) =
    options.filter { it.value in picked }.map(FilterOption::label)

internal data class FilterSummary(
    val wanted: String = "",
    val avoided: List<String> = emptyList()
)
