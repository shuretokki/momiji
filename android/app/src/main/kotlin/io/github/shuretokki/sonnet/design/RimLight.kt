package io.github.shuretokki.sonnet.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.ShaderBrush

/**
 * Outline light on two opposite corners.
 *
 * @property lit Color at a top left and a bottom right corner.
 * @property dim Color at both other corners.
 * @property start Whether a top left corner is lit.
 * @property end Whether a bottom right corner is lit.
 */
internal data class RimLight(
    val lit: Color,
    val dim: Color,
    val start: Boolean = true,
    val end: Boolean = true
) : ShaderBrush() {
    override fun createShader(size: Size): android.graphics.Shader {
        val (w, h) = size
        // both dim corners project onto its middle for any shape.
        val reach = 2 * w * h / (w * w + h * h)
        return LinearGradientShader(
            from = Offset.Zero,
            to = Offset(h * reach, w * reach),
            colors = listOf(
                if (start) lit else dim,
                dim,
                if (end) lit else dim
            )
        )
    }
}
