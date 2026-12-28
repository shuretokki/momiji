package io.github.shuretokki.sonnet.reader.comic

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import io.github.shuretokki.sonnet.plugin.ChapterPath
import io.github.shuretokki.sonnet.reader.Strip
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

internal class ComicGestures(
    private val readZoom: () -> ComicZoom,
    val onZoom: (ComicZoom) -> Unit,
    val onTap: () -> Unit,
    val readActiveGlide: () -> ComicGlide?,
    val setActiveGlide: (ComicGlide?) -> Unit
) {
    val zoom get() = readZoom()
}

/**
 * Retain zoom and active glide state while a chapter stays open.
 *
 * @param path Opened chapter that starts with base zoom on a change.
 * @param widthFraction Fit width as a fraction of available width.
 * @param onTap Action for a single tap that does not stop a glide.
 * @return Gesture state with access to updated tap and zoom actions.
 */
@Composable
internal fun rememberComicGestures(
    path: ChapterPath,
    widthFraction: Float,
    onTap: () -> Unit
): ComicGestures {
    val tap by rememberUpdatedState(onTap)
    val width by rememberUpdatedState(widthFraction)
    return remember(path) {
        var zoom by mutableStateOf(ComicZoom())
        var glide by mutableStateOf<ComicGlide?>(null)
        ComicGestures(
            { zoom.copy(widthFraction = width) },
            { zoom = it },
            { tap() },
            { glide },
            { glide = it }
        )
    }
}

/**
 * Handle taps, pinch zoom, and horizontal panning for a comic strip.
 *
 * A touch stops any active zoom glide. A single finger can pan
 * horizontally when zoomed in and a drag begins horizontally.
 *
 * @param gestures Zoom state and tap action for this strip.
 * @param place List state used to anchor zoom and vertical movement.
 * @param strip Loaded chapters used to locate comic pictures.
 * @return Modifier with gesture handling for this reader surface.
 */
@Composable
internal fun Modifier.comicGestures(
    gestures: ComicGestures,
    place: LazyListState,
    strip: Strip
): Modifier {
    val liveStrip by rememberUpdatedState(strip)
    val touch = remember(gestures, place) { ComicGlideGesture() }
    return pointerInput(gestures, place) {
        coroutineScope {
            detectTapGestures(
                onTap = { if (!touch.stoppedGlide) gestures.onTap() },
                onDoubleTap = { pt ->
                    val plan = place.planComicGlide(
                        liveStrip,
                        gestures.zoom,
                        pt
                    )
                    if (plan != null) {
                        touch.glide = launch {
                            place.runComicGlide(plan, gestures)
                        }
                    }
                }
            )
        }
    }.pointerInput(gestures, place) {
        comicDrags(touch, { gestures.zoom.enlarged }) {
            place.transformComic(liveStrip, gestures, it)
        }
    }
}

private class ComicGlideGesture {
    var glide: Job? = null
    var stoppedGlide = false
}

private suspend fun PointerInputScope.comicDrags(
    touch: ComicGlideGesture,
    enlarged: () -> Boolean,
    onTransform: (ComicTransform) -> Unit
) = awaitEachGesture {
    val pass = PointerEventPass.Initial
    val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
    touch.stoppedGlide = touch.glide?.isActive == true
    touch.glide?.cancel()
    val drag = ComicDrag(down.position, viewConfiguration.touchSlop)
    do {
        val event = awaitPointerEvent(pass)
        val move = drag.move(event, size.width.toFloat(), enlarged())
        if (move != null) {
            onTransform(move)
            for (change in event.changes) change.consume()
        }
    } while (event.changes.any { it.pressed })
}

private class ComicDrag(
    private val down: Offset,
    private val slop: Float
) {
    private var horizontal: Boolean? = null
    private var pinched = false

    fun move(
        event: PointerEvent,
        viewportWidth: Float,
        enlarged: Boolean
    ): ComicTransform? {
        val fingers = event.changes.filter {
            it.pressed && it.previousPressed
        }
        return when {
            fingers.size > 1 -> {
                pinched = true
                event.pinch(viewportWidth)
            }

            !pinched && enlarged -> {
                fingers.singleOrNull()?.let { pan(it, viewportWidth) }
            }

            else -> null
        }
    }

    private fun pan(
        p: PointerInputChange,
        viewportWidth: Float
    ): ComicTransform? {
        val delta = p.position - down
        if (horizontal == null && delta.getDistance() > slop) {
            horizontal = abs(delta.x) > abs(delta.y)
        }
        if (horizontal != true) return null
        val pan = Offset(p.position.x - p.previousPosition.x, 0f)
        return ComicTransform(
            p.previousPosition,
            pan,
            viewportWidth,
            1f
        )
    }
}

private fun PointerEvent.pinch(width: Float) = ComicTransform(
    calculateCentroid(useCurrent = false),
    calculatePan(),
    width,
    calculateZoom()
)

internal data class ComicTransform(
    val pivot: Offset,
    val pan: Offset,
    val viewportWidth: Float,
    val factor: Float
)

/**
 * Apply a gesture's zoom and pan around a point in this list.
 *
 * Update zoom even with no visible item. Request a vertical scroll
 * only when scale or vertical pan changes and an anchor exists.
 *
 * @param strip Loaded chapters used to identify a comic anchor.
 * @param gestures Zoom state to update.
 * @param transform Pivot, pan, and viewport width in pixels, plus a
 *     scale multiplier.
 */
internal fun LazyListState.transformComic(
    strip: Strip,
    gestures: ComicGestures,
    transform: ComicTransform
) {
    val zoom = gestures.zoom
    val (pivot, pan, width, factor) = transform
    val next = zoom.move(factor, pivot.x, pan.x, width)
    if (zoom != next) gestures.onZoom(next)
    if (zoom.scale == next.scale && pan.y == 0f) return
    val info = layoutInfo
    val y = pivot.y + info.viewportStartOffset
    val item = info.visibleItemsInfo.lastOrNull { it.offset <= y }
        ?: info.visibleItemsInfo.firstOrNull() ?: return
    val ratio = if (strip.spot(item.index).isComicPicture) {
        next.scale / zoom.scale
    } else {
        1f
    }
    val pos = zoomedScrollOffset(
        -item.offset.toFloat(),
        y,
        pan.y,
        ratio
    )
    requestScrollToItem(item.index, pos.roundToInt())
}
