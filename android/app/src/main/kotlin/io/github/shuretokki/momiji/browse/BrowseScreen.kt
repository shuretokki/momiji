package io.github.shuretokki.momiji.browse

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
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.EmptyNotice
import io.github.shuretokki.momiji.design.IconCapsule
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MainPage
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageSize
import io.github.shuretokki.momiji.design.PlainIconButton
import io.github.shuretokki.momiji.design.PressRow
import io.github.shuretokki.momiji.design.PressRowLayout
import io.github.shuretokki.momiji.design.SettingsGear
import io.github.shuretokki.momiji.design.TabFrame
import io.github.shuretokki.momiji.design.cardRow
import io.github.shuretokki.momiji.design.mirrorInRtl
import io.github.shuretokki.momiji.plugin.HealthState
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.PluginStore
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.FirstStep
import io.github.shuretokki.momiji.source.firstStep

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
                R.drawable.solar_puzzle,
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
        R.drawable.solar_compass,
        stringResource(R.string.browse_empty),
        stringResource(step.note)
    ) {
        MomijiButton(stringResource(step.action), onPlugins)
    }

@Composable
private fun SourcesHeading() = Text(
    stringResource(R.string.sources),
    Modifier.padding(top = PageSize.section, bottom = Dimens.spaceSm)
        .semantics { heading() },
    color = MomijiTheme.colors.text,
    style = MomijiTheme.text.heading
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
        painterResource(R.drawable.solar_alt_arrow_right),
        null,
        Modifier.size(IconSize.medium).mirrorInRtl(),
        MomijiTheme.colors.textSoft
    )
}

internal class BrowseCallbacks(
    val onOpen: (InstalledPlugin) -> Unit,
    val onSettings: () -> Unit,
    val onPlugins: () -> Unit
)
