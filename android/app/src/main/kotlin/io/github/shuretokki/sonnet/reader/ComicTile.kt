package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntRect
import kotlin.math.ceil
import kotlin.math.floor

private const val TILE_EDGE_PX = 512

internal data class ComicTile(val bounds: IntRect, val sampleSize: Int)

internal fun comicTileDemand(
    pages: Map<Int, ComicPage>,
    layout: LazyListLayoutInfo,
    zoom: ComicZoom
): Map<ComicImage, Set<ComicTile>> = buildMap {
    val width = layout.viewportSize.width.toFloat()
    val w = width * zoom.scale
    val left = zoom.leftOffset.coerceIn(0f, w - width)
    for ((idx, page) in pages) {
        val image = page.image as? ComicImage ?: continue
        val scale = w / image.width
        val view = layout.comicViewport(idx, image.height * scale, left)
        val size = ComicSize(image.width, image.height)
        val tiles = if (view == null) {
            emptySet()
        } else {
            comicTileBounds(size, view, scale)
        }
        val _ = put(image, tiles)
    }
}

private fun LazyListLayoutInfo.comicViewport(
    listIndex: Int,
    pictureHeight: Float,
    left: Float
): Rect? {
    val first = visibleItemsInfo.firstOrNull() ?: return null
    val item = visibleItemsInfo.firstOrNull { it.index == listIndex }
    val y = item?.offset?.toFloat() ?: if (listIndex < first.index) {
        first.offset - pictureHeight
    } else {
        val last = visibleItemsInfo.last()
        (last.offset + last.size).toFloat()
    }
    return Rect(
        left,
        viewportStartOffset - y,
        left + viewportSize.width,
        viewportEndOffset - y
    )
}

internal fun comicTileBounds(
    size: ComicSize,
    viewport: Rect,
    scale: Float
): Set<ComicTile> {
    if (scale <= 0f || viewport.isEmpty) return emptySet()
    val pad = viewport.height / 2
    val limit = (1f / scale).toInt().coerceAtLeast(1)
    val sample = Integer.highestOneBit(limit)
    val xMin = floor(viewport.left / scale).toInt().coerceAtLeast(0)
    val top = floor((viewport.top - pad) / scale).toInt()
    val yMin = top.coerceAtLeast(0)
    val xMax = minOf(ceil(viewport.right / scale).toInt(), size.width)
    val end = ceil((viewport.bottom + pad) / scale).toInt()
    val yMax = minOf(end, size.height)
    return tilesIn(size, IntRect(xMin, yMin, xMax, yMax), sample)
}

private fun tilesIn(
    size: ComicSize,
    bounds: IntRect,
    sample: Int
): Set<ComicTile> {
    val (left, top, right, bottom) = bounds
    if (left >= right || top >= bottom) return emptySet()
    val edge = (TILE_EDGE_PX.toLong() * sample)
        .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    return buildSet {
        for (y in top / edge * edge until bottom step edge) {
            for (x in left / edge * edge until right step edge) {
                val r = x + minOf(edge, size.width - x)
                val b = y + minOf(edge, size.height - y)
                val _ = add(ComicTile(IntRect(x, y, r, b), sample))
            }
        }
    }
}
