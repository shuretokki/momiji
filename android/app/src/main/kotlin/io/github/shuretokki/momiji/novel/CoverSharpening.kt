package io.github.shuretokki.momiji.novel

import android.graphics.Bitmap
import coil3.size.Size
import coil3.size.pxOrElse
import coil3.transform.Transformation
import io.github.shuretokki.momiji.appearance.CoverQuality
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class CoverSharpening(private val quality: CoverQuality) :
    Transformation() {
    override val cacheKey = "sharpened:$quality"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val w = size.width.pxOrElse { 0 }
        val h = size.height.pxOrElse { 0 }
        if (w == 0 || h == 0) return input
        val width = input.width
        val ratio = input.height.toDouble() / width
        val fill = ceil(h / ratio).toInt()
        val dst = maxOf(w, fill).coerceAtMost(MAX_WIDTH_PX)
        val area = dst * ceil(dst * ratio)
        val limit = when (quality) {
            CoverQuality.Auto -> dst * MIN_WIDTH_RATIO
            CoverQuality.High -> dst.toDouble()
            CoverQuality.Original -> 0.0
        }
        val skip = width >= limit || area > MAX_AREA_PX2
        return if (skip) input else sharpenBitmap(input, dst)
    }
}

private const val MAX_WIDTH_PX = 1440
private const val MAX_AREA_PX2 = 4_194_304
private const val MIN_WIDTH_RATIO = 0.8

private suspend fun sharpenBitmap(input: Bitmap, dst: Int): Bitmap {
    val ctx = currentCoroutineContext()
    ctx.ensureActive()
    val cfg = Bitmap.Config.ARGB_8888
    val src = input.takeUnless { it.config == Bitmap.Config.HARDWARE }
        ?: input.copy(cfg, false) ?: return input
    val w = src.width
    val h = src.height
    val buf = IntArray(w * h)
    src.getPixels(buf, 0, w, 0, 0, w, h)
    val cover = enlargeCover(buf, w, h, dst, ctx::ensureActive)
    ctx.ensureActive()
    return Bitmap.createBitmap(cover, dst, cover.size / dst, cfg)
}

private const val LANCZOS_RADIUS_PX = 3
private const val CHANNEL_MAX = 255
private const val ALPHA_SHIFT_BITS = 24
private const val RED_SHIFT_BITS = 16
private const val CHANNEL_BITS = 8
private const val HALF = 0.5

/**
 * Enlarge and sharpen a cover while preserving its aspect ratio.
 *
 * @param pixels Packed ARGB pixels in row order, one per source pixel.
 * @param width Positive source width in pixels.
 * @param height Positive source height in pixels.
 * @param targetWidth New width in pixels, at least as wide as input.
 * @param checkActive Cancellation check called during row processing.
 * @return New packed ARGB pixels in row order. Height rounds to a
 *     whole pixel, with a minimum of one row.
 */
internal fun enlargeCover(
    pixels: IntArray,
    width: Int,
    height: Int,
    targetWidth: Int,
    checkActive: () -> Unit = {}
): IntArray {
    val ratio = height.toDouble() / width
    val rows = (ratio * targetWidth).roundToInt().coerceAtLeast(1)
    checkActive()
    val cover = IntArray(targetWidth * rows)
    val plane = FloatArray(cover.size)
    val scratch = FloatArray(cover.size)
    val taps = LANCZOS_RADIUS_PX * 2
    val x = Kernel(width, targetWidth, taps, ::lanczos)
    val y = Kernel(height, rows, taps, ::lanczos)
    val alpha = inverseAlpha(pixels, cover) {
        filterPlane(it, scratch, x, y, checkActive)
    }
    for (bits in RED_SHIFT_BITS downTo 0 step CHANNEL_BITS) {
        for (i in pixels.indices) {
            val px = pixels[i]
            val a = px ushr ALPHA_SHIFT_BITS
            plane[i] = (channel(px, bits) * a).toFloat()
        }
        filterPlane(plane, scratch, x, y, checkActive)
        for (i in cover.indices) {
            val scale = alpha?.get(i) ?: (1f / CHANNEL_MAX)
            val c = clampByte((plane[i] * scale).roundToInt())
            cover[i] = cover[i] or (c shl bits)
        }
    }
    unsharp(cover, targetWidth, plane, scratch, checkActive)
    return cover
}

private inline fun inverseAlpha(
    pixels: IntArray,
    cover: IntArray,
    filter: (FloatArray) -> Unit
): FloatArray? {
    if (pixels.all { it ushr ALPHA_SHIFT_BITS == CHANNEL_MAX }) {
        cover.fill(CHANNEL_MAX shl ALPHA_SHIFT_BITS)
        return null
    }
    val alpha = FloatArray(cover.size)
    for (i in pixels.indices) {
        alpha[i] = (pixels[i] ushr ALPHA_SHIFT_BITS).toFloat()
    }
    filter(alpha)
    for (i in cover.indices) {
        cover[i] = clampByte(alpha[i].roundToInt()) shl ALPHA_SHIFT_BITS
        alpha[i] = 1f / alpha[i].coerceAtLeast(HALF.toFloat())
    }
    return alpha
}

private class Kernel(
    val src: Int,
    val dst: Int,
    val taps: Int,
    weight: (Double) -> Double
) {
    val indices = IntArray(dst * taps)
    val weights = FloatArray(indices.size)

    init {
        for (x in 0 until dst) {
            val center = (x + HALF) * src / dst - HALF
            val start = floor(center).toInt() - (taps - 1) / 2
            val base = x * taps
            val raw = DoubleArray(taps) { weight(center - start - it) }
            val sum = raw.sum()
            for (k in 0 until taps) {
                indices[base + k] = (start + k).coerceIn(0, src - 1)
                weights[base + k] = (raw[k] / sum).toFloat()
            }
        }
    }
}

private fun lanczos(d: Double): Double {
    if (d == 0.0) return 1.0
    val x = PI * d
    val lobe = x / LANCZOS_RADIUS_PX
    return sin(x) / x * (sin(lobe) / lobe)
}

private fun filterPlane(
    plane: FloatArray,
    buf: FloatArray,
    x: Kernel,
    y: Kernel,
    check: () -> Unit
) {
    filterAndTranspose(plane, buf, y.src, x, check)
    filterAndTranspose(buf, plane, x.dst, y, check)
}

private fun filterAndTranspose(
    src: FloatArray,
    dst: FloatArray,
    rows: Int,
    k: Kernel,
    checkActive: () -> Unit
) {
    for (y in 0 until rows) {
        checkActive()
        val row = y * k.src
        for (x in 0 until k.dst) {
            var sum = 0f
            val start = x * k.taps
            for (i in start until start + k.taps) {
                sum += src[row + k.indices[i]] * k.weights[i]
            }
            dst[x * rows + y] = sum
        }
    }
}

private fun clampByte(v: Int) = v.coerceIn(0, CHANNEL_MAX)

private fun channel(px: Int, bits: Int) = px ushr bits and CHANNEL_MAX

private const val GAUSSIAN_TAPS = 9
private const val SIGMA_PX = 1.4
private const val GAUSSIAN_DIVISOR_PX2 = 2 * SIGMA_PX * SIGMA_PX
private const val UNSHARP_GAIN = 0.9f
private const val MIN_DETAIL_LEVELS = 4f

private fun unsharp(
    cover: IntArray,
    w: Int,
    plane: FloatArray,
    scratch: FloatArray,
    checkActive: () -> Unit
) {
    val h = cover.size / w
    val gauss = { d: Double -> exp(-d * d / GAUSSIAN_DIVISOR_PX2) }
    for (i in cover.indices) plane[i] = luma(cover[i])
    val x = Kernel(w, w, GAUSSIAN_TAPS, gauss)
    val y = Kernel(h, h, GAUSSIAN_TAPS, gauss)
    filterPlane(plane, scratch, x, y, checkActive)
    for (row in 0 until h) {
        checkActive()
        for (i in row * w until (row + 1) * w) {
            val px = cover[i]
            val delta = luma(px) - plane[i]
            if (abs(delta) < MIN_DETAIL_LEVELS) continue
            val d = (delta * UNSHARP_GAIN).roundToInt()
            val r = clampByte(channel(px, RED_SHIFT_BITS) + d)
            val g = clampByte(channel(px, CHANNEL_BITS) + d)
            val b = clampByte(channel(px, 0) + d)
            val a = px and (CHANNEL_MAX shl ALPHA_SHIFT_BITS)
            cover[i] = a or (r shl RED_SHIFT_BITS) or
                (g shl CHANNEL_BITS) or b
        }
    }
}

private const val LUMA_R = 0.2126f
private const val LUMA_G = 0.7152f
private const val LUMA_B = 0.0722f

private fun luma(px: Int) = channel(px, RED_SHIFT_BITS) * LUMA_R +
    channel(px, CHANNEL_BITS) * LUMA_G + channel(px, 0) * LUMA_B
