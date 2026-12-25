package io.github.shuretokki.sonnet.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.QuietButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
internal fun LanguageFilter(
    state: PluginsState,
    onSearch: (PluginSearch) -> Unit
) = Row(
    Modifier.fillMaxWidth().padding(vertical = Dimens.spaceSm),
    Arrangement.SpaceBetween,
    Alignment.CenterVertically
) {
    Box {
        var open by remember { mutableStateOf(false) }
        LanguageButton(state.selectedLanguage) { open = true }
        DropdownMenu(
            open,
            { open = false },
            Modifier.widthIn(min = 230.dp).heightIn(max = 380.dp),
            shape = SonnetTheme.shapes.large,
            containerColor = SonnetTheme.colors.raised
        ) {
            LanguageChoices(state) {
                open = false
                onSearch(
                    state.search.copy(
                        language = it,
                        usePhoneLanguage = false
                    )
                )
            }
        }
    }
    val found = state.available.size
    Text(
        pluralStringResource(R.plurals.plugins, found, found),
        color = SonnetTheme.colors.textSoft,
        style = SonnetTheme.text.note
    )
}

@Composable
private fun LanguageButton(language: String?, onClick: () -> Unit) =
    QuietButton(onClick) {
        Icon(
            painterResource(R.drawable.ph_globe),
            null,
            Modifier.size(18.dp)
        )
        Text(
            language ?: stringResource(R.string.all_languages),
            Modifier.padding(horizontal = Dimens.spaceSm)
        )
        Icon(
            painterResource(R.drawable.ph_caret_down),
            null,
            Modifier.size(14.dp),
            SonnetTheme.colors.textSoft
        )
    }

@Composable
private fun ColumnScope.LanguageChoices(
    state: PluginsState,
    onChoose: (String?) -> Unit
) {
    val counts = state.languageCounts
    for (lang in listOf(null) + counts.keys) {
        val on = lang == state.selectedLanguage
        val c = SonnetTheme.colors
        val fill = if (on) c.text.copy(alpha = 0.08f) else c.raised
        DropdownMenuItem(
            {
                Text(
                    lang ?: stringResource(R.string.all_languages),
                    style = SonnetTheme.text.body
                )
            },
            { onChoose(lang) },
            Modifier.padding(horizontal = Dimens.spaceSm)
                .clip(SonnetTheme.shapes.medium).background(fill)
                .semantics { selected = on },
            trailingIcon = {
                Text(
                    "${counts[lang] ?: counts.values.sum()}",
                    Modifier.widthIn(min = 32.dp),
                    color = c.textSoft,
                    textAlign = TextAlign.End,
                    style = SonnetTheme.text.note
                )
            }
        )
    }
}
