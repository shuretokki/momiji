package io.github.shuretokki.sonnet.reader.comic

import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.ui.geometry.Rect

internal data class ComicViewport(
    val width: Int,
    val top: Int,
    val bottom: Int,
    val itemSpans: Map<Int, IntRange>
) {
    /**
     * Locate a viewport relative to a scaled comic picture.
     *
     * Estimate a missing item's position against visible list edges.
     *
     * @param listIndex Zero-based index of this picture in its list.
     * @param pictureHeight Scaled picture height in pixels.
     * @param left Horizontal offset into this picture in pixels.
     * @return View rectangle in scaled picture pixels, or null when no
     *     list item is visible.
     */
    fun pictureBounds(
        listIndex: Int,
        pictureHeight: Float,
        left: Float
    ): Rect? {
        val first = itemSpans.entries.firstOrNull() ?: return null
        val row = itemSpans[listIndex]
        val y = row?.first?.toFloat() ?: if (listIndex < first.key) {
            first.value.first - pictureHeight
        } else {
            itemSpans.values.last().last.toFloat()
        }
        return Rect(left, top - y, left + width, bottom - y)
    }
}

/**
 * Capture geometry for locating comic tiles against a list viewport.
 *
 * @return Viewport size and visible item spans in pixels, with empty
 *     spans when no items are visible.
 */
internal fun LazyListLayoutInfo.comicViewport() = ComicViewport(
    viewportSize.width,
    viewportStartOffset,
    viewportEndOffset,
    visibleItemsInfo.associate {
        it.index to it.offset..it.offset + it.size
    }
)

/**
 * Move a viewport across a picture as its scale changes.
 *
 * @param pivotY Vertical zoom anchor in pixels relative to this view.
 * @param ratio New scale divided by previous scale.
 * @param left New horizontal offset in display pixels.
 * @return Viewport of unchanged width and height at its new position.
 */
internal fun Rect.zoomedViewport(
    pivotY: Float,
    ratio: Float,
    left: Float
): Rect {
    val y = zoomedScrollOffset(top, pivotY, 0f, ratio)
    return Rect(left, y, left + width, y + height)
}
