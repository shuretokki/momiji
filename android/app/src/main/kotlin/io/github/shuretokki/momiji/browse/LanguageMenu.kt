package io.github.shuretokki.momiji.browse

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.AnchoredMenu
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.ButtonSize
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MenuRow
import io.github.shuretokki.momiji.design.MenuRows
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Show plugin counts by language and let a person pick a filter.
 *
 * @param state Language counts and active plugin search.
 * @param onSearch Action that applies an explicit language choice,
 *     including all languages.
 */
@Composable
internal fun LanguageMenu(
    state: PluginsState,
    onSearch: (PluginSearch) -> Unit
) {
    val all = stringResource(R.string.all_languages)
    AnchoredMenu({ open ->
        LanguageButton(state.selectedLanguage ?: all, open)
    }, title = stringResource(R.string.language)) { close ->
        val counts = state.languageCounts
        MenuRows(listOf(null) + counts.keys) { lang ->
            val count = counts[lang] ?: counts.values.sum()
            MenuRow(
                lang ?: all,
                {
                    close()
                    onSearch(
                        state.search.copy(
                            language = lang,
                            usePhoneLanguage = false
                        )
                    )
                },
                lang == state.selectedLanguage
            ) {
                Text(
                    "$count",
                    color = MomijiTheme.colors.textSoft,
                    style = MomijiTheme.text.note
                )
            }
        }
    }
}

@Composable
private fun LanguageButton(label: String, open: () -> Unit) =
    MomijiButton(
        open,
        look = ButtonLook.Quiet,
        size = ButtonSize.Compact
    ) {
        Text(label, Modifier.padding(end = Dimens.spaceSm))
        Icon(
            painterResource(R.drawable.solar_alt_arrow_down),
            null,
            Modifier.size(IconSize.small),
            MomijiTheme.colors.textSoft
        )
    }
