package io.github.shuretokki.sonnet.design

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.appearance.Style

@Immutable
class SonnetText internal constructor(style: Style) {
    val typeface = FontFamily(
        listOf(400, 500, 600, 700).map {
            val id = if (style == Style.Crisp) {
                R.font.inter
            } else {
                R.font.outfit
            }
            val axes = FontVariation.Settings(FontVariation.weight(it))
            Font(id, FontWeight(it), variationSettings = axes)
        }
    )
    val display = textStyle(29, FontWeight.Bold)
    val title = textStyle(27, FontWeight.SemiBold)
    val heading = textStyle(20, FontWeight.Medium)
    val body = textStyle(16, FontWeight.Normal)
    val note = textStyle(14, FontWeight.Normal)
    val label = textStyle(13, FontWeight.Medium)
    internal val typography = Typography(
        headlineSmall = title,
        titleLarge = heading,
        bodyLarge = body,
        bodyMedium = note,
        labelLarge = label
    )

    private fun textStyle(size: Int, weight: FontWeight) = TextStyle(
        fontFamily = typeface,
        fontSize = size.sp,
        fontWeight = weight
    )
}
