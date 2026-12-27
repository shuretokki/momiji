package io.github.shuretokki.sonnet.browse

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.IconCapsule
import io.github.shuretokki.sonnet.design.IconSize
import io.github.shuretokki.sonnet.design.MainPage
import io.github.shuretokki.sonnet.design.PageSize
import io.github.shuretokki.sonnet.design.PlainIconButton
import io.github.shuretokki.sonnet.design.PressRow
import io.github.shuretokki.sonnet.design.PressRowLayout
import io.github.shuretokki.sonnet.design.SettingsGear
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.TabFrame
import io.github.shuretokki.sonnet.design.cardRow
import io.github.shuretokki.sonnet.design.mirrorInRtl
import io.github.shuretokki.sonnet.plugin.HealthState
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.PluginStore
import io.github.shuretokki.sonnet.shared.Dimens
import io.github.shuretokki.sonnet.source.FirstStep
import io.github.shuretokki.sonnet.source.firstStep

/**
 * List installed sources by name, or guide first-time setup.
 *
 * @param plugins Installed plugins and saved list addresses.
 * @param callbacks Actions for opening sources, plugins and settings.
 * @param modifier Layout for this page.
 * @param frame Bottom padding and repeat taps for this tab.
 */
@Composable
internal fun BrowseScreen(
    plugins: PluginStore,
    callbacks: BrowseCallbacks,
    modifier: Modifier = Modifier,
    frame: TabFrame = TabFrame()
) = MainPage(
    R.string.browse,
    modifier,
    frame,
    action = {
        IconCapsule {
            PlainIconButton(
                R.drawable.ph_puzzle_piece,
                stringResource(R.string.plugins),
                callbacks.onPlugins
            )
            SettingsGear(callbacks.onSettings, inCapsule = true)
        }
    }
) {
    val step = plugins.firstStep()
    if (step != null) {
        BrowseSetup(step, callbacks.onPlugins)
        return@MainPage
    }
    val rows = plugins.installed.sortedBy { it.name.lowercase() }
    SourcesHeading()
    for ((i, plugin) in rows.withIndex()) {
        PressRow(
            { callbacks.onOpen(plugin) },
            Modifier.cardRow(i == 0, i == rows.lastIndex),
            PressRowLayout.Bare
        ) { SourceRow(plugin) }
    }
}

@Composable
private fun BrowseSetup(step: FirstStep, onPlugins: () -> Unit) =
    EmptyNotice(
        R.drawable.ph_compass,
        stringResource(R.string.browse_empty),
        stringResource(step.note)
    ) {
        SonnetButton(stringResource(step.action), onPlugins)
    }

@Composable
private fun SourcesHeading() = Text(
    stringResource(R.string.sources),
    Modifier.padding(top = PageSize.section, bottom = Dimens.spaceSm)
        .semantics { heading() },
    color = SonnetTheme.colors.text,
    style = SonnetTheme.text.heading
)

@Composable
private fun SourceRow(plugin: InstalledPlugin) = PluginLine(
    plugin.name,
    {
        val problem = plugin.health?.takeUnless {
            it.state == HealthState.Working
        }
        HealthNote(problem, plugin.lang)
    },
    plugin.iconUrl
) {
    Icon(
        painterResource(R.drawable.ph_caret_right),
        null,
        Modifier.size(IconSize.medium).mirrorInRtl(),
        SonnetTheme.colors.textSoft
    )
}

internal class BrowseCallbacks(
    val onOpen: (InstalledPlugin) -> Unit,
    val onSettings: () -> Unit,
    val onPlugins: () -> Unit
)
