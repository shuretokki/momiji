package io.github.shuretokki.sonnet.design

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import io.github.shuretokki.sonnet.appearance.Scheme
import io.github.shuretokki.sonnet.appearance.Style

private const val MAX_LUMINANCE_WITH_WHITE_TEXT = 1.05f / 4.5f - 0.05f
private val ERROR_ON_DARK = Color(color = 0xFFF2B8B5)
private val ERROR_ON_LIGHT = Color(color = 0xFFB3261E)
private val WARNING_ON_DARK = Color(color = 0xFFF0C065)
private val WARNING_ON_LIGHT = Color(color = 0xFF855700)
private const val CARD_ALPHA = 0.07f
private const val RAISED_ALPHA = 0.18f
private const val EDGE_ALPHA = 0.14f
private const val SOFT_TEXT_ALPHA = 0.78f
private const val ACCENT_TEXT_SHARE = 0.4f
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
    val outline: Edge,
    val shine: Brush?,
    val heroStart: Color,
    val heroMiddle: Color? = null,
    val heroEnd: Color? = null,
    val pick: Color? = null
) {
    val onHero = Color.White

    /** Something works, with a problem worth knowing. */
    val warning = if (dark) WARNING_ON_DARK else WARNING_ON_LIGHT

    /** Something failed, or an action that cannot be taken back. */
    val error = if (dark) ERROR_ON_DARK else ERROR_ON_LIGHT
    val onPicked = if (pick == null) onHero else text
    val edge = Brush.verticalGradient(
        listOf(outline.top, outline.bottom)
    )
    val hero = if (heroMiddle == null || heroEnd == null) {
        SolidColor(heroStart)
    } else {
        Glow(heroStart, heroMiddle, heroEnd)
    }

    /** Fill behind a selected choice. */
    val picked = pick?.let(::SolidColor) ?: hero
}

internal fun SonnetColors.onPage(
    page: Color,
    text: Color
): SonnetColors {
    val card = text.copy(alpha = CARD_ALPHA).compositeOver(page)
    val raised = text.copy(alpha = RAISED_ALPHA).compositeOver(page)
    val isDark = page.luminance() < text.luminance()
    return copy(
        dark = isDark,
        page = page,
        card = card,
        raised = raised,
        text = text,
        textSoft = text.copy(alpha = SOFT_TEXT_ALPHA).compositeOver(
            page
        ),
        action = lerp(heroStart, text, ACCENT_TEXT_SHARE),
        outline = if (pick == null) {
            Edge(text.copy(alpha = EDGE_ALPHA))
        } else {
            outline
        },
        shine = null,
        pick = pick?.let { if (isDark) raised else page }
    )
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
        outline = palette.edge(seed),
        shine = palette.shine,
        pick = palette.pick?.resolve(seed),
        heroStart = heroColor(
            seed.hue,
            stops.start.saturation * seed.depth,
            stops.start.lightness
        ),
        heroEnd = stops.end?.resolve(seed),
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
