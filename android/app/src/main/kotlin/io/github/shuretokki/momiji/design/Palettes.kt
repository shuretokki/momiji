package io.github.shuretokki.momiji.design

import android.graphics.Color as AndroidColor
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.github.shuretokki.momiji.appearance.Appearance
import io.github.shuretokki.momiji.appearance.Scheme
import io.github.shuretokki.momiji.appearance.Style
import io.github.shuretokki.momiji.shared.DarkColors
import io.github.shuretokki.momiji.shared.LightColors

/**
 * Pick a palette for a style and its light or dark mode.
 *
 * @param look Appearance with a style and optional flat edges.
 * @param dark Whether to use a dark palette.
 * @return Palette for this style and mode, with flat edges if this is
 *     a flat Crisp dark appearance.
 */
internal fun paletteFor(look: Appearance, dark: Boolean): Palette =
    when (look.style) {
        Style.Crisp if !dark -> CrispLight
        Style.Crisp if look.flat -> CrispFlatDark
        Style.Crisp -> CrispDark
        Style.Soft -> if (dark) SoftDark else SoftLight
    }

/**
 * Pick a base color for a named or wallpaper scheme.
 *
 * @param scheme Color scheme selected in appearance settings.
 * @param accent System wallpaper color, or null if unavailable.
 * @return Seed for this scheme, or brown if wallpaper has no accent.
 */
internal fun paletteSeed(scheme: Scheme, accent: Color?) = when {
    scheme != Scheme.Wallpaper -> SchemeSeeds.getValue(scheme)
    accent == null -> BrownSeed
    else -> wallpaperSeed(accent)
}

/**
 * Set a shared hue and adjustments for tones in one scheme.
 *
 * @property hue Base hue in degrees for this scheme.
 * @property depth Multiplier for each tone's saturation.
 * @property lift Multiplier for each tone's lightness.
 */
internal data class PaletteSeed(
    val hue: Float,
    val depth: Float = 1f,
    val lift: Float = 1f
)

internal fun interface PaletteColor {
    /**
     * Read a palette color as a color ready to draw.
     *
     * @param seed Hue and tone adjustments for this scheme.
     * @return Color for this scheme or a fixed color for all schemes.
     */
    fun resolve(seed: PaletteSeed): Color
}

private const val VIVID_LIGHTNESS = 0.5f

internal data class Tone(
    val saturation: Float,
    val lightness: Float,
    val alpha: Float = 1f
) : PaletteColor {
    override fun resolve(seed: PaletteSeed): Color = Color.hsl(
        seed.hue,
        (saturation * seed.depth).coerceAtMost(1f),
        lightness.lifted(seed),
        alpha
    )
}

/**
 * Apply a scheme's lift without pushing dark tones past vivid fills.
 *
 * @param seed Scheme that sets a lightness multiplier.
 * @return Lightness fraction capped at its original value or
 *     [VIVID_LIGHTNESS], whichever is higher.
 */
internal fun Float.lifted(seed: PaletteSeed) =
    (this * seed.lift).coerceAtMost(maxOf(this, VIVID_LIGHTNESS))

internal data class Neutrals(
    val page: PaletteColor,
    val card: PaletteColor,
    val raised: PaletteColor,
    val text: PaletteColor,
    val textSoft: PaletteColor
)

/**
 * Fill a main action with a gradient if both later stops exist.
 *
 * @property start First color, also used alone for a solid fill.
 * @property middle Middle color, or null for a solid fill.
 * @property end Outer color, or null for a solid fill.
 */
internal data class HeroStops(
    val start: Tone,
    val middle: Tone? = null,
    val end: Tone? = null
)

/** Outline that runs from a top color to a bottom color. */
@Immutable
data class Edge(val top: Color, val bottom: Color = top)

/** Colors of one style in one mode. */
internal data class Palette(
    val neutrals: Neutrals,
    val action: Tone,
    val hero: HeroStops,
    val edge: (PaletteSeed) -> Edge,
    val shine: Brush? = null,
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
    edge = {
        Edge(Color(color = 0x47FFFFFF), Color(color = 0x14FFFFFF))
    },
    shine = Brush.verticalGradient(
        colors = listOf(
            Color(color = 0x17FFFFFF),
            Color(color = 0x05FFFFFF)
        )
    )
)

private val CrispFlatDark = CrispDark.copy(
    edge = { Edge(Color(color = 0x1FFFFFFF)) },
    shine = null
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
    edge = {
        Edge(Color(color = 0x1F000000), Color(color = 0x3D000000))
    },
    shine = Brush.verticalGradient(
        colors = listOf(
            Color(color = 0x0FFFFFFF),
            Color(color = 0x00FFFFFF)
        )
    )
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
    edge = { Edge(Color.Transparent) },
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
    edge = { Edge(Color.Transparent) }
)

private const val WALLPAPER_MIN_SATURATION = 0.08f
private const val WALLPAPER_BASE_DEPTH = 0.8f
private val BrownSeed = PaletteSeed(
    hue = 22f,
    depth = 1.3f,
    lift = 0.94f
)
private val SchemeSeeds = mapOf(
    Scheme.Green to PaletteSeed(hue = 142f),
    Scheme.Blue to PaletteSeed(
        hue = 211f,
        depth = 1.6f,
        lift = 1.65f
    ),
    Scheme.Purple to PaletteSeed(hue = 268f),
    Scheme.Red to PaletteSeed(hue = 8f),
    Scheme.Brown to BrownSeed,
    Scheme.Grey to PaletteSeed(hue = 0f, depth = 0f)
)

private fun wallpaperSeed(accent: Color): PaletteSeed {
    val hsv = FloatArray(size = 3)
    AndroidColor.colorToHSV(accent.toArgb(), hsv)
    val (hue, sat) = hsv
    val vivid = sat >= WALLPAPER_MIN_SATURATION
    return PaletteSeed(
        hue,
        depth = if (vivid) {
            (WALLPAPER_BASE_DEPTH + sat).coerceAtMost(1f)
        } else {
            0f
        }
    )
}
