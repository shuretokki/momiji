package io.github.shuretokki.momiji.reader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import io.github.shuretokki.momiji.design.MomijiColors
import io.github.shuretokki.momiji.design.onPage
import kotlinx.serialization.Serializable

private const val PERCENT = 100f
private const val INK_SHARE = 0.87f
private const val EASY_CONTRAST = 7f
private const val GLARE = 0.05f
internal val customHueDeg = 0..360
internal val customPercent = 0..100

/** Page behind a chapter. */
@Serializable
internal enum class ReaderBackground {
    App,
    Black,
    Grey,
    Paper,
    White,
    Custom
}

/** Page color with a text color that reads well on it. */
internal data class ReaderPalette(val page: Color, val text: Color)

/** Page color that a person mixed. Its text color follows from it. */
@Serializable
internal data class CustomPage(
    val hueDeg: Int = 215,
    val strengthPercent: Int = 45,
    val brightnessPercent: Int = 16
) {
    val color
        get() = Color.hsv(
            hueDeg.toFloat(),
            strengthPercent / PERCENT,
            brightnessPercent / PERCENT
        )

    /**
     * Bound saved color settings before using them as an HSV color.
     *
     * @return Custom page with hue in [customHueDeg] and saturation
     *     and brightness in [customPercent].
     */
    fun clamped() = CustomPage(
        hueDeg.coerceIn(customHueDeg),
        strengthPercent.coerceIn(customPercent),
        brightnessPercent.coerceIn(customPercent)
    )

    /**
     * Choose readable text for a custom page color.
     *
     * @return Page and softened text colors, using pure black or white
     *     for text if softening reduces contrast too far.
     */
    fun palette(): ReaderPalette {
        val page = color
        val ink = listOf(Color.Black, Color.White)
            .maxBy { contrast(page, it) }
        val soft = lerp(page, ink, INK_SHARE)
        val easy = contrast(page, soft) >= EASY_CONTRAST
        return ReaderPalette(page, if (easy) soft else ink)
    }
}

/**
 * Compare two colors as WCAG does.
 *
 * @param a One color in a text and background pair.
 * @param b Other color in that pair.
 * @return Contrast ratio from 1 for equal luminance to 21 for black
 *     on white.
 */
internal fun contrast(a: Color, b: Color): Float {
    val shades = listOf(a, b).map { it.luminance() + GLARE }
    return shades.max() / shades.min()
}

/**
 * Adapt app colors to this reader's selected page background.
 *
 * @param app Colors from an active app theme.
 * @return Reader colors, or original app colors for App background.
 */
internal fun ReaderSettings.colors(app: MomijiColors): MomijiColors {
    if (background == ReaderBackground.App) return app
    val (page, text) = palette(background, app)
    return app.onPage(page, text)
}

/**
 * Preview readable text and page colors for a background choice.
 *
 * @param choice Background to preview, regardless of selection.
 * @param app Active theme colors used for App background.
 * @return Page and text pair for that preset or saved custom color.
 */
internal fun ReaderSettings.palette(
    choice: ReaderBackground,
    app: MomijiColors
) = when (choice) {
    ReaderBackground.App -> ReaderPalette(app.page, app.text)

    ReaderBackground.Black ->
        ReaderPalette(Color.Black, Color(color = 0xFFCCCCCC))

    ReaderBackground.Grey -> ReaderPalette(
        Color(color = 0xFF222426),
        Color(color = 0xFFD8DADC)
    )

    ReaderBackground.Paper -> ReaderPalette(
        Color(color = 0xFFF5EEE1),
        Color(color = 0xFF302A23)
    )

    ReaderBackground.White ->
        ReaderPalette(Color.White, Color(color = 0xFF202122))

    ReaderBackground.Custom -> custom.palette()
}
