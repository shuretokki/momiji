package io.github.shuretokki.momiji.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.shuretokki.momiji.appearance.Typeface

/**
 * Draw a cover from a title, set like a book.
 *
 * @param title Novel name. A narrow cover shows its first letter.
 * @return A modifier that fills its whole area.
 */
@Composable
internal fun Modifier.titleCover(title: String): Modifier {
    val measurer = rememberTextMeasurer()
    val family = rememberFontFamily(Typeface.Literata)
    return drawWithCache {
        val paint = titleBrush(title)
        val narrow = size.width < NARROW_WIDTH.toPx()
        val words = if (narrow) titleLetter(title) else title
        val text = lettering(measurer, words, family, narrow)
        val margin = size.width * MARGIN_SHARE
        val middle = (size.height - text.size.height) / 2
        val top = if (narrow) middle else margin
        onDrawBehind {
            drawRect(paint)
            drawText(text, topLeft = Offset(margin, top))
            if (!narrow) drawRule(margin, top + text.size.height)
        }
    }
}

private const val HUE_COUNT = 12
private const val HUE_STEP_DEG = 30f
private const val TOP_SATURATION = 0.5f
private const val TOP_BRIGHTNESS = 0.34f
private const val BASE_SATURATION = 0.55f
private const val BASE_BRIGHTNESS = 0.16f
private const val LOADING_SHADE_SHARE = 0.35f
private const val TITLE_SHARE = 0.12f
private const val LETTER_SHARE = 0.5f
private const val MARGIN_SHARE = 0.1f
private const val RULE_SHARE = 0.18f
private const val RULE_ALPHA = 0.45f
private const val MAX_TITLE_LINES = 6
private val NARROW_WIDTH = 72.dp
private val letter = Regex("""[\p{L}\p{N}]\p{M}*""")

/**
 * Pick a stable hue for a novel's placeholder cover.
 *
 * @param title Novel name, with surrounding spaces ignored.
 * @return Hue in degrees.
 */
internal fun titleHue(title: String): Float =
    title.trim().hashCode().mod(HUE_COUNT) * HUE_STEP_DEG

/**
 * Pick what a cover too narrow for a title shows.
 *
 * @param title Novel name.
 * @return First letter or digit, in uppercase when applicable, or
 *     an empty string if this name contains neither.
 */
internal fun titleLetter(title: String): String =
    letter.find(title)?.value.orEmpty().uppercase()

/**
 * Paint a cover without a picture in a color based on its title.
 *
 * @param title Novel name used to pick a hue.
 * @return Gradient dark enough for white text.
 */
internal fun titleBrush(title: String): Brush {
    val hue = titleHue(title)
    return Brush.linearGradient(
        listOf(
            Color.hsv(hue, TOP_SATURATION, TOP_BRIGHTNESS),
            Color.hsv(hue, BASE_SATURATION, BASE_BRIGHTNESS)
        )
    )
}

/**
 * Shade a sampled cover color for a loading tile.
 *
 * @param argb Opaque sRGB color with at least 4.5 to 1 contrast
 *     against white text.
 * @return Gradient from sampled color to a darker shade.
 */
internal fun loadingCoverBrush(argb: Int): Brush {
    val top = Color(argb)
    val k = 1f - LOADING_SHADE_SHARE
    val end = Color(top.red * k, top.green * k, top.blue * k)
    return Brush.linearGradient(listOf(top, end))
}

private fun CacheDrawScope.lettering(
    measurer: TextMeasurer,
    words: String,
    family: FontFamily,
    narrow: Boolean
): TextLayoutResult {
    val share = if (narrow) LETTER_SHARE else TITLE_SHARE
    val width = (size.width * (1 - MARGIN_SHARE * 2)).toInt()
    return measurer.measure(
        words,
        TextStyle(
            Color.White,
            // a cover keeps its proportions at every phone text size.
            (size.width * share).toSp(),
            FontWeight.SemiBold,
            fontFamily = family,
            textAlign =
                if (narrow) TextAlign.Center else TextAlign.Start,
            lineHeight = 1.2.em,
            lineBreak = LineBreak.Heading
        ),
        TextOverflow.Ellipsis,
        maxLines = if (narrow) 1 else MAX_TITLE_LINES,
        constraints = Constraints.fixedWidth(width.coerceAtLeast(0))
    )
}

private fun DrawScope.drawRule(margin: Float, textEnd: Float) {
    val rule = Size(size.width * RULE_SHARE, 1.dp.toPx())
    val rtl = layoutDirection == LayoutDirection.Rtl
    val x = if (rtl) size.width - margin - rule.width else margin
    drawRect(
        Color.White.copy(alpha = RULE_ALPHA),
        Offset(x, textEnd + margin),
        rule
    )
}
