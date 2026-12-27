package io.github.shuretokki.sonnet.browse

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
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ActionRow
import io.github.shuretokki.sonnet.design.DIALOG_ICON_SIZE
import io.github.shuretokki.sonnet.design.DialogChoices
import io.github.shuretokki.sonnet.design.DialogText
import io.github.shuretokki.sonnet.design.PluginIcon
import io.github.shuretokki.sonnet.design.PluginSize
import io.github.shuretokki.sonnet.design.SonnetDialog
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.cardRow
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.shared.Dimens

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
            R.drawable.ph_trash,
            stringResource(R.string.uninstall),
            { ask = true },
            Modifier.cardRow(first = true, last = true),
            SonnetTheme.colors.error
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
    val soft = SonnetTheme.colors.textSoft
    val note = SonnetTheme.text.note
    PluginIcon(
        plugin.name,
        plugin.iconUrl,
        Modifier.size(PluginSize.page)
    )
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
                Modifier.cardRow(first = true, last = false)
            )
        }
        p.previous?.let {
            ActionRow(
                R.drawable.ph_arrow_counter_clockwise,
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
        R.drawable.ph_globe,
        stringResource(R.string.open_website),
        { browser.openUri(plugin.site.text) },
        Modifier.cardRow(first, last = repository == null)
    )
    repository?.let {
        ActionRow(
            R.drawable.ph_code,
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
) = SonnetDialog(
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
