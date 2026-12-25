package io.github.shuretokki.sonnet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.shuretokki.sonnet.browse.health.HealthLabel
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.MainPage
import io.github.shuretokki.sonnet.design.SettingsGroup
import io.github.shuretokki.sonnet.design.SettingsRow
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.pressFeedback
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.PluginStore
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
fun BrowseScreen(
    plugins: PluginStore,
    onOpen: (InstalledPlugin) -> Unit,
    onPlugins: () -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp
) = MainPage(R.string.browse, modifier, bottomPadding) {
    val installed = plugins.installed
    if (installed.isEmpty()) {
        EmptyNotice(
            R.drawable.ph_compass,
            stringResource(R.string.browse_empty),
            stringResource(R.string.browse_empty_note)
        ) {
            Button(onPlugins) {
                Text(stringResource(R.string.plugins_add_list))
            }
        }
        return@MainPage
    }
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.spaceMd)) {
        SettingsGroup {
            for (plugin in installed.sortedBy { it.name.lowercase() }) {
                SourceRow(plugin) { onOpen(plugin) }
            }
        }
        SettingsGroup {
            SettingsRow(
                R.drawable.ph_puzzle_piece,
                stringResource(R.string.plugins),
                onPlugins
            )
        }
    }
}

@Composable
private fun SourceRow(plugin: InstalledPlugin, onClick: () -> Unit) =
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .pressFeedback()
            .padding(Dimens.spaceMd, Dimens.spaceSm),
        Arrangement.spacedBy(Dimens.spaceMd),
        Alignment.CenterVertically
    ) {
        AsyncImage(
            plugin.iconUrl,
            contentDescription = null,
            Modifier.size(36.dp).clip(SonnetTheme.shapes.small)
        )
        Column {
            Text(
                plugin.name,
                color = SonnetTheme.colors.text,
                style = SonnetTheme.text.body
            )
            Text(
                plugin.lang,
                color = SonnetTheme.colors.textSoft,
                style = SonnetTheme.text.note
            )
            HealthLabel(plugin.health)
        }
    }
