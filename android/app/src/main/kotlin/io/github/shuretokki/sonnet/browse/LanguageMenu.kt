package io.github.shuretokki.sonnet.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.AnchoredMenu
import io.github.shuretokki.sonnet.design.QuietButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
internal fun LanguageMenu(
    state: PluginsState,
    onSearch: (PluginSearch) -> Unit
) {
    val all = stringResource(R.string.all_languages)
    AnchoredMenu({ open ->
        QuietButton(open) {
            Text(
                state.selectedLanguage ?: all,
                Modifier.padding(end = Dimens.spaceSm)
            )
            Icon(
                painterResource(R.drawable.ph_caret_down),
                null,
                Modifier.size(14.dp),
                SonnetTheme.colors.textSoft
            )
        }
    }) { close ->
        val counts = state.languageCounts
        for (lang in listOf(null) + counts.keys) {
            LanguageRow(
                lang ?: all,
                counts[lang] ?: counts.values.sum(),
                lang == state.selectedLanguage
            ) {
                close()
                onSearch(
                    state.search.copy(
                        language = lang,
                        usePhoneLanguage = false
                    )
                )
            }
        }
    }
}

@Composable
private fun LanguageRow(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) = Row(
    Modifier.fillMaxWidth().heightIn(min = 48.dp)
        .selectable(
            selected,
            role = Role.RadioButton,
            onClick = onClick
        )
        .padding(horizontal = Dimens.spaceMd),
    Arrangement.spacedBy(Dimens.spaceSm),
    Alignment.CenterVertically
) {
    val c = SonnetTheme.colors
    Box(Modifier.size(18.dp)) {
        if (selected) {
            Icon(
                painterResource(R.drawable.ph_check),
                null,
                tint = c.action
            )
        }
    }
    Text(
        label,
        Modifier.weight(1f),
        color = if (selected) c.action else c.text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.body
    )
    Text(
        "$count",
        color = c.textSoft,
        style = SonnetTheme.text.note
    )
}
