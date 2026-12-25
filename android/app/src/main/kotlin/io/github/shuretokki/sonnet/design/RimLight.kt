package io.github.shuretokki.sonnet.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.ShaderBrush

/**
 * Cover outline light on two opposite corners.
 *
 * @property lit Color at a top left and a bottom right corner.
 * @property dim Color at both other corners.
 */
internal data class RimLight(val lit: Color, val dim: Color) :
    ShaderBrush() {
    override fun createShader(size: Size): android.graphics.Shader {
        val (w, h) = size
        // both dim corners project onto its middle for any shape.
        val reach = 2 * w * h / (w * w + h * h)
        return LinearGradientShader(
            from = Offset.Zero,
            to = Offset(h * reach, w * reach),
            colors = listOf(lit, dim, lit)
        )
    }
}
