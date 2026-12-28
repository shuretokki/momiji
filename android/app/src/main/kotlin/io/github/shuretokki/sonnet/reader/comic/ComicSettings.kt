package io.github.shuretokki.sonnet.reader.comic

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

private const val FULL_PERCENT = 100
private const val MIN_WIDTH_PERCENT = 50
private const val MAX_GAP_DP = 32
private const val MAX_DIM_PERCENT = 60
private const val NO_DIM_PERCENT = 0

internal val comicWidthPercent = MIN_WIDTH_PERCENT..FULL_PERCENT
internal val comicGapDp = 0..MAX_GAP_DP
internal val comicDimPercent = NO_DIM_PERCENT..MAX_DIM_PERCENT

@Serializable
internal data class ComicSettings(
    val widthPercent: Int = FULL_PERCENT,
    val gapDp: Int = 0,
    val color: ComicColor = ComicColor.App,
    val dimPercent: Int = NO_DIM_PERCENT
) {
    val widthFraction get() = widthPercent.toFloat() / FULL_PERCENT
    val dimFraction get() = dimPercent.toFloat() / FULL_PERCENT

    /**
     * Bound comic preferences before display.
     *
     * @return Settings with width, gap, and dimming in range.
     */
    fun clamped() = copy(
        widthPercent = widthPercent.coerceIn(comicWidthPercent),
        gapDp = gapDp.coerceIn(comicGapDp),
        dimPercent = dimPercent.coerceIn(comicDimPercent)
    )
}

@Serializable
internal enum class ComicColor(val shade: Color?) {
    App(null),
    Black(Color.Black),
    White(Color.White)
}
