package io.github.shuretokki.sonnet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.browse.PluginLine
import io.github.shuretokki.sonnet.browse.health.HealthNote
import io.github.shuretokki.sonnet.browse.pluginCardRow
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.MainPage
import io.github.shuretokki.sonnet.design.SearchField
import io.github.shuretokki.sonnet.design.SonnetIconButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.PluginStore
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
internal fun BrowseScreen(
    plugins: PluginStore,
    callbacks: BrowseCallbacks,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp
) = MainPage(
    R.string.browse,
    modifier,
    bottomPadding,
    action = {
        SonnetIconButton(
            R.drawable.ph_puzzle_piece,
            stringResource(R.string.plugins),
            callbacks.onPlugins
        )
    }
) {
    val rows = plugins.installed.sortedBy { it.name.lowercase() }
    if (rows.isEmpty()) {
        EmptyNotice(
            R.drawable.ph_compass,
            stringResource(R.string.browse_empty),
            stringResource(R.string.browse_empty_note)
        ) {
            Button(callbacks.onPlugins) {
                Text(stringResource(R.string.plugins_add_list))
            }
        }
        return@MainPage
    }
    SearchAll(callbacks.onSearch)
    SourcesHeading()
    for ((i, plugin) in rows.withIndex()) {
        SourceRow(
            plugin,
            Modifier.pluginCardRow(i == 0, i == rows.lastIndex)
                .clickable(role = Role.Button) {
                    callbacks.onOpen(plugin)
                }
        )
    }
}

internal class BrowseCallbacks(
    val onOpen: (InstalledPlugin) -> Unit,
    val onSearch: (String) -> Unit,
    val onPlugins: () -> Unit
)

@Composable
private fun SourcesHeading() = Text(
    stringResource(R.string.sources),
    Modifier.padding(top = Dimens.spaceMd, bottom = Dimens.spaceSm)
        .semantics { heading() },
    color = SonnetTheme.colors.text,
    style = SonnetTheme.text.heading
)

@Composable
private fun SearchAll(onSearch: (String) -> Unit) {
    val field = rememberTextFieldState()
    SearchField(
        field,
        stringResource(R.string.search_all),
        Modifier.padding(top = Dimens.spaceSm),
        onDone = {
            val term = field.text.toString()
            if (term.isNotBlank()) {
                onSearch(term)
                field.clearText()
            }
        }
    )
}

@Composable
private fun SourceRow(
    plugin: InstalledPlugin,
    modifier: Modifier = Modifier
) = PluginLine(
    plugin.name,
    {
        val problem = plugin.health?.takeUnless {
            it.outcome == HealthOutcome.Working
        }
        HealthNote(problem, plugin.lang)
    },
    plugin.iconUrl,
    modifier
) {
    Icon(
        painterResource(R.drawable.ph_caret_right),
        null,
        Modifier.size(18.dp),
        SonnetTheme.colors.textSoft
    )
}
