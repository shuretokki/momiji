package io.github.shuretokki.sonnet.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.appearance.NavigationStyle
import io.github.shuretokki.sonnet.design.IconSize
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.dockFadeSpring
import io.github.shuretokki.sonnet.design.dockSpring
import io.github.shuretokki.sonnet.design.pickQuiet
import io.github.shuretokki.sonnet.design.pickRow
import io.github.shuretokki.sonnet.design.surface
import io.github.shuretokki.sonnet.design.tabSizeSpring
import io.github.shuretokki.sonnet.design.tabTintSpring
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Show Home, Browse, Library, and Search in a bar or floating dock.
 *
 * @param selected Key of a main tab to mark as active.
 * @param style Full-width bar or dock with optional active tab label.
 * @param onSelect Action for any tab press, even on an active tab.
 * @param modifier Layout for this navigation bar or dock.
 */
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

private val DOCK_WIDTH = 320.dp
internal val DOCK_FADE_RISE = 24.dp
private const val DOCK_FADE_END = 0.4f

private class Tab(
    val key: NavKey,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    @DrawableRes val selectedIcon: Int
)

private val TAB_HEIGHT = 50.dp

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
        Search,
        R.string.search,
        R.drawable.ph_magnifying_glass,
        R.drawable.ph_magnifying_glass_fill
    )
)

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
        BarTab(
            tab,
            tab.key == selected,
            onClick = { onSelect(tab.key) },
            modifier = Modifier.weight(1f)
        )
    }
}

private val barInsets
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
    val colors = SonnetTheme.colors
    val tint = tabTint(selected, colors.action)
    Column(
        modifier.heightIn(min = TAB_HEIGHT).clip(
            SonnetTheme.shapes.small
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

@Composable
private fun Dock(
    selected: NavKey,
    labels: Boolean,
    onSelect: (NavKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = SonnetTheme.shapes.small
    val textScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    Row(
        modifier.fillMaxWidth().dockFade()
            .windowInsetsPadding(barInsets).wrapContentWidth().padding(
                Dimens.spaceSm
            )
            .widthIn(max = DOCK_WIDTH * textScale).fillMaxWidth()
            .surface(shape, SonnetTheme.colors.card)
            .padding(Dimens.spaceXs).dockHighlight(selected, labels)
            .selectableGroup()
    ) {
        navigationTabs.forEach { tab ->
            val on = tab.key == selected
            val label = labels && on
            val share by animateFloatAsState(
                if (label) 2f else 1f,
                dockSpring
            )
            DockTab(
                tab,
                on,
                label,
                onClick = { onSelect(tab.key) },
                modifier = Modifier.weight(share)
            )
        }
    }
}

/**
 * Fade content out from just above a floating dock.
 *
 * @return Modifier that draws a fade into this theme's page color.
 */
@Composable
private fun Modifier.dockFade(): Modifier {
    val page = SonnetTheme.colors.page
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
 * Draw one highlight that glides to a selected tab.
 *
 * @param selected Key of a main tab to highlight.
 * @param labels Whether to make this highlight wide enough for a label.
 * @return Modifier that draws a highlight behind this tab's content.
 */
@Composable
private fun Modifier.dockHighlight(
    selected: NavKey,
    labels: Boolean
): Modifier {
    val idx = navigationTabs.indexOfFirst { it.key == selected }
    val pos by animateFloatAsState(idx.toFloat(), dockSpring)
    val shape = SonnetTheme.shapes.small
    val brush = SonnetTheme.colors.hero
    val span = if (labels) 2 else 1
    val total = navigationTabs.size + span - 1
    return drawBehind {
        val unit = size.width / total
        val area = Size(unit * span, size.height)
        val x = unit * pos
        val rtl = layoutDirection == LayoutDirection.Rtl
        translate(if (rtl) size.width - area.width - x else x) {
            val pill = shape.createOutline(area, layoutDirection, this)
            drawOutline(pill, brush)
        }
    }
}

@Composable
private fun DockTab(
    tab: Tab,
    selected: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SonnetTheme.colors
    val tint = tabTint(selected, colors.onHero)
    val cell = modifier.heightIn(min = TAB_HEIGHT)
        .clip(SonnetTheme.shapes.small)
        .pickQuiet(selected, Role.Tab, onClick = onClick)
        .padding(Dimens.spaceXs)
    Row(
        cell,
        Arrangement.Center,
        Alignment.CenterVertically
    ) {
        TabIcon(tab, selected, showLabel, tint)
        AnimatedVisibility(
            showLabel,
            enter = fadeIn(dockFadeSpring) +
                expandHorizontally(tabSizeSpring),
            exit = fadeOut(dockFadeSpring) +
                shrinkHorizontally(tabSizeSpring)
        ) {
            TabLabel(
                tab,
                tint,
                Modifier.padding(start = Dimens.spaceXs)
            )
        }
    }
}

@Composable
private fun tabTint(selected: Boolean, active: Color): Color {
    val soft = SonnetTheme.colors.textSoft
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
private fun TabLabel(
    tab: Tab,
    tint: Color,
    modifier: Modifier = Modifier
) = Text(
    stringResource(tab.label),
    modifier,
    color = tint,
    maxLines = 1,
    softWrap = false,
    style = SonnetTheme.text.label,
    textAlign = TextAlign.Center
)
