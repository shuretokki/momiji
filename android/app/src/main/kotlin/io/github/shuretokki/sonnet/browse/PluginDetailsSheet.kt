package io.github.shuretokki.sonnet.browse

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.browse.health.HealthRow
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.pressFeedback
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.shared.Dimens

@Composable
internal fun PluginDetailsSheet(
    row: PluginRow,
    actions: PluginActions,
    close: () -> Unit
) {
    val p = row.plugin
    var ask by remember { mutableStateOf(false) }
    PluginSheet(close) {
        PluginHeading(p)
        HealthRow(
            p.health,
            row.status,
            { actions.check(listOf(p)) },
            actions::cancelCheck,
            Modifier.pluginCardRow(first = true, last = true)
        )
        PluginChoices(row, actions)
        ActionRow(
            R.drawable.ph_trash,
            stringResource(R.string.uninstall),
            { ask = true },
            Modifier.pluginCardRow(first = true, last = true),
            MaterialTheme.colorScheme.error
        )
        NoticeLine(row.status.notice)
    }
    if (ask) {
        ConfirmUninstall(p.name, { ask = false }) {
            actions.uninstall(p)
            close()
        }
    }
}

@Composable
private fun PluginHeading(plugin: InstalledPlugin) = Row(
    horizontalArrangement = Arrangement.spacedBy(Dimens.spaceMd),
    verticalAlignment = Alignment.CenterVertically
) {
    val soft = SonnetTheme.colors.textSoft
    val note = SonnetTheme.text.note
    PluginIcon(plugin.name, plugin.iconUrl, Modifier.size(56.dp))
    Column {
        Text(
            plugin.name,
            Modifier.semantics { heading() },
            SonnetTheme.colors.text,
            style = SonnetTheme.text.heading
        )
        Text(plugin.site.siteName(), color = soft, style = note)
        Text(
            stringResource(
                R.string.plugins_language_version,
                plugin.lang,
                plugin.current.version
            ),
            color = soft,
            style = note
        )
    }
}

@Composable
private fun PluginChoices(row: PluginRow, actions: PluginActions) =
    Column {
        val p = row.plugin
        val browser = LocalUriHandler.current
        row.latest?.let { entry ->
            val label = if (row.hasUpdate) {
                stringResource(
                    R.string.update_to_version,
                    entry.plugin.version
                )
            } else {
                stringResource(R.string.check_code)
            }
            ActionRow(
                R.drawable.ph_arrow_clockwise,
                label,
                { actions.update(entry) },
                Modifier.pluginCardRow(first = true, last = false)
            )
        }
        p.previous?.let {
            ActionRow(
                R.drawable.ph_arrow_counter_clockwise,
                stringResource(R.string.previous_version, it.version),
                { actions.goBack(p) },
                Modifier.pluginCardRow(row.latest == null, last = false)
            )
        }
        ActionRow(
            R.drawable.ph_arrow_square_out,
            stringResource(R.string.open_website),
            { browser.openUri(p.site) },
            Modifier.pluginCardRow(
                first = row.latest == null && p.previous == null,
                last = true
            )
        )
    }

@Composable
private fun ActionRow(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = SonnetTheme.colors.text
) = Row(
    modifier.fillMaxWidth().heightIn(min = 56.dp)
        .clickable(role = Role.Button, onClick = onClick)
        .pressFeedback().padding(Dimens.spaceMd, Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceMd),
    Alignment.CenterVertically
) {
    Icon(painterResource(icon), null, Modifier.size(22.dp), tint)
    Text(label, color = tint, style = SonnetTheme.text.body)
}

@Composable
private fun ConfirmUninstall(
    name: String,
    dismiss: () -> Unit,
    confirm: () -> Unit
) = AlertDialog(
    onDismissRequest = dismiss,
    confirmButton = {
        TextButton(confirm) {
            Text(
                stringResource(R.string.uninstall),
                color = MaterialTheme.colorScheme.error
            )
        }
    },
    dismissButton = {
        TextButton(dismiss) {
            Text(stringResource(R.string.plugins_cancel))
        }
    },
    title = {
        Text(
            stringResource(R.string.plugins_confirm_uninstall, name),
            color = SonnetTheme.colors.text,
            style = SonnetTheme.text.heading
        )
    }
)
