package io.github.shuretokki.sonnet.browse

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.AnchoredMenu
import io.github.shuretokki.sonnet.design.ButtonLook
import io.github.shuretokki.sonnet.design.ButtonSize
import io.github.shuretokki.sonnet.design.IconSize
import io.github.shuretokki.sonnet.design.MenuRow
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.shared.Dimens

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
        SonnetButton(
            open,
            look = ButtonLook.Quiet,
            size = ButtonSize.Compact
        ) {
            Text(
                state.selectedLanguage ?: all,
                Modifier.padding(end = Dimens.spaceSm)
            )
            Icon(
                painterResource(R.drawable.ph_caret_down),
                null,
                Modifier.size(IconSize.small),
                SonnetTheme.colors.textSoft
            )
        }
    }) { close ->
        val counts = state.languageCounts
        for (lang in listOf(null) + counts.keys) {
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
                lang == state.selectedLanguage,
                "$count"
            )
        }
    }
}
