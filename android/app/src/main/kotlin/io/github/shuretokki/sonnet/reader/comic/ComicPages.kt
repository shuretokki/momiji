package io.github.shuretokki.sonnet.reader.comic

import android.content.Context
import android.net.ConnectivityManager
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil3.Image
import io.github.shuretokki.sonnet.plugin.SourcePicture
import io.github.shuretokki.sonnet.reader.Strip
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Manage comic picture sizes, loaded pages, and tiles for a strip.
 *
 * Load pictures and tiles only while active and resumed. Release
 * open pictures when this composition leaves.
 *
 * @param strip Loaded chapters with positions of comic pictures.
 * @param active Whether this reader can start picture loads.
 * @param layout Supplies visible item positions and viewport size.
 * @param gestures Supplies active zoom and transitions for tile loads.
 * @return Page access and retry actions, or null while a strip with
 *     comic pictures still waits for its initial cached size lookup.
 */
@Composable
internal fun rememberComicPages(
    strip: Strip,
    active: Boolean,
    layout: () -> LazyListLayoutInfo,
    gestures: ComicGestures
): ComicPages? {
    val ctx = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val entries = remember(strip) { strip.comicEntries() }
    val liveEntries = rememberUpdatedState(entries)
    val pictureIndex = rememberUpdatedState(strip.endingPictureIndex())
    val hasPictures = entries.isNotEmpty()
    val path = strip.chapters.first().path
    val work = remember(ctx, path) { ComicLoads(ctx) }
    LaunchedEffect(work, entries) {
        if (entries.isNotEmpty()) work.readSizes(entries)
    }
    LaunchedEffect(
        work,
        layout,
        gestures,
        active,
        hasPictures,
        lifecycle
    ) {
        if (active && hasPictures) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val _ = launch { work.keepTiles(layout, gestures) }
                work.load({ liveEntries.value }, layout) {
                    pictureIndex.value
                }
            }
        }
    }
    DisposableEffect(work) { onDispose { work.close() } }
    if (hasPictures && !work.sizesRead.value) return null
    return remember(work) {
        ComicPages(
            work.sizes::toMap,
            work.pagesByIndex::get,
            work::retry
        )
    }
}

/**
 * Provide live access to comic picture loading and retry actions.
 *
 * @property readPictureSizes Supplies known source dimensions.
 * @property pageAt Finds a completed load at a zero-based list index,
 *     or null if no completed load is retained there.
 * @property retry Requests another load for a zero-based list index.
 */
internal data class ComicPages(
    val readPictureSizes: () -> Map<SourcePicture, ComicSize>,
    val pageAt: (Int) -> ComicPage?,
    val retry: (Int) -> Unit
)

internal data class ComicPage(
    val entry: ComicEntry,
    val image: Image?,
    val attempt: Int
) {
    /** Expose an image only after usable pixels are ready to draw. */
    val shownImage: Image?
        get() = image.takeUnless {
            it is ComicImage &&
                (it.tileDecodeFailed || !it.hasDecodedAnyTile)
        }
}

internal data class ComicEntry(
    val listIndex: Int,
    val picture: SourcePicture
)

private data class ComicWindow(
    val entries: List<ComicEntry>,
    val visible: IntRange,
    val attempts: Map<Int, Int>,
    val endingPictureIndex: Int?
)

private class ComicLoads(
    private val ctx: Context,
    private val io: CoroutineDispatcher = Dispatchers.IO
) {
    private val files = ComicSizeStore(
        ctx.filesDir.resolve("comic-sizes")
    )
    private val net = ctx.getSystemService(
        ConnectivityManager::class.java
    )
    private val attempts = mutableStateMapOf<Int, Int>()
    private val completedAttempts = mutableMapOf<ComicEntry, Int>()
    private val warmed = mutableSetOf<SourcePicture>()
    private var openEntries = emptySet<ComicEntry>()
    val sizesRead = mutableStateOf(false)
    val sizes = mutableStateMapOf<SourcePicture, ComicSize>()
    val pagesByIndex = mutableStateMapOf<Int, ComicPage>()

    suspend fun readSizes(entries: List<ComicEntry>) {
        val missing = entries.map { it.picture }.distinct()
            .filterNot { it in sizes }
        val kept = withContext(io) {
            missing.mapNotNull { pic ->
                files.read(pic)?.let { pic to it }
            }
        }
        for ((pic, size) in kept) {
            if (pic !in sizes) sizes[pic] = size
        }
        sizesRead.value = true
    }

    suspend fun load(
        entries: () -> List<ComicEntry>,
        layout: () -> LazyListLayoutInfo,
        endingPictureIndex: () -> Int?
    ) {
        val demand = snapshotFlow {
            val items = layout().visibleItemsInfo
            val first = items.firstOrNull()?.index ?: 0
            val last = items.lastOrNull()?.index ?: -1
            ComicWindow(
                entries(),
                first..last,
                attempts.toMap(),
                endingPictureIndex()
            )
        }.combine(net.observeMetering()) { win, metered ->
            comicDemand(
                win.entries,
                win.visible,
                win.attempts,
                metered,
                win.endingPictureIndex
            )
        }.onEach(::retainOpenPages)
        runComicQueue(demand, ::needsLoad) { req ->
            val idx = endingPictureIndex()
            loadPicture(req, allowHardware = req.entry.listIndex != idx)
        }
    }

    private fun retainOpenPages(loads: List<ComicLoad>) {
        openEntries = loads.filter { it.openForReading }
            .map { it.entry }.toSet()
        val _ = warmed.retainAll(loads.map { it.entry.picture }.toSet())
        for ((idx, page) in pagesByIndex.toMap()) {
            if (page.entry !in openEntries) drop(idx)
        }
    }

    private fun needsLoad(req: ComicLoad): Boolean {
        if (!req.openForReading) return req.entry.picture !in warmed
        val page = pagesByIndex[req.entry.listIndex]
        return page == null || page.entry != req.entry ||
            page.attempt != req.attempt
    }

    private suspend fun loadPicture(
        req: ComicLoad,
        allowHardware: Boolean
    ) {
        val (entry, open, attempt) = req
        val pic = entry.picture
        if (!open) {
            val _ = ctx.loadComicPicture(pic, prefetch = true)
            val _ = warmed.add(pic)
            return
        }
        val idx = entry.listIndex
        drop(idx)
        val retry = attempt > (completedAttempts[entry] ?: 0)
        val res = ctx.loadComicPicture(
            pic,
            retry = retry,
            allowHardware = allowHardware
        )
        val _ = warmed.add(pic)
        val image = res?.image?.takeIf { it.width > 0 && it.height > 0 }
        if (retry) completedAttempts[entry] = attempt
        if (entry in openEntries) {
            pagesByIndex[idx] = ComicPage(entry, image, attempt)
        } else {
            val _ = (image as? ComicImage)?.close()
        }
        if (image != null) {
            val size = ComicSize(image.width, image.height)
            if (sizes.put(pic, size) != size) {
                withContext(io + NonCancellable) {
                    files.keep(pic, size)
                }
            }
        }
    }

    suspend fun keepTiles(
        layout: () -> LazyListLayoutInfo,
        gestures: ComicGestures
    ) {
        snapshotFlow {
            val glide = gestures.readActiveGlide()
            val viewport = glide?.viewport ?: layout().comicViewport()
            val zoom = glide?.start ?: gestures.zoom
            comicTileDemand(pagesByIndex, viewport, zoom, glide)
        }.collectLatest { wanted ->
            coroutineScope {
                for ((image, req) in wanted) {
                    val _ = launch { image.keepTiles(req) }
                }
            }
        }
    }

    fun retry(listIndex: Int) {
        attempts[listIndex] = (attempts[listIndex] ?: 0) + 1
    }

    fun close() {
        for (item in pagesByIndex.keys.toList()) drop(item)
    }

    private fun drop(item: Int) {
        val page = pagesByIndex.remove(item)
        val _ = (page?.image as? ComicImage)?.close()
    }
}
