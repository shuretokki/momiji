package io.github.shuretokki.momiji.reader.comic

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.IntRect
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.SourcePicture
import io.github.shuretokki.momiji.reader.ChapterBlock
import io.github.shuretokki.momiji.reader.ChapterList
import io.github.shuretokki.momiji.reader.ReaderState
import io.github.shuretokki.momiji.reader.ReadyChapter
import io.github.shuretokki.momiji.reader.Spot
import io.github.shuretokki.momiji.reader.restoreComicOffset
import io.github.shuretokki.momiji.source.LoadState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ComicStripTest {
    @Test
    fun hasVisibleComicTiles_usesOnlyPixelsInClippedCanvas() {
        val view = Rect(0f, 80f, 100f, 160f)
        val above = IntRect(0, 0, 80, 40)
        val next = IntRect(0, 40, 80, 80)
        assertFalse(
            hasVisibleComicTiles(sequenceOf(above), 2f, 0f, view)
        )
        assertFalse(hasVisibleComicTiles(emptySequence(), 2f, 0f, view))
        assertFalse(
            hasVisibleComicTiles(sequenceOf(next), 2f, 160f, view)
        )
        assertTrue(
            hasVisibleComicTiles(sequenceOf(next), 2f, 60f, view)
        )
    }

    @get:Rule
    val folder = TemporaryFolder()

    private val key = SourceKey("https://example.org/list", "comic")
    private val picture = SourcePicture(
        "https://example.org/page.png",
        key
    )

    @Test
    fun comicLoadOrder_startsHereAndLimitsLookahead() {
        val order = comicLoadOrder(3, 9, false)
        assertEquals(listOf(3, 4, 2, 5, 6, 7), order)
        assertEquals(listOf(3, 4, 2, 5), comicLoadOrder(3, 9, true))
        assertEquals(listOf(0, 1, 2), comicLoadOrder(0, 3, false))
        assertEquals(listOf(2, 1), comicLoadOrder(2, 3, true))
        assertEquals(emptyList<Int>(), comicLoadOrder(-1, 3, false))
        assertEquals(emptyList<Int>(), comicLoadOrder(0, 0, true))
    }

    @Test
    fun comicSizeStore_restoresHeightWithoutPictureBytes() {
        val dir = folder.newFolder()
        val size = ComicSize(800, 15000)
        assertEquals(560f, reservedComicHeight(400f, null), 0f)
        ComicSizeStore(dir).keep(picture, size)
        val saved = ComicSizeStore(dir).read(picture)
        assertEquals(size, saved)
        assertEquals(7500f, reservedComicHeight(400f, saved), 0f)
        assertEquals(22500f, reservedComicHeight(1200f, saved), 0f)
        val other = picture.copy(key = SourceKey(key.listUrl, "other"))
        assertNull(ComicSizeStore(dir).read(other))
    }

    @Test
    fun canFinishChapter_requiresSizesForEveryComicPicture() {
        val next = picture.copy(address = "https://example.org/2.png")
        val chapter = ReadyChapter(
            ChapterPath("/1"),
            "One",
            listOf(
                ChapterBlock.Picture(picture, isComic = true),
                ChapterBlock.Picture(next, isComic = true)
            )
        )
        val spot = Spot(chapter, 4, 1)
        val size = ComicSize(800, 15000)
        val end = spot.first + spot.last
        val both = mapOf(picture to size, next to size)
        assertFalse(spot.canFinishChapter(end, emptyMap()))
        assertFalse(spot.canFinishChapter(end, mapOf(next to size)))
        assertFalse(spot.canFinishChapter(end - 1, both))
        assertTrue(spot.canFinishChapter(end, both))
    }

    @Test
    fun canFinishChapter_keepsTextAndInlinePictureBehavior() {
        val chapter = ReadyChapter(
            ChapterPath("/1"),
            "One",
            listOf(
                ChapterBlock.Paragraph(AnnotatedString("Text")),
                ChapterBlock.Picture(picture)
            )
        )
        val spot = Spot(chapter, 0, 1)
        assertFalse(spot.canFinishChapter(spot.last - 1, emptyMap()))
        assertTrue(spot.canFinishChapter(spot.last, emptyMap()))
    }

    @Test
    fun chaptersToFinishAbove_excludesComicsWithMissingDimensions() {
        val one = ChapterPath("/1")
        val two = ChapterPath("/2")
        val state = ReaderState(
            "Source",
            one,
            ChapterList(1),
            blocks = LoadState.Ready(
                listOf(ChapterBlock.Picture(picture, isComic = true))
            ),
            later = listOf(ReadyChapter(two, "Two", emptyList()))
        )
        val sizes = mapOf(picture to ComicSize(800, 15000))
        val none = state.chaptersToFinishAbove(two, emptyMap())
        val read = state.chaptersToFinishAbove(two, sizes)
        assertTrue(none.isEmpty())
        assertEquals(setOf(one), read)
    }

    @Test
    fun restoreComicOffset_startsAnUnmeasuredPictureAtItsTop() {
        val chapter = ReadyChapter(
            ChapterPath("/1"),
            "One",
            listOf(
                ChapterBlock.Paragraph(AnnotatedString("Text")),
                ChapterBlock.Picture(picture, isComic = true)
            )
        )
        val text = Spot(chapter, 0, 1)
        val comic = Spot(chapter, 0, 2)
        val sizes = mapOf(picture to ComicSize(800, 15000))
        assertEquals(5300, restoreComicOffset(text, 5300, emptyMap()))
        assertEquals(0, restoreComicOffset(comic, 5300, emptyMap()))
        assertEquals(5300, restoreComicOffset(comic, 5300, sizes))
        assertEquals(2650, restoreComicOffset(comic, 5300, sizes, 0.5f))
        assertEquals(5300, restoreComicOffset(text, 5300, sizes, 0.5f))
    }

    @Test
    fun comicSizeStore_treatsDamageAsMissing() {
        val dir = folder.newFolder()
        val store = ComicSizeStore(dir)
        assertNull(store.read(picture))
        store.keep(picture, ComicSize(800, 15000))
        val file = checkNotNull(dir.listFiles()).single()
        val bytes = file.readBytes()
        bytes[0] = 1
        file.writeBytes(bytes)
        assertNull(store.read(picture))
        file.writeBytes(bytes.copyOf(4))
        assertNull(store.read(picture))
    }

    @Test
    fun comicZoom_clampsScaleAndPanAtBothEdges() {
        val zoom = ComicZoom().move(4f, 25f, 0f, 100f)
        assertEquals(ComicZoom(3f, 50f), zoom)
        assertEquals(ComicZoom(3f, 0f), zoom.move(1f, 25f, 100f, 100f))
        val edge = zoom.move(1f, 25f, -500f, 100f)
        assertEquals(ComicZoom(3f, 200f), edge)
        assertEquals(ComicZoom(), zoom.move(0.1f, 25f, 0f, 100f))
    }

    @Test
    fun comicZoom_togglesAndKeepsContentUnderPivot() {
        val base = ComicZoom()
        val zoom = base.move(base.toggleFactor(), 25f, 0f, 100f)
        assertEquals(ComicZoom(2f, 25f), zoom)
        val reset = zoom.move(zoom.toggleFactor(), 25f, 0f, 100f)
        assertEquals(base, reset)
        assertEquals(210f, zoomedScrollOffset(100f, 30f, 20f, 2f), 0f)
    }

    @Test
    fun comicZoom_centersNarrowPagesAndPansBeyondViewport() {
        val width = 1000f
        val base = ComicZoom(widthFraction = 0.6f)
        val size = ComicSize(600, 900)
        assertEquals(-200f, base.viewportLeft(width), 0.001f)
        val h = size.heightAt(width * base.pageScale)
        assertEquals(900f, h, 0.001f)
        val zoom = base.move(2f, 450f, 0f, width)
        assertEquals(50f, zoom.viewportLeft(width), 0.001f)
        val right = zoom.move(1f, 450f, -500f, width)
        assertEquals(200f, right.viewportLeft(width), 0.001f)
        val fit = right.move(0.5f, 450f, 0f, width)
        assertEquals(-200f, fit.viewportLeft(width), 0.001f)
    }
}
