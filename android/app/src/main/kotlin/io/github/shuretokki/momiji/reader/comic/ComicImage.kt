package io.github.shuretokki.momiji.reader.comic

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.exifinterface.media.ExifInterface
import coil3.Canvas
import coil3.Image
import coil3.annotation.ExperimentalCoilApi
import coil3.decode.BlackholeDecoder
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.decode.ImageSource
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import io.github.shuretokki.momiji.plugin.SourcePicture
import java.io.FileInputStream
import java.io.IOException
import kotlin.coroutines.EmptyCoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okio.ByteString.Companion.decodeHex

internal class ComicImage(
    private val decoder: BitmapRegionDecoder,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : Image {
    override val width = decoder.width
    override val height = decoder.height
    override val size = 0L
    override val shareable = false

    @Volatile private var closing = false
    private val decoded = mutableStateMapOf<ComicTile, ImageBitmap>()
    val tilesInDrawOrder by derivedStateOf {
        comicDrawOrder(decoded.keys).map { it to decoded.getValue(it) }
    }
    var tileDecodeFailed by mutableStateOf(false)
        private set
    var hasDecodedAnyTile by mutableStateOf(false)
        private set

    override fun draw(canvas: Canvas) = Unit

    /**
     * Decode a portion of this picture without reading all its pixels.
     *
     * @param rect Region in source image pixels.
     * @param sampleSize Downsampling factor, with 1 at source size.
     * @return Decoded bitmap, or null for a closed image or unavailable
     *     region.
     */
    fun decodeRegion(rect: Rect, sampleSize: Int): Bitmap? =
        synchronized(decoder) {
            if (closing) return@synchronized null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }
            try {
                decoder.decodeRegion(rect, opts)
            } catch (_: IllegalArgumentException) {
                null
            }
        }

    /**
     * Replace unwanted tiles while preserving coverage during zoom.
     *
     * A failed decode clears all tiles and stops further tile reads
     * from this image.
     *
     * @param request Wanted tiles and those to retain during a glide.
     */
    suspend fun keepTiles(request: ComicTileRequest) {
        pruneTiles(request)
        for (tile in request.wanted) {
            currentCoroutineContext().ensureActive()
            if (closing || tileDecodeFailed) return
            if (tile !in decoded) readTile(tile)
        }
        pruneTiles(request)
    }

    private fun pruneTiles(request: ComicTileRequest) {
        val keys = decoded.keys
        val _ = keys.retainAll(retainedComicTiles(keys, request))
    }

    private suspend fun readTile(tile: ComicTile) =
        withContext(NonCancellable) {
            val (l, t, r, b) = tile.bounds
            val bitmap = withContext(io) {
                decodeRegion(Rect(l, t, r, b), tile.sampleSize)
                    ?.asImageBitmap()
            }
            if (closing) return@withContext
            if (bitmap == null) {
                tileDecodeFailed = true
                decoded.clear()
            } else {
                decoded[tile] = bitmap
                hasDecodedAnyTile = true
            }
        }

    /** Block new reads and release this image's tiles and decoder. */
    fun close() {
        closing = true
        decoded.clear()
        io.dispatch(EmptyCoroutineContext) {
            synchronized(decoder) { decoder.recycle() }
        }
    }
}

/**
 * Fetch a comic picture for display or warm its disk cache.
 *
 * @param picture Address and source identity of an image to load.
 * @param retry Whether to bypass disk cache reads for this attempt.
 * @param prefetch Whether to fetch without decoding display pixels.
 * @param allowHardware Whether a fallback bitmap can use hardware
 *     storage.
 * @return Successful load, including a cache-only result for prefetch,
 *     or null if loading fails.
 */
@OptIn(ExperimentalCoilApi::class)
internal suspend fun Context.loadComicPicture(
    picture: SourcePicture,
    retry: Boolean = false,
    prefetch: Boolean = false,
    allowHardware: Boolean = true
): SuccessResult? {
    val disk = if (retry) {
        CachePolicy.WRITE_ONLY
    } else {
        CachePolicy.ENABLED
    }
    val req = ImageRequest.Builder(this).data(picture)
        .allowHardware(allowHardware)
        .memoryCachePolicy(CachePolicy.DISABLED).diskCachePolicy(disk)
        .decoderFactory(
            if (prefetch) BlackholeDecoder.Factory() else comicDecoder
        ).build()
    return imageLoader.execute(req) as? SuccessResult
}

private val comicDecoder = Decoder.Factory { res, _, _ ->
    Decoder {
        openRegions(res.source)?.let {
            DecodeResult(ComicImage(it), isSampled = false)
        }
    }
}

private val jpegMarker = "ffd8".decodeHex()

private fun openRegions(src: ImageSource): BitmapRegionDecoder? {
    return try {
        val file = src.file().toFile()
        if (src.source().rangeEquals(0, jpegMarker)) {
            val tag = ExifInterface(file.path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            if (tag > ExifInterface.ORIENTATION_NORMAL) return null
        }
        FileInputStream(file).use {
            // deprecated overload -- file descriptors on API 26.
            @Suppress("DEPRECATION")
            BitmapRegionDecoder.newInstance(it.fd, false)
        }
    } catch (_: IOException) {
        null
    }
}
