package io.github.shuretokki.sonnet.design

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import io.github.shuretokki.sonnet.appearance.Scheme
import io.github.shuretokki.sonnet.appearance.Style

private const val MAX_LUMINANCE_WITH_WHITE_TEXT = 1.05f / 4.5f - 0.05f
private const val FILL_LIGHTNESS_STEP = 0.01f

@Immutable
@ConsistentCopyVisibility
data class SonnetColors internal constructor(
    val dark: Boolean,
    val page: Color,
    val card: Color,
    val raised: Color,
    val text: Color,
    val textSoft: Color,
    val action: Color,
    val edge: Brush,
    val shine: Brush?,
    val heroStart: Color,
    val heroEnd: Color,
    val heroMiddle: Color? = null,
    val pageFill: Brush = SolidColor(page)
) {
    val onHero = Color.White
    val hero = heroMiddle?.let { Glow(heroStart, it, heroEnd) }
        ?: Brush.verticalGradient(listOf(heroStart, heroEnd))
}

fun sonnetColors(
    style: Style,
    scheme: Scheme,
    dark: Boolean,
    blackPage: Boolean = false,
    wallpaperAccent: Color? = null
): SonnetColors {
    val palette = paletteFor(style, dark)
    val raw = paletteSeed(scheme, wallpaperAccent)
    val seed = raw.copy(
        depth = raw.depth.coerceAtMost(palette.depthLimit)
    )
    val black = blackPage && palette.supportsBlackPage
    val neutrals = palette.neutrals
    val page = if (black) Color.Black else neutrals.page.resolve(seed)
    val stops = palette.hero
    return SonnetColors(
        dark = dark,
        page = page,
        card = neutrals.card.resolve(seed),
        raised = neutrals.raised.resolve(seed),
        text = neutrals.text.resolve(seed),
        textSoft = neutrals.textSoft.resolve(seed),
        action = palette.action.resolve(seed),
        edge = palette.edge(seed),
        shine = palette.shine,
        pageFill = if (black) {
            SolidColor(page)
        } else {
            palette.pageStops?.gradient(seed, page) ?: SolidColor(page)
        },
        heroStart = heroColor(
            seed.hue,
            stops.start.saturation * seed.depth,
            stops.start.lightness
        ),
        heroEnd = stops.end.resolve(seed),
        heroMiddle = stops.middle?.resolve(seed)
    )
}

private fun heroColor(hue: Float, sat: Float, lightness: Float): Color {
    var light = lightness
    var fill = Color.hsl(hue, sat, light)
    while (fill.luminance() > MAX_LUMINANCE_WITH_WHITE_TEXT) {
        light -= FILL_LIGHTNESS_STEP
        fill = Color.hsl(hue, sat, light)
    }
    return fill
}
