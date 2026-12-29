package io.github.shuretokki.momiji.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.Fade
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiIconButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PageBack
import io.github.shuretokki.momiji.design.PageTitle
import io.github.shuretokki.momiji.design.PageTop
import io.github.shuretokki.momiji.design.SpokenStatus
import io.github.shuretokki.momiji.design.SubPage
import io.github.shuretokki.momiji.design.TabPage
import io.github.shuretokki.momiji.design.WelcomeTop
import io.github.shuretokki.momiji.design.mirrorInRtl
import io.github.shuretokki.momiji.design.searchResultText
import io.github.shuretokki.momiji.design.softBar
import io.github.shuretokki.momiji.design.surface
import io.github.shuretokki.momiji.design.tabScroll
import io.github.shuretokki.momiji.design.topBarShade
import io.github.shuretokki.momiji.shared.Dimens

private val PAGE_SAMPLE_HEIGHT_DP = 216.dp
private const val SAMPLE_ROWS = 10

internal val foundationSamples = listOf(
    Sample("PageTop", "A button strip followed by a two-line title.") {
        PageTop("Reading lists from your favorite sources")
    },
    Sample("WelcomeTop", "Our mark, a greeting and one line of news.") {
        WelcomeTop("Good evening", "3 new chapters")
    },
    Sample("PageTitle", "Scrolls away on a page with Back.") {
        PageTitle("Appearance")
    },
    Sample("PinnedPage", "Scroll to shade Back and show a title.") {
        Box(Modifier.heightIn(max = PAGE_SAMPLE_HEIGHT_DP)) {
            SubPage("Reading lists from your favorite sources", {}) {
                repeat(SAMPLE_ROWS) { Text("A light at Alder Halt") }
            }
        }
    },
    Sample("TabPage", "Scroll to shade behind pinned buttons.") {
        val scroll = rememberScrollState()
        Box(Modifier.heightIn(max = PAGE_SAMPLE_HEIGHT_DP)) {
            TabPage(remember(scroll) { scroll.tabScroll() }, action = {
                MomijiIconButton(R.drawable.solar_add, "Add", {})
            }) {
                Column(Modifier.verticalScroll(scroll)) {
                    PageTop("Library")
                    repeat(SAMPLE_ROWS) {
                        Text("A light at Alder Halt")
                    }
                }
            }
        }
    },
    Sample("PageBack", "Back, for pages that draw their own bar.") {
        PageBack({})
    },
    Sample("softBar", "Use a solid backing over chapter content.") {
        val c = MomijiTheme.colors
        Box(Modifier.background(c.raised)) {
            PageBack({}, Modifier.fillMaxWidth().softBar(c.page))
        }
    },
    Sample("topBarShade", "A top bar at rest and after scrolling.") {
        val c = MomijiTheme.colors
        Column(
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm)
        ) {
            for (px in listOf(0f, Float.POSITIVE_INFINITY)) {
                PageBack(
                    {},
                    Modifier.fillMaxWidth().background(c.raised)
                        .topBarShade { px }
                )
            }
        }
    },
    Sample("Colors", "Pages read colors from MomijiTheme only.") {
        Colors()
    },
    Sample(
        "Text styles",
        "Pick by role: name for rows, setting for settings, note for " +
            "soft text."
    ) {
        TextStyles()
    },
    Sample("Spacing", "Gaps between parts of a page.") {
        Spacing()
    },
    Sample(
        "IconSize",
        "Small sits in text, medium in rows, large alone."
    ) { IconSizes() },
    Sample(
        "Fade",
        "Faint for dividers, tint behind a color, off for controls " +
            "that cannot be used."
    ) { Fades() },
    Sample(
        "Corners",
        "Use surface to fill, clip and outline shapes."
    ) {
        Corners()
    },
    Sample(
        "mirrorInRtl",
        "Arrows follow reading direction. Left to right comes first."
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.spaceMd)
        ) {
            for (dir in LayoutDirection.entries) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides dir
                ) {
                    Icon(
                        painterResource(
                            R.drawable.solar_alt_arrow_right
                        ),
                        null,
                        Modifier.size(IconSize.medium).mirrorInRtl()
                    )
                }
            }
        }
    },
    Sample(
        "SpokenStatus",
        "Announce a result count without drawing text."
    ) {
        var count by remember { mutableIntStateOf(0) }
        Box {
            MomijiButton("Change count", { count = 1 - count })
            SpokenStatus(searchResultText(count))
        }
    }
)

@Composable
private fun Colors() {
    val c = MomijiTheme.colors
    val swatches = listOf(
        "page" to SolidColor(c.page),
        "card" to SolidColor(c.card),
        "raised" to SolidColor(c.raised),
        "text" to SolidColor(c.text),
        "textSoft" to SolidColor(c.textSoft),
        "action" to SolidColor(c.action),
        "outline.top" to SolidColor(c.outline.top),
        "outline.bottom" to SolidColor(c.outline.bottom),
        "shine" to c.shine,
        "heroStart" to SolidColor(c.heroStart),
        "heroMiddle" to c.heroMiddle?.let(::SolidColor),
        "heroEnd" to c.heroEnd?.let(::SolidColor),
        "warning" to SolidColor(c.warning),
        "onHero" to SolidColor(c.onHero),
        "edge" to c.edge,
        "hero" to c.hero
    )
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm)) {
        for ((name, fill) in swatches) Swatch(name, fill)
    }
}

@Composable
private fun Swatch(name: String, fill: Brush?) = Row(
    horizontalArrangement = Arrangement.spacedBy(Dimens.spaceSm),
    verticalAlignment = Alignment.CenterVertically
) {
    val tile = Modifier.size(Dimens.spaceLg)
        .border(Dp.Hairline, MomijiTheme.colors.textSoft)
    Box(if (fill == null) tile else tile.background(fill))
    TokenLabel(if (fill == null) "$name (unset)" else name)
}

@Composable
private fun TextStyles() {
    val t = MomijiTheme.text
    val styles = listOf(
        "display" to t.display,
        "title" to t.title,
        "heading" to t.heading,
        "name" to t.name,
        "body" to t.body,
        "setting" to t.setting,
        "note" to t.note,
        "label" to t.label
    )
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)) {
        for ((name, style) in styles) {
            Text(name, color = MomijiTheme.colors.text, style = style)
        }
    }
}

@Composable
private fun Spacing() {
    val spaces = listOf(
        "spaceXs" to Dimens.spaceXs,
        "spaceSm" to Dimens.spaceSm,
        "spaceTile" to Dimens.spaceTile,
        "spaceMd" to Dimens.spaceMd,
        "spaceLg" to Dimens.spaceLg,
        "spaceXl" to Dimens.spaceXl
    )
    val ink = MomijiTheme.colors.action
    val inset = Arrangement.spacedBy(Dimens.spaceXs)
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm)) {
        for ((name, gap) in spaces) {
            Column(verticalArrangement = inset) {
                TokenLabel("$name (${gap.value.toInt()} dp)")
                Box(Modifier.size(gap, Dimens.spaceXs).background(ink))
            }
        }
    }
}

@Composable
private fun IconSizes() {
    val sizes = listOf(
        "small" to IconSize.small,
        "medium" to IconSize.medium,
        "large" to IconSize.large
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(Dimens.spaceMd),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for ((name, size) in sizes) {
            Icon(
                painterResource(R.drawable.solar_notebook_bookmark),
                null,
                Modifier.size(size)
            )
            TokenLabel(name)
        }
    }
}

@Composable
private fun Fades() {
    val ink = MomijiTheme.colors.text
    val fades = listOf(
        "FAINT" to Fade.FAINT,
        "TINT" to Fade.TINT,
        "OFF" to Fade.OFF
    )
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.spaceSm)) {
        for ((name, share) in fades) {
            Swatch(name, SolidColor(ink.copy(alpha = share)))
        }
    }
}

@Composable
private fun Corners() {
    val s = MomijiTheme.shapes
    val shapes = listOf(
        "small" to s.small,
        "medium" to s.medium,
        "large" to s.large
    )
    val fill = MomijiTheme.colors.card
    val gap = Arrangement.spacedBy(Dimens.spaceMd)
    val inner = Arrangement.spacedBy(Dimens.spaceXs)
    FlowRow(horizontalArrangement = gap, verticalArrangement = gap) {
        for ((name, shape) in shapes) {
            Column(
                verticalArrangement = inner,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.size(Dimens.spaceXl * 2, Dimens.spaceXl)
                        .surface(shape, fill)
                )
                TokenLabel(name)
            }
        }
    }
}

@Composable
private fun TokenLabel(name: String) = Text(
    name,
    color = MomijiTheme.colors.text,
    style = MomijiTheme.text.label
)
