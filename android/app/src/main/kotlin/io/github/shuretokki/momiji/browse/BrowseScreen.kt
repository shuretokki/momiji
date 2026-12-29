package io.github.shuretokki.momiji.browse

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.EmptyNotice
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MainPage
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageSize
import io.github.shuretokki.momiji.design.PressRow
import io.github.shuretokki.momiji.design.PressRowLayout
import io.github.shuretokki.momiji.design.SettingsGear
import io.github.shuretokki.momiji.design.SubPage
import io.github.shuretokki.momiji.design.TabFrame
import io.github.shuretokki.momiji.design.cardRow
import io.github.shuretokki.momiji.design.mirrorInRtl
import io.github.shuretokki.momiji.design.shapeHeight
import io.github.shuretokki.momiji.design.surface
import io.github.shuretokki.momiji.library.ShelfHeading
import io.github.shuretokki.momiji.plugin.HealthState
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.PluginStore
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.FirstStep
import io.github.shuretokki.momiji.source.firstStep

/**
 * Show discovery links and a preview of locally known genres.
 *
 * If no plugins are installed, show setup guidance instead of cards.
 *
 * @param state Installed sources, known genres, and plugin updates.
 * @param callbacks Actions for opening Browse destinations.
 * @param modifier Layout for this page.
 * @param frame Bottom padding and repeat taps for this tab.
 */
@Composable
internal fun BrowseScreen(
    state: BrowseState,
    callbacks: BrowseCallbacks,
    modifier: Modifier = Modifier,
    frame: TabFrame = TabFrame()
) = MainPage(
    R.string.browse,
    modifier,
    frame,
    action = { SettingsGear(callbacks.onSettings) }
) {
    BrowseSearch(callbacks.onSearch)
    Spacer(Modifier.shapeHeight(Dimens.spaceTile))
    BrowseLinks(state, callbacks)
    val step = state.plugins.firstStep()
    if (step != null) {
        BrowseSetup(step, callbacks.onPlugins)
        return@MainPage
    }
    val known = state.genres.groups
    ShelfHeading(
        stringResource(R.string.browse_genres),
        Modifier.padding(top = PageSize.shelf),
        onMore = callbacks.onAllGenres.takeIf { known.isNotEmpty() }
    )
    if (known.isEmpty()) {
        GenreNotice(callbacks.onSources)
    } else {
        GenreCards(state.genres, callbacks.onGenre)
    }
}

@Composable
private fun BrowseSearch(onClick: () -> Unit) = PressRow(
    onClick,
    Modifier.surface(
        MomijiTheme.shapes.large,
        MomijiTheme.colors.raised
    )
) {
    BrowseIcon(R.drawable.solar_magnifier)
    Text(
        stringResource(R.string.browse_search),
        color = MomijiTheme.colors.textSoft,
        style = MomijiTheme.text.body
    )
}

@Composable
private fun BrowseLinks(
    state: BrowseState,
    callbacks: BrowseCallbacks
) = Column {
    BrowseLink(
        R.drawable.solar_global,
        stringResource(R.string.browse_all_sources),
        stringResource(
            R.string.browse_source_count,
            state.plugins.installed.size
        ),
        first = true,
        onClick = callbacks.onSources
    )
    val count = state.updates
    BrowseLink(
        R.drawable.solar_puzzle,
        stringResource(R.string.plugins),
        if (count > 0) {
            pluralStringResource(R.plurals.browse_updates, count, count)
        } else {
            null
        },
        first = false,
        onClick = callbacks.onPlugins
    )
}

/**
 * Show installed sources with their health and catalog links.
 *
 * If no sources are installed, show setup guidance.
 *
 * @param plugins Installed plugins and saved list addresses.
 * @param onOpen Action to open one source catalog.
 * @param onPlugins Action to manage plugins during setup.
 * @param onBack Action to leave this page.
 */
@Composable
internal fun BrowseSources(
    plugins: PluginStore,
    onOpen: (InstalledPlugin) -> Unit,
    onPlugins: () -> Unit,
    onBack: () -> Unit
) = SubPage(stringResource(R.string.browse_all_sources), onBack) {
    val step = plugins.firstStep()
    if (step != null) {
        BrowseSetup(step, onPlugins)
        return@SubPage
    }
    val rows = plugins.installed.sortedBy { it.name.lowercase() }
    for ((i, plugin) in rows.withIndex()) {
        PressRow(
            { onOpen(plugin) },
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
private fun BrowseLink(
    icon: Int,
    title: String,
    note: String?,
    first: Boolean,
    onClick: () -> Unit
) = PressRow(onClick, Modifier.cardRow(first, !first)) {
    BrowseIcon(icon)
    Text(
        title,
        Modifier.weight(1f),
        color = MomijiTheme.colors.text,
        style = MomijiTheme.text.name
    )
    if (note != null) {
        Text(
            note,
            Modifier.weight(1f),
            color = MomijiTheme.colors.textSoft,
            style = MomijiTheme.text.note,
            textAlign = TextAlign.End
        )
    }
    BrowseCaret()
}

@Composable
private fun BrowseIcon(icon: Int) = Icon(
    painterResource(icon),
    null,
    Modifier.size(IconSize.medium),
    MomijiTheme.colors.textSoft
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
) { BrowseCaret() }

@Composable
private fun BrowseCaret() = Icon(
    painterResource(R.drawable.solar_alt_arrow_right),
    null,
    Modifier.size(IconSize.medium).mirrorInRtl(),
    MomijiTheme.colors.textSoft
)

/**
 * Connect Browse shortcuts to their app destinations.
 *
 * @property onSearch Opens global Search.
 * @property onSources Opens installed sources.
 * @property onSettings Opens app settings.
 * @property onPlugins Opens plugin management.
 * @property onAllGenres Opens all genres.
 * @property onGenre Opens titles with one genre label.
 */
internal class BrowseCallbacks(
    val onSearch: () -> Unit,
    val onSources: () -> Unit,
    val onSettings: () -> Unit,
    val onPlugins: () -> Unit,
    val onAllGenres: () -> Unit,
    val onGenre: (String) -> Unit
)

/**
 * Carry installed sources and discovery metadata for a Browse snapshot.
 *
 * @property plugins Installed plugins and saved list addresses.
 * @property genres Groups with titles from installed sources.
 * @property updates Count of installed plugins with a known update.
 */
@Immutable
internal data class BrowseState(
    val plugins: PluginStore,
    val genres: GenreGroups,
    val updates: Int
)
