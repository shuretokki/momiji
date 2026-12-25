package io.github.shuretokki.sonnet.design

import android.graphics.Color as AndroidColor
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.github.shuretokki.sonnet.appearance.Scheme
import io.github.shuretokki.sonnet.appearance.Style
import io.github.shuretokki.sonnet.shared.DarkColors
import io.github.shuretokki.sonnet.shared.LightColors

internal data class PaletteSeed(val hue: Float, val depth: Float)

internal fun interface PaletteColor {
    fun resolve(seed: PaletteSeed): Color
}

internal data class Tone(
    val saturation: Float,
    val lightness: Float,
    val alpha: Float = 1f
) : PaletteColor {
    override fun resolve(seed: PaletteSeed): Color =
        Color.hsl(seed.hue, saturation * seed.depth, lightness, alpha)
}

internal data class Neutrals(
    val page: PaletteColor,
    val card: PaletteColor,
    val raised: PaletteColor,
    val text: PaletteColor,
    val textSoft: PaletteColor
)

/** Fill for one main action. A start alone gives a flat fill. */
internal data class HeroStops(
    val start: Tone,
    val middle: Tone? = null,
    val end: Tone? = null
)

/** Outline colors for lit corners and for both others. */
@Immutable
data class Edge(val lit: Color, val dim: Color = lit)

/**
 * Colors of one style in one mode.
 *
 * @property pick Fill behind a selected choice. Null uses its hero.
 */
internal data class Palette(
    val neutrals: Neutrals,
    val action: Tone,
    val hero: HeroStops,
    val edge: Edge,
    val shine: Brush? = null,
    val pick: PaletteColor? = null,
    val depthLimit: Float = Float.POSITIVE_INFINITY,
    val supportsBlackPage: Boolean = false
)

private fun Color.fixed() = PaletteColor { this }

private val CrispHero = HeroStops(
    start = Tone(saturation = 0.62f, lightness = 0.33f),
    end = Tone(saturation = 0.4f, lightness = 0.1f),
    middle = Tone(saturation = 0.55f, lightness = 0.2f)
)

private val CrispDark = Palette(
    neutrals = Neutrals(
        page = DarkColors.colorPage.fixed(),
        card = DarkColors.colorCard.fixed(),
        raised = DarkColors.colorRaised.fixed(),
        text = DarkColors.colorText.fixed(),
        textSoft = DarkColors.colorTextSoft.fixed()
    ),
    action = Tone(saturation = 0.6f, lightness = 0.68f),
    hero = CrispHero,
    edge = Edge(
        lit = Color(color = 0x66FFFFFF),
        dim = Color(color = 0x12FFFFFF)
    ),
    shine = Brush.verticalGradient(
        colors = listOf(
            Color(color = 0x17FFFFFF),
            Color(color = 0x05FFFFFF)
        )
    ),
    depthLimit = 1f
)

private val CrispLight = Palette(
    neutrals = Neutrals(
        page = LightColors.colorPage.fixed(),
        card = LightColors.colorCard.fixed(),
        raised = LightColors.colorRaised.fixed(),
        text = LightColors.colorText.fixed(),
        textSoft = LightColors.colorTextSoft.fixed()
    ),
    action = Tone(saturation = 0.7f, lightness = 0.27f),
    hero = CrispHero,
    edge = Edge(
        lit = Color(color = 0x14000000),
        dim = Color(color = 0x3D000000)
    ),
    shine = Brush.verticalGradient(
        colors = listOf(
            Color(color = 0x0FFFFFFF),
            Color(color = 0x00FFFFFF)
        )
    ),
    depthLimit = 1f
)

private val SoftHero =
    HeroStops(start = Tone(saturation = 0.62f, lightness = 0.28f))

private val SoftDark = Palette(
    neutrals = Neutrals(
        page = Color(color = 0xFF111113).fixed(),
        card = Color(color = 0xFF1F1F22).fixed(),
        raised = Color(color = 0xFF2F2F33).fixed(),
        text = Color.White.fixed(),
        textSoft = Color(color = 0xFFA0A0A7).fixed()
    ),
    action = Tone(saturation = 0.6f, lightness = 0.68f),
    hero = SoftHero,
    edge = Edge(Color.Transparent),
    pick = Color(color = 0xFF55555B).fixed(),
    depthLimit = 1f,
    supportsBlackPage = true
)

private val SoftLight = Palette(
    neutrals = Neutrals(
        page = Color.White.fixed(),
        card = Color(color = 0xFFF2F2F7).fixed(),
        raised = Color(color = 0xFFE4E4E9).fixed(),
        text = Color.Black.fixed(),
        textSoft = Color(color = 0xFF66666B).fixed()
    ),
    action = Tone(saturation = 0.7f, lightness = 0.27f),
    hero = SoftHero,
    edge = Edge(Color.Transparent),
    pick = Color.White.fixed(),
    depthLimit = 1f
)

internal fun paletteFor(style: Style, dark: Boolean): Palette =
    when (style) {
        Style.Crisp -> if (dark) CrispDark else CrispLight
        Style.Soft -> if (dark) SoftDark else SoftLight
    }

private const val WALLPAPER_MIN_SATURATION = 0.08f
private const val WALLPAPER_BASE_DEPTH = 0.8f
private val GreenSeed = PaletteSeed(hue = 142f, depth = 1f)
private val SchemeSeeds = mapOf(
    Scheme.Green to GreenSeed,
    Scheme.Blue to PaletteSeed(hue = 214f, depth = 1.7f),
    Scheme.Purple to PaletteSeed(hue = 268f, depth = 1.5f),
    Scheme.Red to PaletteSeed(hue = 8f, depth = 1.8f),
    Scheme.Amber to PaletteSeed(hue = 34f, depth = 1.9f),
    Scheme.Grey to PaletteSeed(hue = 0f, depth = 0f)
)

internal fun paletteSeed(scheme: Scheme, accent: Color?) = when {
    scheme != Scheme.Wallpaper -> SchemeSeeds.getValue(scheme)
    accent == null -> GreenSeed
    else -> wallpaperSeed(accent)
}

private fun wallpaperSeed(accent: Color): PaletteSeed {
    val hsv = FloatArray(size = 3)
    AndroidColor.colorToHSV(accent.toArgb(), hsv)
    val (hue, sat) = hsv
    val vivid = sat >= WALLPAPER_MIN_SATURATION
    return PaletteSeed(
        hue,
        depth = if (vivid) WALLPAPER_BASE_DEPTH + sat else 0f
    )
}
