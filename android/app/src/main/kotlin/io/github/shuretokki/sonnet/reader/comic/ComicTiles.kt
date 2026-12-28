package io.github.shuretokki.sonnet.reader.comic

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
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
 * @param modifier Canvas layout, normally sized to a picture slot.
 */
@Composable
internal fun ComicPixels(
    image: Image,
    zoom: ComicZoom,
    shadeOpacity: Float,
    modifier: Modifier = Modifier
) = Canvas(modifier) {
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
    val x = (rect.left * scale - left).roundToInt()
    val y = (rect.top * scale).roundToInt()
    val endX = (rect.right * scale - left).roundToInt()
    val endY = (rect.bottom * scale).roundToInt()
    if (endX > x && endY > y) {
        drawImage(
            bitmap,
            dstOffset = IntOffset(x, y),
            dstSize = IntSize(endX - x, endY - y)
        )
    }
}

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
