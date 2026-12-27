package io.github.shuretokki.sonnet.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.Fade
import io.github.shuretokki.sonnet.design.IconSize
import io.github.shuretokki.sonnet.design.PageBack
import io.github.shuretokki.sonnet.design.PageTitle
import io.github.shuretokki.sonnet.design.PageTop
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetIconButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.SpokenStatus
import io.github.shuretokki.sonnet.design.SubPage
import io.github.shuretokki.sonnet.design.TabPage
import io.github.shuretokki.sonnet.design.WelcomeTop
import io.github.shuretokki.sonnet.design.mirrorInRtl
import io.github.shuretokki.sonnet.design.searchResultText
import io.github.shuretokki.sonnet.design.softBar
import io.github.shuretokki.sonnet.design.softTopEdge
import io.github.shuretokki.sonnet.design.surface
import io.github.shuretokki.sonnet.design.tabScroll
import io.github.shuretokki.sonnet.shared.Dimens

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
    Sample("PinnedPage", "Scroll to bring a title beside Back.") {
        Box(Modifier.heightIn(max = PAGE_SAMPLE_HEIGHT_DP)) {
            SubPage("Reading lists from your favorite sources", {}) {
                repeat(SAMPLE_ROWS) { Text("A light at Alder Halt") }
            }
        }
    },
    Sample("TabPage", "Buttons stay while a tab scrolls below.") {
        val scroll = rememberScrollState()
        Box(Modifier.heightIn(max = PAGE_SAMPLE_HEIGHT_DP)) {
            TabPage(remember(scroll) { scroll.tabScroll() }, action = {
                SonnetIconButton(R.drawable.ph_plus, "Add", {})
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
    Sample("softBar", "A bar over content. softTopEdge shades below.") {
        val mod = Modifier.softBar(SonnetTheme.colors.page)
        Box(Modifier.softTopEdge({ 1f })) { PageBack({}, mod) }
    },
    Sample("Colors", "Pages read colors from SonnetTheme only.") {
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
                        painterResource(R.drawable.ph_caret_right),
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
        var count by remember { mutableStateOf(0) }
        Box {
            SonnetButton("Change count", { count = 1 - count })
            SpokenStatus(searchResultText(count))
        }
    }
)

@Composable
private fun Colors() {
    val c = SonnetTheme.colors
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
        "pick" to c.pick?.let(::SolidColor),
        "warning" to SolidColor(c.warning),
        "onHero" to SolidColor(c.onHero),
        "onPicked" to SolidColor(c.onPicked),
        "edge" to c.edge,
        "hero" to c.hero,
        "picked" to c.picked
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
        .border(Dp.Hairline, SonnetTheme.colors.textSoft)
    Box(if (fill == null) tile else tile.background(fill))
    TokenLabel(if (fill == null) "$name (unset)" else name)
}

@Composable
private fun TextStyles() {
    val t = SonnetTheme.text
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
            Text(name, color = SonnetTheme.colors.text, style = style)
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
    val ink = SonnetTheme.colors.action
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
                painterResource(R.drawable.ph_books),
                null,
                Modifier.size(size)
            )
            TokenLabel(name)
        }
    }
}

@Composable
private fun Fades() {
    val ink = SonnetTheme.colors.text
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
    val s = SonnetTheme.shapes
    val shapes = listOf(
        "small" to s.small,
        "medium" to s.medium,
        "large" to s.large
    )
    val fill = SonnetTheme.colors.card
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
    color = SonnetTheme.colors.text,
    style = SonnetTheme.text.label
)
