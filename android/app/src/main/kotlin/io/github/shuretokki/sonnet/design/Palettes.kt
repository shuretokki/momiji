package io.github.shuretokki.sonnet.design

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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

internal data class HeroStops(
    val start: Tone,
    val end: Tone,
    val middle: Tone? = null
)

internal data class PageStops(
    val top: Tone,
    val middle: Tone? = null,
    val bottom: Tone? = null
) {
    fun gradient(seed: PaletteSeed, page: Color): Brush =
        Brush.verticalGradient(
            Pair(first = 0f, second = top.resolve(seed)),
            Pair(first = 0.3f, second = middle?.resolve(seed) ?: page),
            Pair(first = 1f, second = bottom?.resolve(seed) ?: page)
        )
}

internal data class Palette(
    val neutrals: Neutrals,
    val action: Tone,
    val hero: HeroStops,
    val edge: (PaletteSeed) -> Brush,
    val shine: Brush? = null,
    val pageStops: PageStops? = null,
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
    edge = {
        Brush.verticalGradient(
            colors = listOf(
                Color(color = 0x47FFFFFF),
                Color(color = 0x14FFFFFF)
            )
        )
    },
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
    edge = {
        Brush.verticalGradient(
            colors = listOf(
                Color(color = 0x1F000000),
                Color(color = 0x3D000000)
            )
        )
    },
    shine = Brush.verticalGradient(
        colors = listOf(
            Color(color = 0x0FFFFFFF),
            Color(color = 0x00FFFFFF)
        )
    ),
    depthLimit = 1f
)

private val SoftDark = Palette(
    neutrals = Neutrals(
        page = Tone(saturation = 0.22f, lightness = 0.035f),
        card = Tone(saturation = 0.16f, lightness = 0.11f),
        raised = Tone(saturation = 0.15f, lightness = 0.2f),
        text = Color.White.fixed(),
        textSoft = Tone(saturation = 0.09f, lightness = 0.75f)
    ),
    action = Tone(saturation = 0.29f, lightness = 0.77f),
    hero = HeroStops(
        start = Tone(saturation = 0.12f, lightness = 0.46f),
        end = Tone(saturation = 0.14f, lightness = 0.33f)
    ),
    edge = { SolidColor(Color(color = 0x30FFFFFF)) },
    pageStops = PageStops(
        top = Tone(saturation = 0.22f, lightness = 0.135f),
        middle = Tone(saturation = 0.21f, lightness = 0.055f),
        bottom = Tone(saturation = 0.2f, lightness = 0.02f)
    ),
    supportsBlackPage = true
)

private val SoftLightOutline = Tone(
    saturation = 0.2f,
    lightness = 0.2f,
    alpha = 0.2f
)

private val SoftLight = Palette(
    neutrals = Neutrals(
        page = Tone(saturation = 0.22f, lightness = 0.97f),
        card = Tone(saturation = 0.22f, lightness = 0.92f),
        raised = Tone(saturation = 0.22f, lightness = 0.86f),
        text = Tone(saturation = 0.25f, lightness = 0.09f),
        textSoft = Tone(saturation = 0.09f, lightness = 0.36f)
    ),
    action = Tone(saturation = 0.32f, lightness = 0.27f),
    hero = HeroStops(
        start = Tone(saturation = 0.17f, lightness = 0.4f),
        end = Tone(saturation = 0.2f, lightness = 0.29f)
    ),
    edge = { SolidColor(SoftLightOutline.resolve(it)) },
    pageStops = PageStops(
        top = Tone(saturation = 0.24f, lightness = 0.89f)
    )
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
