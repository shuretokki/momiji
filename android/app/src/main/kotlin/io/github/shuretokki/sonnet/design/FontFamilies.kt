package io.github.shuretokki.sonnet.design

import android.R.attr.fontFamily
import android.R.style.TextAppearance_DeviceDefault
import android.content.Context
import androidx.annotation.FontRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.withStyledAttributes
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.appearance.Typeface

/**
 * Reuse a Compose font family for a typeface and Android context.
 *
 * @param typeface Font choice from Sonnet settings.
 * @return Matching family, or Compose's default if Android gives no
 *     name for its system font.
 */
@Composable
internal fun rememberFontFamily(typeface: Typeface): FontFamily {
    val ctx = LocalContext.current
    return remember(typeface, ctx) { typeface.family(ctx) }
}

private fun Typeface.family(context: Context) = when (this) {
    Typeface.System -> phoneFamily(context)

    Typeface.Serif -> FontFamily.Serif

    Typeface.Libron -> FontFamily(
        Font(R.font.libron_regular),
        Font(R.font.libron_bold, FontWeight.Bold),
        Font(R.font.libron_italic, style = FontStyle.Italic),
        Font(
            R.font.libron_bold_italic,
            FontWeight.Bold,
            FontStyle.Italic
        )
    )

    Typeface.OpenDyslexic -> FontFamily(
        Font(R.font.opendyslexic_regular),
        Font(R.font.opendyslexic_bold, FontWeight.Bold),
        Font(R.font.opendyslexic_italic, style = FontStyle.Italic),
        Font(
            R.font.opendyslexic_bold_italic,
            FontWeight.Bold,
            FontStyle.Italic
        )
    )

    else -> {
        val (upright, italic) = variableFiles.getValue(this)
        variable(upright, italic)
    }
}

// phone makers name their own font only in this device theme.
private fun phoneFamily(context: Context): FontFamily {
    var name: String? = null
    context.withStyledAttributes(
        TextAppearance_DeviceDefault,
        intArrayOf(fontFamily)
    ) { name = getString(0) }
    val family = name?.takeIf(String::isNotBlank)
        ?: return FontFamily.Default
    return FontFamily(
        weights.map { Font(DeviceFontFamilyName(family), it) }
    )
}

private val weights = listOf(400, 500, 600, 700).map(::FontWeight)

private val variableFiles = mapOf(
    Typeface.Literata to (R.font.literata to R.font.literata_italic),
    Typeface.Lora to (R.font.lora to R.font.lora_italic),
    Typeface.Bitter to (R.font.bitter to R.font.bitter_italic),
    Typeface.Crimson to (R.font.crimson to R.font.crimson_italic),
    Typeface.Garamond to (R.font.garamond to R.font.garamond_italic),
    Typeface.Atkinson to (R.font.atkinson to R.font.atkinson_italic),
    Typeface.Inter to (R.font.inter to null),
    Typeface.Outfit to (R.font.outfit to null),
    Typeface.Figtree to (R.font.figtree to null),
    Typeface.Geist to (R.font.geist to null),
    Typeface.Jakarta to (R.font.jakarta to null),
    Typeface.Nunito to (R.font.nunito to null),
    Typeface.Lexend to (R.font.lexend to null)
)

private fun variable(@FontRes upright: Int, @FontRes italic: Int?) =
    FontFamily(
        weights.map { variableFont(upright, it, FontStyle.Normal) } +
            weights.mapNotNull { weight ->
                italic?.let {
                    variableFont(it, weight, FontStyle.Italic)
                }
            }
    )

private fun variableFont(
    @FontRes id: Int,
    weight: FontWeight,
    style: FontStyle
) = Font(
    id,
    weight,
    style,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight)
    )
)
