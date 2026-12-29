package io.github.shuretokki.momiji.reader

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.SourcePicture
import io.github.shuretokki.momiji.reader.comic.ComicSize
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate

private const val CHECKPOINT_INTERVAL_MS = 300L

/**
 * Start a chapter at its top, or where reading stopped.
 *
 * @param state Opened chapter and any saved starting place.
 * @return Saveable list position for this chapter, including its
 *     restored scroll offset.
 */
@Composable
internal fun rememberPlace(state: ReaderState): LazyListState {
    val at = state.start?.takeIf { it.path == state.opened }
    return key(state.opened, at) {
        rememberSaveable(saver = LazyListState.Saver) {
            LazyListState(at?.item ?: 0, at?.offsetPx ?: 0)
        }
    }
}

/**
 * Keep a comic position when its picture width changes.
 *
 * Restore a saved comic position before first layout.
 *
 * @param strip Loaded chapters that contain this list position.
 * @param place List state whose first visible item is being restored.
 * @param readPictureSizes Supplies known picture dimensions.
 * @param widthFraction Fit width as a fraction of available width.
 * @return True once no correction is needed or a corrected scroll has
 *     been requested.
 */
@Composable
internal fun rememberComicRestoreReady(
    strip: Strip,
    place: LazyListState,
    readPictureSizes: () -> Map<SourcePicture, ComicSize>,
    widthFraction: Float
): Boolean {
    var priorWidth by rememberSaveable(place) {
        mutableFloatStateOf(1f)
    }
    val at = remember(place, widthFraction) {
        val ratio = widthFraction / priorWidth
        place.correctedOffset(strip, readPictureSizes(), ratio)
    }
    var settled by remember(place) { mutableStateOf(at == null) }
    SideEffect(place, widthFraction) {
        if (at != null) {
            place.requestScrollToItem(place.firstVisibleItemIndex, at)
            settled = true
        }
        priorWidth = widthFraction
    }
    return settled
}

private fun LazyListState.correctedOffset(
    strip: Strip,
    sizes: Map<SourcePicture, ComicSize>,
    scaleRatio: Float
): Int? {
    val pos = firstVisibleItemScrollOffset
    val spot = strip.spot(firstVisibleItemIndex)
    val at = restoreComicOffset(spot, pos, sizes, scaleRatio)
    return at.takeIf { it != pos }
}

/**
 * Keep a saved offset only where a list item can support it.
 *
 * @param spot Item that opens at a saved position.
 * @param offsetPx Saved offset into that item in pixels.
 * @param sizes Known comic picture dimensions.
 * @param scaleRatio New comic fit width divided by previous fit width.
 * @return Zero for a comic title or picture with unknown dimensions,
 *     or a scaled offset into a picture with known dimensions.
 *     Text and chapter endings keep their offsets.
 */
internal fun restoreComicOffset(
    spot: Spot,
    offsetPx: Int,
    sizes: Map<SourcePicture, ComicSize>,
    scaleRatio: Float = 1f
): Int {
    val pic = spot.comicPicture
    val title = spot.chapter.isComic &&
        spot.item < FIRST_CHAPTER_BLOCK_INDEX
    return when {
        title -> 0
        pic == null -> offsetPx
        pic !in sizes -> 0
        else -> (offsetPx * scaleRatio).roundToInt()
    }
}

/**
 * Save reading checkpoints during scrolling, on pause, and on exit.
 *
 * Wait for a chapter list before replacing progress in another chapter.
 * Save comic offsets in pixels at full width and base zoom.
 *
 * @param state Loaded chapters and chapter-list status.
 * @param place List state that reports visible items and offsets.
 * @param actions Saves a position and marks eligible chapters read.
 * @param zoomScale Comic scale relative to unzoomed full width.
 * @param readPictureSizes Supplies known picture dimensions.
 */
@Composable
internal fun KeepPlace(
    state: ReaderState,
    place: LazyListState,
    actions: ReaderActions,
    zoomScale: Float,
    readPictureSizes: () -> Map<SourcePicture, ComicSize>
) {
    val strip = state.strip ?: return
    if (state.waitingForChapterList &&
        state.from?.path != state.opened
    ) {
        return
    }
    var resumed by remember(place) { mutableStateOf(false) }
    val read by rememberUpdatedState {
        place.visiblePlace(strip, zoomScale, readPictureSizes())
    }
    val keep = { at: VisibleReadingPlace ->
        actions.keepPlace(at.spot, at.offsetPx, at.finished, at.sizes)
    }
    LaunchedEffect(place, actions) {
        snapshotFlow { if (resumed) read() else null }
            .conflate().collect {
                if (resumed && it != null) {
                    read()?.let(keep)
                    delay(CHECKPOINT_INTERVAL_MS)
                }
            }
    }
    LifecycleResumeEffect(place, actions) {
        resumed = true
        onPauseOrDispose {
            resumed = false
            read()?.let(keep)
        }
    }
}

private data class VisibleReadingPlace(
    val spot: Spot,
    val offsetPx: Int,
    val finished: Boolean,
    val sizes: Map<SourcePicture, ComicSize>
)

private fun LazyListState.visiblePlace(
    strip: Strip,
    zoom: Float,
    sizes: Map<SourcePicture, ComicSize>
): VisibleReadingPlace? {
    val seen = layoutInfo.visibleItemsInfo.lastOrNull() ?: return null
    val spot = strip.spot(firstVisibleItemIndex)
    val pos = firstVisibleItemScrollOffset
    return VisibleReadingPlace(
        spot,
        if (spot.isComicPicture) (pos / zoom).roundToInt() else pos,
        spot.canFinishChapter(seen.index, sizes),
        sizes
    )
}

/**
 * Measure time while a resumed reader displays loaded chapter content.
 *
 * Count pictures when their renderers report visible pixels.
 *
 * @param strip Loaded chapters corresponding to list indices.
 * @param place List state with positions of visible content.
 * @param isPictureVisible Checks for visible pixels at a row index.
 * @param duration Receives visible chapter changes.
 */
@Composable
internal fun KeepDuration(
    strip: Strip,
    place: LazyListState,
    isPictureVisible: (Int) -> Boolean,
    duration: ReadingDuration
) {
    val surface = remember(place, duration) { Any() }
    val chapters by rememberUpdatedState(strip)
    val shown by rememberUpdatedState(isPictureVisible)
    var resumed by remember(surface) { mutableStateOf(false) }
    LifecycleResumeEffect(surface) {
        resumed = true
        val path = place.visibleChapter(chapters, shown)
        duration.setVisibleChapter(surface, path)
        onPauseOrDispose {
            resumed = false
            duration.setVisibleChapter(surface, null)
        }
    }
    LaunchedEffect(surface) {
        snapshotFlow {
            if (resumed) place.visibleChapter(chapters, shown) else null
        }.collect {
            if (resumed) duration.setVisibleChapter(surface, it)
        }
    }
}

private fun LazyListState.visibleChapter(
    strip: Strip,
    isPictureVisible: (Int) -> Boolean
) = layoutInfo.run {
    visibleItemsInfo.firstNotNullOfOrNull { item ->
        val shown = item.size > 0 &&
            item.offset < viewportEndOffset &&
            item.offset + item.size > viewportStartOffset
        if (!shown) return@firstNotNullOfOrNull null
        strip.readableChapter(item.index, isPictureVisible)
    }
}

/**
 * Find a chapter whose visible row has readable content.
 *
 * @param index Row index in this strip.
 * @param isPictureVisible Checks for visible pixels at a row index.
 * @return Chapter path, or null for placeholders and decorative rows.
 */
internal fun Strip.readableChapter(
    index: Int,
    isPictureVisible: (Int) -> Boolean
): ChapterPath? {
    val spot = spot(index)
    val idx = spot.item - FIRST_CHAPTER_BLOCK_INDEX
    val block = spot.chapter.blocks.getOrNull(idx) ?: return null
    val count = when (block) {
        is ChapterBlock.Picture -> isPictureVisible(index)

        ChapterBlock.Separator -> false

        is ChapterBlock.Heading, is ChapterBlock.Paragraph,
        is ChapterBlock.Quote -> true
    }
    return spot.chapter.path.takeIf { count }
}
