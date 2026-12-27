package io.github.shuretokki.sonnet.reader.comic

private const val BASE_ZOOM = 1f
private const val MAX_ZOOM = 3f
private const val TAP_ZOOM = 2f

internal data class ComicZoom(
    val scale: Float = BASE_ZOOM,
    val leftOffset: Float = 0f
) {
    val enlarged get() = scale > BASE_ZOOM

    /**
     * Apply horizontal pan and scale around a viewport anchor.
     *
     * @param factor Multiplier for this picture's scale.
     * @param pivot Horizontal anchor in viewport pixels.
     * @param pan Signed finger movement in pixels, positive rightward.
     * @param viewportWidth Available width in display pixels.
     * @return Zoom bounded to supported scales and picture edges.
     */
    fun move(
        factor: Float,
        pivot: Float,
        pan: Float,
        viewportWidth: Float
    ): ComicZoom {
        val scale = (scale * factor).coerceIn(BASE_ZOOM, MAX_ZOOM)
        val ratio = scale / this.scale
        val at = (leftOffset + pivot) * ratio - pivot - pan
        val edge = viewportWidth * (scale - BASE_ZOOM)
        return ComicZoom(scale, at.coerceIn(0f, edge))
    }

    /**
     * Choose where a double tap takes this zoom level.
     *
     * @return Fit-width scale when enlarged, or [TAP_ZOOM] otherwise.
     */
    fun doubleTapScale() = if (enlarged) BASE_ZOOM else TAP_ZOOM

    /**
     * Express a double-tap zoom as a relative scale change.
     *
     * @return Multiplier from this zoom to its next double-tap scale.
     */
    fun toggleFactor() = doubleTapScale() / scale
}

/**
 * Keep a point anchored as a picture scales and pans vertically.
 *
 * @param scrollOffset Prior scroll offset in pixels.
 * @param pivot Vertical anchor in viewport pixels.
 * @param pan Signed finger movement in pixels, positive downward.
 * @param scaleRatio New scale divided by previous scale.
 * @return Signed scroll offset in pixels, before rounding or bounds.
 */
internal fun zoomedScrollOffset(
    scrollOffset: Float,
    pivot: Float,
    pan: Float,
    scaleRatio: Float
) = (scrollOffset + pivot) * scaleRatio - pivot - pan
