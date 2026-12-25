package io.github.shuretokki.sonnet.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.ShaderBrush

private const val CENTER_HEIGHT_FRACTION = 1.05f
private const val RADIUS_WIDTH_FRACTION = 0.75f
private const val MIDDLE_STOP = 0.45f

internal data class Glow(
    val start: Color,
    val middle: Color,
    val end: Color
) : ShaderBrush() {
    override fun createShader(size: Size) = RadialGradientShader(
        center = Offset(
            size.width / 2,
            size.height * CENTER_HEIGHT_FRACTION
        ),
        radius = maxOf(size.width * RADIUS_WIDTH_FRACTION, size.height),
        colors = listOf(start, middle, end),
        colorStops = listOf(0f, MIDDLE_STOP, 1f)
    )
}
