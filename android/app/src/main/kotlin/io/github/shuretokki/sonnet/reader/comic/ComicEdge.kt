package io.github.shuretokki.sonnet.reader.comic

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntRect
import androidx.core.graphics.createBitmap
import coil3.BitmapImage
import coil3.Image
import kotlin.math.roundToInt

private const val EDGE_SHARE = 0.02
private const val EDGE_WIDTH_PX = 5
private const val EDGE_HEIGHT_PX = 4

internal fun Image.sampleComicEdge() = when (this) {
    is ComicImage -> {
        val rect = ComicSize(width, height).bottomEdgeBounds()
        decodeRegion(rect.toAndroidRect(), rect.edgeSampleSize())
            ?.let { bmp ->
                val src = Rect(0, 0, bmp.width, bmp.height)
                val edge = bmp.edgeCopy(src)
                bmp.recycle()
                edge
            }
    }

    is BitmapImage -> {
        val rect = ComicSize(width, height).bottomEdgeBounds()
        bitmap.takeUnless { it.config == Bitmap.Config.HARDWARE }
            ?.edgeCopy(rect.toAndroidRect())
    }

    else -> null
}

internal fun ComicSize.bottomEdgeBounds(): IntRect {
    val rows = (height * EDGE_SHARE).roundToInt().coerceAtLeast(1)
    return IntRect(0, height - rows, width, height)
}

private fun IntRect.toAndroidRect() = Rect(left, top, right, bottom)

internal fun IntRect.edgeSampleSize(): Int {
    val ratio = minOf(width / EDGE_WIDTH_PX, height / EDGE_HEIGHT_PX)
    return Integer.highestOneBit(ratio.coerceAtLeast(1))
}

private fun Bitmap.edgeCopy(bounds: Rect) = createBitmap(
    EDGE_WIDTH_PX,
    EDGE_HEIGHT_PX
).also { bmp ->
    val dst = Rect(0, 0, bmp.width, bmp.height)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    Canvas(bmp).drawBitmap(this, bounds, dst, paint)
    val w = bmp.width
    val h = bmp.height
    val buf = IntArray(w * h)
    bmp.getPixels(buf, reflectedRow(0, h) * w, -w, 0, 0, w, h)
    bmp.setPixels(buf, 0, w, 0, 0, w, h)
}.asImageBitmap()

internal fun reflectedRow(row: Int, height: Int) = height - 1 - row
