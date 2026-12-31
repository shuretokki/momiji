package io.github.shuretokki.momiji.navigation

import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.library.ShelfKind
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.routes.NovelPage
import io.github.shuretokki.momiji.routes.SourcePage
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class NovelMotionTest {
    private val source = SourceKey("https://example.test", "source")
    private val sourcePage = SourcePage(source, "Source")
    private val novel =
        NovelPage(source, NovelPath("/novel"), "Novel", null)

    @Test
    fun previewOnlyClosesEligibleTitles() {
        assertTrue(isCoverReturn(novel, Library))
        assertTrue(isCoverReturn(novel, sourcePage))
        assertFalse(isCoverReturn(novel, null))
        assertFalse(isCoverReturn(Search, novel))
    }

    @Test
    fun coverReturnKeepsItsOriginAcrossRepeatedUpdates() {
        val bar = BarMotion()
        bar.recordTopPage(Library, Home)
        bar.recordTopPage(novel, Library)
        assertFalse(bar.closingCover)
        bar.recordTopPage(Library, Home)
        assertTrue(bar.closingCover)
        bar.recordTopPage(Library, Home)
        assertTrue(bar.closingCover)
        bar.recordTopPage(Home, null)
        assertFalse(bar.closingCover)
    }

    @Test
    fun returnToUnrelatedPageDoesNotOverrideItsSlide() {
        val bar = BarMotion()
        val other = sourcePage.copy(source = source.copy(id = "other"))
        bar.recordTopPage(novel, other)
        bar.recordTopPage(other, Browse)
        assertFalse(bar.closingCover)
    }

    @Test
    fun returningFromReaderPreviewsShelfAgain() {
        val bar = BarMotion()
        val place = ReadingPlace(ChapterPath("/"), "", 1)
        bar.recordTopPage(ReadPage(novel, place), novel)
        bar.recordTopPage(novel, Library)
        assertSame(Library, bar.novelUnderlay)
        bar.recordTopPage(Library, Home)
        assertSame(Library, bar.novelUnderlay)
    }

    @Test
    fun isFadeMotion_opensNovelFromItsSourceList() {
        assertTrue(isFadeMotion(sourcePage, novel, pop = false))
    }

    @Test
    fun isFadeMotion_returnsToItsSourceList() {
        assertTrue(isFadeMotion(novel, sourcePage, pop = true))
    }

    @Test
    fun isFadeMotion_excludesAnotherSource() {
        val other = sourcePage.copy(source = source.copy(id = "other"))
        assertFalse(isFadeMotion(other, novel, pop = false))
        assertFalse(isFadeMotion(novel, other, pop = true))
    }

    @Test
    fun isFadeMotion_opensNovelFromSearch() {
        assertTrue(isFadeMotion(Search, novel, pop = false))
        assertTrue(isFadeMotion(novel, Search, pop = true))
    }

    @Test
    fun isFadeMotion_opensFromShelves() {
        val read =
            ReadPage(novel, ReadingPlace(ChapterPath("/ch"), "", 1))
        val shelves = listOf(Home, Library, ShelfPage(ShelfKind.All))
        for (shelf in shelves) {
            assertTrue(isFadeMotion(shelf, novel, pop = false))
            assertTrue(isFadeMotion(novel, shelf, pop = true))
            assertTrue(isFadeMotion(shelf, read, pop = false))
        }
        assertFalse(isFadeMotion(Library, shelves.last(), pop = false))
    }

    @Test
    fun isFadeMotion_excludesTabs() {
        assertFalse(isFadeMotion(Home, Browse, pop = false))
        assertFalse(isFadeMotion(Browse, Home, pop = true))
    }

    @Test
    fun isFadeMotion_opensAndClosesChapter() {
        val read =
            ReadPage(novel, ReadingPlace(ChapterPath("/ch"), "", 1))
        assertTrue(isFadeMotion(novel, read, pop = false))
        assertTrue(isFadeMotion(read, novel, pop = true))
        assertFalse(isFadeMotion(sourcePage, read, pop = false))
    }
}
