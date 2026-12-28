package io.github.shuretokki.momiji.reader.comic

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

    @Test
    fun retainedComicTiles_keepsCoverageUntilReplacementsAreReady() {
        val old = ComicTile(IntRect(0, 0, 1024, 1024), 2)
        val new = ComicTile(IntRect(0, 0, 512, 512), 1)
        val far = ComicTile(IntRect(0, 2048, 1024, 2500), 2)
        val req = ComicTileRequest(wanted = setOf(new))
        val waiting = retainedComicTiles(setOf(old, far), req)
        val ready = retainedComicTiles(setOf(old, new), req)
        assertEquals(setOf(old), waiting)
        assertEquals(setOf(new), ready)
        val both = setOf(old, new)
        val glide = req.copy(keepDuringGlide = setOf(old))
        assertEquals(both, retainedComicTiles(both, glide))
    }

    @Test
    fun comicDrawOrder_drawsFullWidthTilesBeforeDetail() {
        val size = ComicSize(2480, 15000)
        val view = Rect(900f, 9000f, 1980f, 11400f)
        val tiles = comicTilesAtZoom(size, view, ComicZoom(scale = 2f))
        val order = comicDrawOrder(tiles)
        assertEquals(2, order.first().sampleSize)
        assertEquals(1, order.last().sampleSize)
        val coarse = tiles.filter { it.sampleSize == 2 }
        assertEquals(0, coarse.minOf { it.bounds.left })
        assertEquals(size.width, coarse.maxOf { it.bounds.right })
    }
}
