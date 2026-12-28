package io.github.shuretokki.momiji.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ActionRow
import io.github.shuretokki.momiji.design.DIALOG_ICON_SIZE
import io.github.shuretokki.momiji.design.DialogChoices
import io.github.shuretokki.momiji.design.DialogText
import io.github.shuretokki.momiji.design.MomijiDialog
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PluginIcon
import io.github.shuretokki.momiji.design.PluginSize
import io.github.shuretokki.momiji.design.cardRow
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Show one installed plugin's health, settings and removal controls.
 *
 * @param row Plugin and its available update and check status.
 * @param actions Actions for managing this plugin.
 * @param close Action that dismisses this sheet.
 */
@Composable
internal fun PluginDetailsSheet(
    row: PluginRow,
    actions: PluginActions,
    close: () -> Unit
) {
    val p = row.plugin
    var ask by remember { mutableStateOf(false) }
    PluginSheet(close) { end ->
        PluginHeading(p)
        HealthCard(
            p.health,
            row.status,
            { actions.check(listOf(p)) },
            actions::cancelCheck
        )
        PluginChoices(row, actions)
        key(p.current) { PluginSettingsCard(p, actions.preferences) }
        SignInCard(p, actions.preferences)
        ActionRow(
            R.drawable.solar_trash_bin_minimalistic,
            stringResource(R.string.uninstall),
            { ask = true },
            Modifier.cardRow(first = true, last = true),
            MomijiTheme.colors.error
        )
        NoticeLine(row.status.notice)
        if (ask) {
            ConfirmUninstall(p) { yes ->
                ask = false
                if (yes) end { actions.uninstall(p) }
            }
        }
    }
}

@Composable
private fun PluginHeading(plugin: InstalledPlugin) = Row(
    horizontalArrangement = Arrangement.spacedBy(Dimens.spaceMd),
    verticalAlignment = Alignment.CenterVertically
) {
    val soft = MomijiTheme.colors.textSoft
    val note = MomijiTheme.text.note
    PluginIcon(
        plugin.name,
        plugin.iconUrl,
        Modifier.size(PluginSize.page)
    )
    Column {
        Text(
            plugin.name,
            Modifier.semantics { heading() },
            MomijiTheme.colors.text,
            style = MomijiTheme.text.heading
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
                R.drawable.solar_restart,
                label,
                { actions.update(entry) },
                Modifier.cardRow(first = true, last = false)
            )
        }
        p.previous?.let {
            ActionRow(
                R.drawable.solar_undo_left_round,
                stringResource(R.string.previous_version, it.version),
                { actions.goBack(p) },
                Modifier.cardRow(row.latest == null, last = false)
            )
        }
        PluginLinks(p, row.latest == null && p.previous == null)
    }

@Composable
private fun PluginLinks(
    plugin: InstalledPlugin,
    first: Boolean,
    modifier: Modifier = Modifier
) = Column(modifier) {
    val browser = LocalUriHandler.current
    val repository = PluginList(plugin.listUrl).repository
    ActionRow(
        R.drawable.solar_global,
        stringResource(R.string.open_website),
        { browser.openUri(plugin.site.text) },
        Modifier.cardRow(first, last = repository == null)
    )
    repository?.let {
        ActionRow(
            R.drawable.solar_code,
            stringResource(R.string.open_repository),
            { browser.openUri(it) },
            Modifier.cardRow(first = false, last = true)
        )
    }
}

private val uninstallChoices = DialogChoices(
    R.string.plugins_cancel,
    R.string.uninstall,
    destructive = true
)

@Composable
private fun ConfirmUninstall(
    plugin: InstalledPlugin,
    onAnswer: (accepted: Boolean) -> Unit
) = MomijiDialog(
    uninstallChoices,
    onAnswer,
    onDismiss = { onAnswer(false) }
) {
    PluginIcon(
        plugin.name,
        plugin.iconUrl,
        Modifier.size(DIALOG_ICON_SIZE)
    )
    DialogText(
        stringResource(R.string.plugins_confirm_uninstall, plugin.name),
        stringResource(R.string.uninstall_note)
    )
}
