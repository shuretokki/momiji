package io.github.shuretokki.sonnet.browse

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ButtonSize
import io.github.shuretokki.sonnet.design.IconSize
import io.github.shuretokki.sonnet.design.PluginIcon
import io.github.shuretokki.sonnet.design.PluginSize
import io.github.shuretokki.sonnet.design.PressRow
import io.github.shuretokki.sonnet.design.PressRowLayout
import io.github.shuretokki.sonnet.design.RowSize
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.mirrorInRtl
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.PluginSite
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.hasUpdate
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Open plugin details from a row that also offers available updates.
 *
 * @param row Installed plugin, health and available update.
 * @param actions Actions used to request an update.
 * @param modifier Layout for this row.
 * @param onOpen Action to show this plugin's details.
 */
@Composable
internal fun InstalledPluginRow(
    row: PluginRow,
    actions: PluginActions,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit
) = PressRow(onOpen, modifier, PressRowLayout.Bare) {
    InstalledLine(row, actions)
}

@Composable
private fun InstalledLine(row: PluginRow, actions: PluginActions) {
    val p = row.plugin
    PluginLine(p.name, { HealthNote(p.health, p.lang) }, p.iconUrl) {
        val entry = row.latest.takeIf { row.hasUpdate }
        if (entry != null) {
            SonnetButton(
                stringResource(R.string.update),
                { actions.update(entry) },
                size = ButtonSize.Compact
            )
        } else {
            Icon(
                painterResource(R.drawable.ph_caret_right),
                null,
                Modifier.padding(end = Dimens.spaceXs)
                    .size(IconSize.medium).mirrorInRtl(),
                SonnetTheme.colors.textSoft
            )
        }
    }
}

/**
 * Place a plugin icon and text beside a trailing control or cue.
 *
 * @param title Plugin name shown beside its icon.
 * @param subtitle Content shown below this name.
 * @param iconUrl Address of this plugin's icon.
 * @param modifier Layout for this line.
 * @param action Content shown at this line's trailing edge.
 */
@Composable
internal fun PluginLine(
    title: String,
    subtitle: @Composable () -> Unit,
    iconUrl: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit
) = Row(
    modifier.fillMaxWidth().heightIn(min = RowSize.plain)
        .padding(Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceSm),
    Alignment.CenterVertically
) {
    val c = SonnetTheme.colors
    val text = SonnetTheme.text
    PluginIcon(title, iconUrl, Modifier.size(PluginSize.row))
    Column(Modifier.weight(1f)) {
        Text(title, color = c.text, style = text.name)
        subtitle()
    }
    action()
}

/**
 * Show a plugin's language as secondary text.
 *
 * @param language Display name of this plugin's language.
 */
@Composable
internal fun PluginLanguage(language: String) = Text(
    language,
    color = SonnetTheme.colors.textSoft,
    style = SonnetTheme.text.note
)

/**
 * Shorten a site address for display in plugin controls.
 *
 * @return Address text without its scheme, path or leading `www.`.
 */
internal fun PluginSite.siteName() =
    text.substringAfter("://").substringBefore('/')
        .removePrefix("www.")

internal data class PluginRow(
    val plugin: InstalledPlugin,
    val latest: PluginEntry?,
    val status: PluginStatus = PluginStatus()
) {
    val hasUpdate get() = plugin.hasUpdate(latest?.plugin)
}

internal data class PluginsState(
    val lists: List<PluginList> = emptyList(),
    val installed: List<PluginRow> = emptyList(),
    val available: List<PluginEntry> = emptyList(),
    val languageCounts: Map<String, Int> = emptyMap(),
    val selectedLanguage: String? = null,
    val search: PluginSearch = PluginSearch(),
    val status: PluginStatus = PluginStatus()
)

internal data class PluginList(
    val url: String,
    val count: Int? = null
) {
    private val path = url.substringAfter("://").split('/')
    private val onGitHub = path.size > 3 &&
        path[0] in setOf("raw.githubusercontent.com", "github.com")
    val name = if (onGitHub) path[2] else path[0]
    val owner = path.getOrNull(1)?.takeIf { onGitHub }
    val repository = owner?.let { "https://github.com/$it/$name" }
}

internal data class PluginSearch(
    val term: String = "",
    val language: String? = null,
    val usePhoneLanguage: Boolean = true
)

internal data class PluginStatus(
    val pendingOperations: Int = 0,
    val notice: PluginNotice? = null,
    val installing: Set<SourceKey> = emptySet(),
    val justInstalled: Set<SourceKey> = emptySet(),
    val adding: String? = null,
    val checking: HealthProgress? = null,
    val offline: Boolean = false
) {
    val busy get() = pendingOperations > 0
}

internal enum class PluginNotice(@StringRes val text: Int) {
    Unreachable(R.string.plugins_unreachable),
    InvalidList(R.string.plugins_invalid_list),
    CodeChanged(R.string.plugins_code_changed),
    InvalidFile(R.string.plugins_invalid_file)
}
