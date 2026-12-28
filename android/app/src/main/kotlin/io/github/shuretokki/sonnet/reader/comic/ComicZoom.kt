package io.github.shuretokki.sonnet.reader.comic

private const val BASE_ZOOM = 1f
private const val MAX_ZOOM = 3f
private const val TAP_ZOOM = 2f

internal data class ComicZoom(
    val scale: Float = BASE_ZOOM,
    val leftOffset: Float = 0f,
    val widthFraction: Float = BASE_ZOOM
) {
    val enlarged get() = scale > BASE_ZOOM
    val pageScale get() = scale * widthFraction

    /**
     * Center narrow pages and bound pan for wider pages.
     *
     * @param width Available display width in pixels.
     * @return Offset from picture origin to viewport origin in pixels.
     *     A negative offset leaves equal space on both sides.
     */
    fun viewportLeft(width: Float): Float {
        val extra = width * (pageScale - BASE_ZOOM)
        return if (extra < 0f) {
            extra / 2f
        } else {
            leftOffset.coerceIn(0f, extra)
        }
    }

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
        val left = viewportLeft(viewportWidth)
        val at = (left + pivot) * ratio - pivot - pan
        val next = copy(scale = scale, leftOffset = at)
        val pos = next.viewportLeft(viewportWidth).coerceAtLeast(0f)
        return next.copy(leftOffset = pos)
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
