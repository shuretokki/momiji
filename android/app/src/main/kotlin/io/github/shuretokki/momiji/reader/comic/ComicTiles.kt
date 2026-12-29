package io.github.shuretokki.momiji.reader.comic

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import coil3.Image
import kotlin.math.roundToInt

/**
 * Draw a comic's tiles or a whole image at its current zoom and pan.
 *
 * @param image Loaded tiled image or whole-image fallback.
 * @param zoom Scale and horizontal offset in display pixels.
 * @param shadeOpacity Opacity of black shading, from 0 to 1.
 * @param onPixelsVisible Reports overlap with decoded pixels.
 * @param modifier Canvas layout, normally sized to a picture slot.
 */
@Composable
internal fun ComicPixels(
    image: Image,
    zoom: ComicZoom,
    shadeOpacity: Float,
    onPixelsVisible: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val mod = modifier.trackComicPixels(image, zoom, onPixelsVisible)
    Canvas(mod) { drawComic(image, zoom, shadeOpacity) }
}

@Composable
private fun Modifier.trackComicPixels(
    image: Image,
    zoom: ComicZoom,
    onPixelsVisible: (Boolean) -> Unit
): Modifier {
    var width by remember { mutableIntStateOf(0) }
    var view by remember { mutableStateOf(Rect.Zero) }
    DisposableEffect(image, onPixelsVisible) {
        onDispose { onPixelsVisible(false) }
    }
    LaunchedEffect(image, zoom, onPixelsVisible) {
        snapshotFlow {
            val scale = width * zoom.pageScale / image.width
            val left = zoom.viewportLeft(width.toFloat())
            if (image is ComicImage) {
                val tiles = image.tilesInDrawOrder.asSequence()
                hasVisibleComicTiles(
                    tiles.map { it.first.bounds },
                    scale,
                    left,
                    view
                )
            } else {
                val rect = Rect(
                    -left,
                    0f,
                    image.width * scale - left,
                    image.height * scale
                )
                !rect.isEmpty && !view.isEmpty && view.overlaps(rect)
            }
        }.collect { onPixelsVisible(it) }
    }
    return onGloballyPositioned {
        width = it.size.width
        view = it.boundsInWindow().translate(-it.positionInWindow())
    }
}

private fun DrawScope.drawComic(
    image: Image,
    zoom: ComicZoom,
    shadeOpacity: Float
) {
    val width = size.width * zoom.pageScale
    val scale = width / image.width
    val left = zoom.viewportLeft(size.width)
    if (image is ComicImage) {
        for ((tile, bitmap) in image.tilesInDrawOrder) {
            drawTile(bitmap, tile.bounds, scale, left)
        }
    } else if (scale > 0 && image.height > 0) {
        drawFallback(image, scale, left)
    }
    if (shadeOpacity > 0f) {
        drawRect(
            Color.Black,
            topLeft = Offset(-left, 0f),
            size = Size(width, image.height * scale),
            alpha = shadeOpacity
        )
    }
}

private fun DrawScope.drawTile(
    bitmap: ImageBitmap,
    rect: IntRect,
    scale: Float,
    left: Float
) {
    val dst = rect.tileDestination(scale, left)
    if (dst.width > 0 && dst.height > 0) {
        drawImage(
            bitmap,
            dstOffset = IntOffset(dst.left, dst.top),
            dstSize = IntSize(dst.width, dst.height)
        )
    }
}

/**
 * Check whether any decoded tile covers part of a clipped canvas.
 *
 * @param tiles Decoded tile bounds in source pixels.
 * @param scale Ratio of canvas pixels to source pixels.
 * @param left Horizontal pan in canvas pixels.
 * @param view Visible bounds in canvas pixels.
 * @return True when a tile has a positive area inside [view].
 */
internal fun hasVisibleComicTiles(
    tiles: Sequence<IntRect>,
    scale: Float,
    left: Float,
    view: Rect
): Boolean {
    if (view.isEmpty || scale <= 0f) return false
    return tiles.any { tile ->
        val dst = tile.tileDestination(scale, left)
        dst.width > 0 && dst.height > 0 &&
            dst.left < view.right && dst.right > view.left &&
            dst.top < view.bottom && dst.bottom > view.top
    }
}

private fun IntRect.tileDestination(scale: Float, pan: Float) = IntRect(
    (left * scale - pan).roundToInt(),
    (top * scale).roundToInt(),
    (right * scale - pan).roundToInt(),
    (bottom * scale).roundToInt()
)

private fun DrawScope.drawFallback(
    image: Image,
    scale: Float,
    left: Float
) {
    withTransform({
        translate(-left, 0f)
        scale(scale, scale, Offset.Zero)
    }) {
        drawIntoCanvas { image.draw(it.nativeCanvas) }
    }
}
