package io.github.shuretokki.momiji.reader.comic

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

/**
 * Plan tiles for open comic pictures and a zoom destination.
 *
 * @param pages Loaded or failed pages by zero-based list index.
 * @param viewport Display bounds used to locate each picture.
 * @param zoom Scale and horizontal offset when no glide is active.
 * @param glide Active zoom transition, or null for a fixed view.
 * @return Requests by tiled image, empty if no tiled images are open.
 *     An empty request for an image lets its decoded tiles drop.
 */
internal fun comicTileDemand(
    pages: Map<Int, ComicPage>,
    viewport: ComicViewport,
    zoom: ComicZoom,
    glide: ComicGlide?
): Map<ComicImage, ComicTileRequest> = buildMap {
    val start = glide?.start ?: zoom
    val width = viewport.width.toFloat()
    val w = width * start.pageScale
    val left = start.viewportLeft(width)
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
    if (glide == null) {
        return ComicTileRequest(
            comicTilesAtZoom(size, startView, start)
        )
    }
    val preserve = comicTilesAtZoom(size, startView, start)
    val end = glide.zoomAt(glide.endScale)
    val view = startView.zoomedViewport(
        glide.tap.y - viewportTop,
        end.scale / start.scale,
        end.viewportLeft(startView.width)
    )
    val wanted = comicTilesAtZoom(size, view, end)
    return ComicTileRequest(wanted, preserve)
}

/**
 * Request fine tiles plus base-scale coverage when zoomed in.
 *
 * @param size Source image dimensions in pixels.
 * @param view Viewport in scaled picture pixels, with origin at a
 *     picture's upper left.
 * @param zoom Scale, pan, and configured fit width.
 * @return Tiles needed around this view, or an empty set if none
 *     intersects a requested region.
 */
internal fun comicTilesAtZoom(
    size: ComicSize,
    view: Rect,
    zoom: ComicZoom
): Set<ComicTile> {
    val width = view.width * zoom.widthFraction
    val base = width / size.width
    val tiles = comicTileBounds(size, view, base * zoom.scale)
    if (!zoom.enlarged) return tiles
    val top = view.center.y / zoom.scale - view.height / 2
    val wide = Rect(0f, top, width, top + view.height)
    return comicTileBounds(size, wide, base) + tiles
}

/**
 * Keep decoded tiles that still cover a view or a pending replacement.
 *
 * @param decoded Tiles already available for drawing.
 * @param request Wanted tiles and extra coverage for a zoom glide.
 * @return Subset of decoded tiles to retain, possibly empty if none
 *     matches or covers a pending tile.
 */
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

/**
 * Order tiles with fine detail above coarse coverage.
 *
 * @param tiles Tiles available for this picture.
 * @return Tiles in descending sample size, or an empty list if no
 *     tiles are available.
 */
internal fun comicDrawOrder(tiles: Set<ComicTile>) =
    tiles.sortedByDescending { it.sampleSize }

/**
 * Select aligned decode tiles around a viewport and its scroll buffer.
 *
 * @param size Source image dimensions in pixels.
 * @param viewport Visible rectangle relative to this scaled picture,
 *     in display pixels.
 * @param scale Display pixels per source pixel.
 * @return Tiles clipped to source dimensions, or an empty set for a
 *     nonpositive scale, empty view, or missing overlap.
 */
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
