package io.github.shuretokki.sonnet.reader

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntRect
import kotlin.math.ceil
import kotlin.math.floor

private const val TILE_EDGE_PX = 512

internal data class ComicTile(val bounds: IntRect, val sampleSize: Int)

internal data class ComicTileRequest(
    val wanted: Set<ComicTile>,
    val keepDuringGlide: Set<ComicTile> = emptySet()
)

internal fun comicTileDemand(
    pages: Map<Int, ComicPage>,
    viewport: ComicViewport,
    zoom: ComicZoom,
    glide: ComicGlide?
): Map<ComicImage, ComicTileRequest> = buildMap {
    val start = glide?.start ?: zoom
    val width = viewport.width.toFloat()
    val w = width * start.scale
    val left = start.leftOffset.coerceIn(0f, w - width)
    for ((idx, page) in pages) {
        val image = page.image as? ComicImage ?: continue
        val size = ComicSize(image.width, image.height)
        val ratio = w / image.width
        val h = image.height * ratio
        val view = viewport.pictureBounds(idx, h, left)
        val req = view?.let {
            tileRequest(size, it, start, glide, viewport.top)
        }
        val _ = put(image, req ?: ComicTileRequest(emptySet()))
    }
}

private fun tileRequest(
    size: ComicSize,
    startView: Rect,
    start: ComicZoom,
    glide: ComicGlide?,
    viewportTop: Int
): ComicTileRequest {
    val preserve = if (glide == null) {
        emptySet()
    } else {
        comicTilesAtZoom(size, startView, start.scale)
    }
    val end = glide?.zoomAt(glide.endScale) ?: start
    val view = if (glide == null) {
        startView
    } else {
        val pivot = glide.tap.y - viewportTop
        startView.zoomedViewport(
            pivot,
            end.scale / start.scale,
            end.leftOffset
        )
    }
    val wanted = comicTilesAtZoom(size, view, end.scale)
    return ComicTileRequest(wanted, preserve)
}

internal fun comicTilesAtZoom(
    size: ComicSize,
    view: Rect,
    zoom: Float
): Set<ComicTile> {
    val base = view.width / size.width
    val detail = comicTileBounds(size, view, base * zoom)
    if (zoom <= 1f) return detail
    val top = view.center.y / zoom - view.height / 2
    val wide = Rect(0f, top, view.width, top + view.height)
    return comicTileBounds(size, wide, base) + detail
}

internal fun retainedComicTiles(
    decoded: Set<ComicTile>,
    request: ComicTileRequest
): Set<ComicTile> {
    val (wanted, saved) = request
    val keep = wanted + saved
    val coverage = if (decoded.containsAll(wanted)) {
        keep - decoded
    } else {
        keep
    }
    return decoded.filterTo(mutableSetOf()) { old ->
        old in keep || coverage.any { it.bounds.overlaps(old.bounds) }
    }
}

internal fun comicDrawOrder(tiles: Set<ComicTile>) =
    tiles.sortedByDescending { it.sampleSize }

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
