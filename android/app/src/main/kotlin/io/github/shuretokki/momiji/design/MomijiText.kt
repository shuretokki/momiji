package io.github.shuretokki.momiji.design

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private const val TIGHT_EM = -0.03f

@Immutable
class MomijiText internal constructor(
    private val family: FontFamily,
    titleFamily: FontFamily,
    heavy: Boolean,
    internal val scale: Float
) {
    val page = if (heavy) {
        textStyle(34, FontWeight.Bold).tight()
    } else {
        textStyle(33, FontWeight.Bold)
    }

    /** Large name of a novel or comic on its own page. */
    val display = if (heavy) {
        textStyle(30, FontWeight.Bold, titleFamily).tight()
    } else {
        textStyle(29, FontWeight.Bold, titleFamily)
    }
    val title = if (heavy) {
        textStyle(26, FontWeight.Bold).tight()
    } else {
        textStyle(27, FontWeight.Bold)
    }
    val welcome = if (heavy) {
        textStyle(22, FontWeight.Bold).tight()
    } else {
        textStyle(23, FontWeight.Bold)
    }
    val heading = if (heavy) {
        textStyle(19, FontWeight.SemiBold).tight()
    } else {
        textStyle(20, FontWeight.SemiBold)
    }

    /** Name of a row, a choice or an action. */
    val name = textStyle(16, FontWeight.Medium)
    val body = textStyle(16, FontWeight.Normal)
    val setting = textStyle(15, FontWeight.Medium)
    val note = textStyle(14, FontWeight.Normal)

    /** Title below or on a cover. */
    val tile = textStyle(14, FontWeight.Medium)
    val label = textStyle(13, FontWeight.Medium)
    internal val typography = Typography(
        headlineSmall = title,
        titleLarge = heading,
        bodyLarge = body,
        bodyMedium = note,
        labelLarge = label
    )

    private fun textStyle(
        size: Int,
        weight: FontWeight,
        font: FontFamily = family
    ) = TextStyle(
        fontFamily = font,
        fontSize = (size * scale).sp,
        fontWeight = weight
    )

    private fun TextStyle.tight() = copy(letterSpacing = TIGHT_EM.em)
}
