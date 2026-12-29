package io.github.shuretokki.momiji.library

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.core.graphics.scale
import coil3.BitmapImage
import coil3.EventListener
import coil3.ImageLoader
import coil3.memory.MemoryCache
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

private const val SAMPLE_SIZE_PX = 32
private const val BATCH_SIZE = 4

/**
 * Sample cached covers outside composition for one app process.
 *
 * @param context Application context for local image requests.
 * @param library Shelf to watch and update in batches.
 * @param dispatcher Background dispatcher for local cache reads.
 */
internal class CoverColorWorker(
    private val context: Context,
    private val library: NovelLibrary,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) : EventListener() {
    private val arrivals = MutableStateFlow(0L)
    private val attempted = mutableMapOf<NovelKey, String>()

    /**
     * Save colors as shelf records change or covers enter a cache.
     *
     * If sampling fails, retry after a cover change or app restart.
     * Skip inline covers, which show without waiting.
     *
     * @param loader Shared loader with disk and memory caches.
     */
    suspend fun watch(loader: ImageLoader): Unit =
        withContext(dispatcher) {
            var known: Map<NovelKey, String?>? = null
            library.shelf.combine(arrivals) { shelf, _ -> shelf }
                .conflate().collect { shelf ->
                    val addrs =
                        shelf.novels.associate { it.key to it.cover }
                    if (known != addrs) {
                        val _ = attempted.entries.removeAll {
                            addrs[it.key] != it.value
                        }
                        known = addrs
                        save(emptyMap())
                    }
                    sampleShelf(loader, shelf)
                }
        }

    override fun onSuccess(
        request: ImageRequest,
        result: SuccessResult
    ) {
        if (result.diskCacheKey != null ||
            result.memoryCacheKey != null
        ) {
            arrivals.update { it + 1 }
        }
    }

    private suspend fun sampleShelf(
        loader: ImageLoader,
        shelf: NovelShelf
    ) {
        val pending = shelf.novels.filter {
            it.kept && it.loadingColor == null &&
                !it.cover.isNullOrBlank() &&
                !it.cover.startsWith("data:", true)
        }
        for (group in pending.chunked(BATCH_SIZE)) {
            val batch = group.mapNotNull { novel ->
                sample(loader, novel)?.let { novel.key to it }
            }.toMap()
            if (batch.isNotEmpty()) save(batch)
            yield()
        }
    }

    private suspend fun sample(
        loader: ImageLoader,
        novel: NovelRecord
    ): SavedCoverColor? {
        val pic = novel.coverPicture()?.takeUnless {
            attempted[novel.key] == it.address
        } ?: return null
        val keys = listOf(pic.cacheKey(), pic.original().cacheKey())
        return keys.distinct().firstNotNullOfOrNull { key ->
            sampleCached(loader, key) {
                attempted[novel.key] = pic.address
            }
        }?.let { SavedCoverColor(pic.address, it) }
    }

    private suspend fun sampleCached(
        loader: ImageLoader,
        key: String,
        onHit: () -> Unit
    ): Int? {
        val disk = loader.diskCache?.openSnapshot(key)
        val mem = loader.memoryCache?.get(MemoryCache.Key(key))
        if (disk == null && mem == null) return null
        onHit()
        val bmp = disk?.use {
            val req = ImageRequest.Builder(context)
                .data(it.data.toFile())
                .size(SAMPLE_SIZE_PX)
                .allowHardware(false)
                .diskCachePolicy(CachePolicy.DISABLED)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .networkCachePolicy(CachePolicy.DISABLED)
                .build()
            val res = loader.execute(req) as? SuccessResult
            (res?.image as? BitmapImage)?.bitmap
        } ?: (mem?.image as? BitmapImage)?.bitmap
        return bmp?.sampleColor()
    }

    private suspend fun save(colors: Map<NovelKey, SavedCoverColor>) {
        try {
            library.saveCoverColors(colors)
        } catch (err: IOException) {
            val _ =
                Log.w("CoverColor", "Could not save cover colors", err)
        }
    }
}

private fun Bitmap.sampleColor(): Int? {
    val max = maxOf(width, height)
    val w = (width * SAMPLE_SIZE_PX / max).coerceAtLeast(1)
    val h = (height * SAMPLE_SIZE_PX / max).coerceAtLeast(1)
    val small = scale(w, h)
    val bmp = if (small.config == Bitmap.Config.HARDWARE) {
        small.copy(Bitmap.Config.ARGB_8888, false) ?: return null
    } else {
        small
    }
    val px = IntArray(w * h)
    bmp.getPixels(px, 0, w, 0, 0, w, h)
    return coverColor(px)
}
