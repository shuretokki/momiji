package io.github.shuretokki.sonnet.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.appearance.NavigationStyle
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.outlined
import io.github.shuretokki.sonnet.shared.Dimens

private class Tab(
    val key: NavKey,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    @DrawableRes val selectedIcon: Int
)

private val navigationTabs = listOf(
    Tab(
        Home,
        R.string.home,
        R.drawable.ph_house,
        R.drawable.ph_house_fill
    ),
    Tab(
        Browse,
        R.string.browse,
        R.drawable.ph_compass,
        R.drawable.ph_compass_fill
    ),
    Tab(
        Library,
        R.string.library,
        R.drawable.ph_books,
        R.drawable.ph_books_fill
    ),
    Tab(
        Settings,
        R.string.settings,
        R.drawable.ph_gear_six,
        R.drawable.ph_gear_six_fill
    )
)

@Composable
fun SonnetNavigationBar(
    selected: NavKey,
    style: NavigationStyle,
    onSelect: (NavKey) -> Unit,
    modifier: Modifier = Modifier
) = when (style) {
    NavigationStyle.Bar -> TabBar(selected, onSelect, modifier)
    NavigationStyle.Dock -> Dock(selected, false, onSelect, modifier)
    NavigationStyle.Label -> Dock(selected, true, onSelect, modifier)
}

@Composable
private fun TabBar(
    selected: NavKey,
    onSelect: (NavKey) -> Unit,
    modifier: Modifier = Modifier
) = Row(
    modifier.fillMaxWidth().background(SonnetTheme.colors.page)
        .windowInsetsPadding(barInsets).selectableGroup()
) {
    navigationTabs.forEach { tab ->
        BarTab(tab, tab.key == selected, Modifier.weight(1f)) {
            onSelect(tab.key)
        }
    }
}

@Composable
private fun Dock(
    selected: NavKey,
    labels: Boolean,
    onSelect: (NavKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = SonnetTheme.shapes.small
    Row(
        modifier.fillMaxWidth().windowInsetsPadding(barInsets)
            .wrapContentWidth().padding(Dimens.spaceSm)
            .widthIn(max = 320.dp).fillMaxWidth()
            .background(SonnetTheme.colors.card, shape).outlined(shape)
            .padding(Dimens.spaceXs).selectableGroup()
    ) {
        navigationTabs.forEach { tab ->
            val on = tab.key == selected
            val label = labels && on
            val share = if (label) 2f else 1f
            DockTab(tab, on, label, Modifier.weight(share)) {
                onSelect(tab.key)
            }
        }
    }
}

private val barInsets
    @Composable get() = WindowInsets.safeDrawing.only(
        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
    )

@Composable
private fun DockTab(
    tab: Tab,
    selected: Boolean,
    showLabel: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = SonnetTheme.colors
    val tint = if (selected) colors.onHero else colors.textSoft
    val base = modifier.heightIn(min = 50.dp)
        .clip(SonnetTheme.shapes.small)
    val cell = (if (selected) base.background(colors.hero) else base)
        .selectable(selected, role = Role.Tab, onClick = onClick)
        .padding(Dimens.spaceXs)
    Row(
        cell,
        Arrangement.spacedBy(
            Dimens.spaceXs,
            Alignment.CenterHorizontally
        ),
        Alignment.CenterVertically
    ) {
        TabContent(tab, selected, showLabel, tint)
    }
}

@Composable
private fun BarTab(
    tab: Tab,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = SonnetTheme.colors
    val tint = if (selected) colors.action else colors.textSoft
    Column(
        modifier.heightIn(min = 50.dp).clip(SonnetTheme.shapes.small)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .padding(Dimens.spaceXs),
        Arrangement.spacedBy(
            Dimens.spaceXs,
            Alignment.CenterVertically
        ),
        Alignment.CenterHorizontally
    ) {
        TabContent(tab, selected, showLabel = true, tint = tint)
    }
}

@Composable
private fun TabContent(
    tab: Tab,
    selected: Boolean,
    showLabel: Boolean,
    tint: Color
) {
    val label = stringResource(tab.label)
    val glyph = if (selected) tab.selectedIcon else tab.icon
    Icon(
        painterResource(glyph),
        if (showLabel) null else label,
        Modifier.size(22.dp),
        tint
    )
    if (showLabel) {
        Text(
            label,
            color = tint,
            style = SonnetTheme.text.label,
            textAlign = TextAlign.Center
        )
    }
}
