package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.shuretokki.sonnet.plugin.SourcePicture
import io.github.shuretokki.sonnet.reader.comic.ComicSize
import kotlin.math.roundToInt
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce

private const val KEEP_DELAY_MS = 300L

/** Start a chapter at its top, or where reading stopped. */
@Composable
internal fun rememberPlace(state: ReaderState) =
    rememberSaveable(state.opened.text, saver = LazyListState.Saver) {
        val at = state.start?.takeIf { it.path == state.opened }
        LazyListState(at?.item ?: 0, at?.offsetPx ?: 0)
    }

@Composable
internal fun rememberComicRestoreReady(
    strip: Strip,
    place: LazyListState,
    readPictureSizes: () -> Map<SourcePicture, ComicSize>
): Boolean {
    val at = remember(place) {
        place.correctedOffset(strip, readPictureSizes())
    }
    var settled by remember(place) { mutableStateOf(at == null) }
    SideEffect(place) {
        if (at == null) return@SideEffect
        place.requestScrollToItem(place.firstVisibleItemIndex, at)
        settled = true
    }
    return settled
}

private fun LazyListState.correctedOffset(
    strip: Strip,
    sizes: Map<SourcePicture, ComicSize>
): Int? {
    val pos = firstVisibleItemScrollOffset
    val spot = strip.spot(firstVisibleItemIndex)
    return restoreComicOffset(spot, pos, sizes).takeIf { it != pos }
}

internal fun restoreComicOffset(
    spot: Spot,
    offsetPx: Int,
    sizes: Map<SourcePicture, ComicSize>
): Int {
    val pic = spot.comicPicture
    val title = spot.chapter.isComic &&
        spot.item < FIRST_CHAPTER_BLOCK_INDEX
    return if (title || (pic != null && pic !in sizes)) 0 else offsetPx
}

@OptIn(FlowPreview::class)
@Composable
internal fun KeepPlace(
    state: ReaderState,
    place: LazyListState,
    actions: ReaderActions,
    zoomScale: Float,
    readPictureSizes: () -> Map<SourcePicture, ComicSize>
) {
    val strip = state.strip ?: return
    if (state.waitingForChapterList) return
    val zoom by rememberUpdatedState(zoomScale)
    val observe = {
        place.visiblePlace(strip, zoom, readPictureSizes())
    }
    val keep = { at: VisibleReadingPlace ->
        actions.keepPlace(at.spot, at.offsetPx, at.finished, at.sizes)
    }
    LaunchedEffect(place, state.title, strip) {
        snapshotFlow(observe).debounce(KEEP_DELAY_MS).collect {
            if (it != null) keep(it)
        }
    }
    // leaving right after a scroll would miss that delayed save.
    LifecycleResumeEffect(place, state.title, strip) {
        onPauseOrDispose { observe()?.let(keep) }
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
