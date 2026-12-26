package io.github.shuretokki.sonnet.reader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import io.github.shuretokki.sonnet.design.SonnetColors
import io.github.shuretokki.sonnet.design.onPage
import kotlinx.serialization.Serializable

private const val PERCENT = 100f
private const val INK_SHARE = 0.87f
private const val EASY_CONTRAST = 7f
private const val GLARE = 0.05f
internal val customHueDeg = 0..360
internal val customPercent = 0..100

/** Page color with a text color that reads well on it. */
internal data class ReaderPalette(val page: Color, val text: Color)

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

    fun clamped() = CustomPage(
        hueDeg.coerceIn(customHueDeg),
        strengthPercent.coerceIn(customPercent),
        brightnessPercent.coerceIn(customPercent)
    )

    fun palette(): ReaderPalette {
        val page = color
        val ink = listOf(Color.Black, Color.White)
            .maxBy { contrast(page, it) }
        val soft = lerp(page, ink, INK_SHARE)
        val easy = contrast(page, soft) >= EASY_CONTRAST
        return ReaderPalette(page, if (easy) soft else ink)
    }
}

/** Compare two colors as WCAG does. 1 is equal, 21 is black on white. */
internal fun contrast(a: Color, b: Color): Float {
    val shades = listOf(a, b).map { it.luminance() + GLARE }
    return shades.max() / shades.min()
}

internal fun ReaderSettings.palette(
    choice: ReaderBackground,
    app: SonnetColors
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

internal fun ReaderSettings.colors(app: SonnetColors): SonnetColors {
    if (background == ReaderBackground.App) return app
    val (page, text) = palette(background, app)
    return app.onPage(page, text)
}
