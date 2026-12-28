package io.github.shuretokki.momiji.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.appearance.NavigationStyle
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.RowSize
import io.github.shuretokki.momiji.design.pickQuiet
import io.github.shuretokki.momiji.design.pickRow
import io.github.shuretokki.momiji.design.surface
import io.github.shuretokki.momiji.design.tabTintSpring
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Show Home, Browse, Library, and Search in a bar or floating dock.
 *
 * @param selected Key of a main tab to mark as active.
 * @param style Layout for tabs and any reading shortcut.
 * @param onSelect Action for any tab press, even on an active tab.
 * @param modifier Layout for this navigation bar or dock.
 * @param reading Reading shortcut and history for Split, if available.
 */
@Composable
internal fun MomijiNavigationBar(
    selected: NavKey,
    style: NavigationStyle,
    onSelect: (NavKey) -> Unit,
    modifier: Modifier = Modifier,
    reading: ContinueReading? = null
) = when (style) {
    NavigationStyle.Split, NavigationStyle.Pages -> SplitBar(
        selected,
        onSelect,
        reading,
        modifier
    )

    NavigationStyle.Bar -> TabBar(selected, onSelect, modifier)
}

internal val DOCK_FADE_RISE = 24.dp
private const val DOCK_FADE_END = 0.4f

private class Tab(
    val key: NavKey,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    @DrawableRes val selectedIcon: Int
)

private val TAB_HEIGHT = 50.dp
internal val DOCK_HEIGHT = TAB_HEIGHT + Dimens.spaceXs * 2

private val navigationTabs = listOf(
    Tab(
        Home,
        R.string.home,
        R.drawable.solar_home_2,
        R.drawable.solar_home_2_fill
    ),
    Tab(
        Browse,
        R.string.browse,
        R.drawable.solar_compass,
        R.drawable.solar_compass_fill
    ),
    Tab(
        Library,
        R.string.library,
        R.drawable.solar_notebook_bookmark,
        R.drawable.solar_notebook_bookmark_fill
    ),
    Tab(
        Search,
        R.string.search,
        R.drawable.solar_magnifier,
        R.drawable.solar_magnifier_fill
    )
)

@Composable
private fun TabBar(
    selected: NavKey,
    onSelect: (NavKey) -> Unit,
    modifier: Modifier = Modifier
) = Row(
    modifier.fillMaxWidth().background(MomijiTheme.colors.page)
        .windowInsetsPadding(barInsets).selectableGroup()
) {
    navigationTabs.forEach { tab ->
        BarTab(
            tab,
            tab.key == selected,
            onClick = { onSelect(tab.key) },
            modifier = Modifier.weight(1f)
        )
    }
}

internal val barInsets
    @Composable get() = WindowInsets.safeDrawing.only(
        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
    )

@Composable
private fun BarTab(
    tab: Tab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MomijiTheme.colors
    val tint = tabTint(selected, colors.action)
    Column(
        modifier.heightIn(min = TAB_HEIGHT).clip(
            MomijiTheme.shapes.small
        )
            .pickRow(selected, Role.Tab, onClick)
            .padding(Dimens.spaceXs),
        Arrangement.spacedBy(
            Dimens.spaceXs,
            Alignment.CenterVertically
        ),
        Alignment.CenterHorizontally
    ) {
        TabIcon(tab, selected, labelled = true, tint)
        TabLabel(tab, tint)
    }
}

/**
 * Fade content out from just above a floating dock.
 *
 * @return Modifier that draws a fade into this theme's page color.
 */
@Composable
internal fun Modifier.dockFade(): Modifier {
    val page = MomijiTheme.colors.page
    return drawBehind {
        val top = -DOCK_FADE_RISE.toPx()
        val fade = Brush.verticalGradient(
            listOf(page.copy(alpha = 0f), page),
            startY = top,
            endY = size.height * DOCK_FADE_END
        )
        val area = Size(size.width, size.height - top)
        drawRect(fade, Offset(0f, top), area)
    }
}

/**
 * Mark an active page with a filled icon in a floating tab group.
 *
 * @param selected Key of a main tab to mark as active.
 * @param onSelect Action for any tab press, including a repeat press.
 * @param modifier Layout for this capsule.
 */
@Composable
internal fun SplitTabs(
    selected: NavKey,
    onSelect: (NavKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MomijiTheme.colors
    Row(
        modifier.surface(MomijiTheme.shapes.small, colors.card)
            .padding(Dimens.spaceXs).selectableGroup()
    ) {
        navigationTabs.forEach { tab ->
            val on = tab.key == selected
            Box(
                Modifier.width(RowSize.touch).heightIn(min = TAB_HEIGHT)
                    .pickQuiet(on, Role.Tab) { onSelect(tab.key) },
                Alignment.Center
            ) { TabIcon(tab, on, false, tabTint(on, colors.text)) }
        }
    }
}

@Composable
private fun tabTint(selected: Boolean, active: Color): Color {
    val soft = MomijiTheme.colors.textSoft
    val tint = if (selected) active else soft
    return animateColorAsState(tint, tabTintSpring).value
}

@Composable
private fun TabIcon(
    tab: Tab,
    selected: Boolean,
    labelled: Boolean,
    tint: Color
) = Icon(
    painterResource(if (selected) tab.selectedIcon else tab.icon),
    if (labelled) null else stringResource(tab.label),
    Modifier.size(IconSize.large),
    tint
)

@Composable
private fun TabLabel(tab: Tab, tint: Color) = Text(
    stringResource(tab.label),
    color = tint,
    maxLines = 1,
    softWrap = false,
    style = MomijiTheme.text.label,
    textAlign = TextAlign.Center
)
