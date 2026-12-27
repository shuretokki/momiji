package io.github.shuretokki.sonnet.reader

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntRect
import org.junit.Assert.assertEquals
import org.junit.Test

class ComicTileTest {
    private val size = ComicSize(800, 2500)

    @Test
    fun comicTileBounds_keepsTilesWithinHalfScreenMargin() {
        val view = Rect(0f, 1050f, 400f, 1450f)
        assertEquals(
            setOf(
                ComicTile(IntRect(0, 512, 512, 1024), 1),
                ComicTile(IntRect(0, 1024, 512, 1536), 1),
                ComicTile(IntRect(0, 1536, 512, 2048), 1)
            ),
            comicTileBounds(size, view, 1f)
        )
    }

    @Test
    fun comicTileBounds_clampsAtPictureEdges() {
        val top = Rect(-10f, -50f, 200f, 350f)
        assertEquals(
            setOf(
                ComicTile(IntRect(0, 0, 512, 512), 1),
                ComicTile(IntRect(0, 512, 512, 1024), 1)
            ),
            comicTileBounds(size, top, 1f)
        )
        val end = Rect(650f, 2200f, 900f, 2600f)
        assertEquals(
            setOf(
                ComicTile(IntRect(512, 1536, 800, 2048), 1),
                ComicTile(IntRect(512, 2048, 800, 2500), 1)
            ),
            comicTileBounds(size, end, 1f)
        )
    }

    @Test
    fun comicTileBounds_reusesTilesAcrossSmallScrolls() {
        val view = Rect(0f, 1050f, 400f, 1450f)
        val next = Rect(0f, 1060f, 400f, 1460f)
        assertEquals(
            comicTileBounds(size, view, 1f),
            comicTileBounds(size, next, 1f)
        )
    }
}
