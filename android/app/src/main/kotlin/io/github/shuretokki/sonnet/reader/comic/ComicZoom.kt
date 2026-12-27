package io.github.shuretokki.sonnet.reader.comic

private const val BASE_ZOOM = 1f
private const val MAX_ZOOM = 3f
private const val TAP_ZOOM = 2f

internal data class ComicZoom(
    val scale: Float = BASE_ZOOM,
    val leftOffset: Float = 0f
) {
    val enlarged get() = scale > BASE_ZOOM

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

    fun doubleTapScale() = if (enlarged) BASE_ZOOM else TAP_ZOOM

    fun toggleFactor() = doubleTapScale() / scale
}

internal fun zoomedScrollOffset(
    scrollOffset: Float,
    pivot: Float,
    pan: Float,
    scaleRatio: Float
) = (scrollOffset + pivot) * scaleRatio - pivot - pan
