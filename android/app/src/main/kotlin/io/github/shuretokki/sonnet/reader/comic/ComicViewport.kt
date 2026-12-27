package io.github.shuretokki.sonnet.reader.comic

import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.ui.geometry.Rect

internal data class ComicViewport(
    val width: Int,
    val top: Int,
    val bottom: Int,
    val itemSpans: Map<Int, IntRange>
) {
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

internal fun LazyListLayoutInfo.comicViewport() = ComicViewport(
    viewportSize.width,
    viewportStartOffset,
    viewportEndOffset,
    visibleItemsInfo.associate {
        it.index to it.offset..it.offset + it.size
    }
)

internal fun Rect.zoomedViewport(
    pivotY: Float,
    ratio: Float,
    left: Float
): Rect {
    val y = zoomedScrollOffset(top, pivotY, 0f, ratio)
    return Rect(left, y, left + width, y + height)
}
