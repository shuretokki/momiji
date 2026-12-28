package io.github.shuretokki.momiji.reader.comic

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Test

class ComicGlideTest {
    private val viewport = ComicViewport(1080, 0, 2400, emptyMap())
    private val tap = Offset(300.5f, 702.5f)

    @Test
    fun scrollOffsetAt_returnsToSameOffsetAfterBothGlides() {
        val start = ComicGlide(ComicZoom(), tap, viewport, 1, 4301)
        val end = start.copy(
            start = start.zoomAt(2f),
            anchorScrollOffset = start.scrollOffsetAt(2f)
        )
        assertEquals(4301, end.scrollOffsetAt(1f))
        assertEquals(ComicZoom(), end.zoomAt(1f))
    }

    @Test
    fun zoomAt_resumesFromAnInterruptedFrame() {
        val glide = ComicGlide(ComicZoom(), tap, viewport, 1, 4301)
        val mid = glide.zoomAt(1.5f)
        val at = glide.scrollOffsetAt(1.5f)
        val next = glide.copy(start = mid, anchorScrollOffset = at)
        assertEquals(mid, next.zoomAt(1.5f))
        assertEquals(at, next.scrollOffsetAt(1.5f))
        assertEquals(4301, next.scrollOffsetAt(1f))
        val pan = mid.move(1f, tap.x, 50f, 1080f)
        assertEquals(100.25f, pan.leftOffset, 0f)
    }
}
