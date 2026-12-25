package io.github.shuretokki.sonnet.design

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
class SonnetText internal constructor(private val family: FontFamily) {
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
        fontFamily = family,
        fontSize = size.sp,
        fontWeight = weight
    )
}
