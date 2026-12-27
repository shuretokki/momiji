package io.github.shuretokki.sonnet.reader.comic

import androidx.compose.animation.core.animate
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import io.github.shuretokki.sonnet.design.menuSpring
import io.github.shuretokki.sonnet.reader.Strip
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt

internal data class ComicGlide(
    val start: ComicZoom,
    val tap: Offset,
    val viewport: ComicViewport,
    val anchorIndex: Int,
    val anchorScrollOffset: Int
) {
    val endScale get() = start.doubleTapScale()

    fun zoomAt(scale: Float) = start.move(
        scale / start.scale,
        tap.x,
        0f,
        viewport.width.toFloat()
    )

    fun scrollOffsetAt(scale: Float) = zoomedScrollOffset(
        anchorScrollOffset.toFloat(),
        tap.y,
        0f,
        scale / start.scale
    ).roundToInt()
}

internal fun LazyListState.planComicGlide(
    strip: Strip,
    zoom: ComicZoom,
    tap: Offset
): ComicGlide? {
    val info = layoutInfo
    val pt = tap.copy(y = tap.y + info.viewportStartOffset)
    val items = info.visibleItemsInfo.filter {
        strip.spot(it.index).isComicPicture
    }
    val row = items.lastOrNull { it.offset <= pt.y }
        ?: items.firstOrNull() ?: return null
    val view = info.comicViewport()
    return ComicGlide(zoom, pt, view, row.index, -row.offset)
}

internal suspend fun LazyListState.runComicGlide(
    glide: ComicGlide,
    gestures: ComicGestures
) {
    val motion = coroutineContext[MotionDurationScale]?.scaleFactor
    if (motion == 0f) {
        applyGlideFrame(glide, gestures, glide.endScale)
        return
    }
    gestures.setActiveGlide(glide)
    try {
        animate(
            glide.start.scale,
            glide.endScale,
            animationSpec = menuSpring
        ) { scale, _ ->
            applyGlideFrame(glide, gestures, scale)
        }
    } finally {
        gestures.setActiveGlide(null)
    }
}

private fun LazyListState.applyGlideFrame(
    glide: ComicGlide,
    gestures: ComicGestures,
    scale: Float
) {
    gestures.onZoom(glide.zoomAt(scale))
    requestScrollToItem(glide.anchorIndex, glide.scrollOffsetAt(scale))
}
