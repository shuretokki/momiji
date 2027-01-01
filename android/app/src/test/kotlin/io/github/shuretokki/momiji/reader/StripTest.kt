package io.github.shuretokki.momiji.reader

import androidx.compose.ui.text.AnnotatedString
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.SourcePicture
import io.github.shuretokki.momiji.reader.comic.comicEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StripTest {
    private val key = SourceKey("https://example.org/list", "comic")
    private val picture = SourcePicture(
        "https://example.org/page.png",
        key
    )
    private val page = ChapterBlock.Picture(picture, isComic = true)

    private fun words(count: Int) = ChapterBlock.Paragraph(
        AnnotatedString(List(count) { "word" }.joinToString(" "))
    )

    @Test
    fun loadAhead_reachesShortChaptersBeforeTheirEnding() {
        val expected = listOf(1, 1, 2, 3, 4, 4, 5)
        for ((size, index) in expected.withIndex()) {
            val pages = List(size) { page }
            val chapter = ReadyChapter(ChapterPath("/1"), "", pages)
            assertEquals(index, Strip(listOf(chapter)).loadAheadIndex())
        }
    }

    @Test
    fun loadAhead_countsOnlyFinalChapterContent() {
        val pages = List(100) { page }
        val text = List(11) { words(1) }
        val first = ReadyChapter(ChapterPath("/1"), "", pages)
        val next = ReadyChapter(ChapterPath("/2"), "", text)
        assertEquals(80, Strip(listOf(first)).loadAheadIndex())
        val strip = Strip(listOf(first, next))
        assertEquals(first.itemCount + 9, strip.loadAheadIndex())
    }

    @Test
    fun loadAhead_startsExactlyAtEightyPercent() {
        val text = List(10) { words(1) }
        val chapter = ReadyChapter(ChapterPath("/1"), "", text)
        val reachesLoadAhead = Strip(listOf(chapter)).loadAheadCheck()
        // row 0 holds a chapter title. block 8 of 10 sits at index 8.
        assertFalse(reachesLoadAhead(7))
        assertTrue(reachesLoadAhead(8))
        assertTrue(reachesLoadAhead(9))
    }

    @Test
    fun chapterName_splitsNumberFromName() {
        val cases = mapOf(
            "3. The Bitter Truth" to
                ChapterName("3", "The Bitter Truth"),
            "Chapter 1: Dawn" to ChapterName("1", "Dawn"),
            "Ch. 12.5 - Side" to ChapterName("12.5", "Side"),
            "Chapter 7" to ChapterName(null, "Chapter 7"),
            "Prologue" to ChapterName(null, "Prologue"),
            "100 days later" to ChapterName(null, "100 days later")
        )
        for ((title, want) in cases) {
            assertEquals(want, title.chapterName())
        }
    }

    @Test
    fun minutesLeft_shrinksWhileReading() {
        val chapter =
            ReadyChapter(
                ChapterPath("/1"),
                "One",
                listOf(words(460), words(230))
            )
        assertEquals(3, chapter.minutesLeft())
        assertEquals(1, chapter.minutesLeft(item = 2))
        assertEquals(1, chapter.minutesLeft(item = 3))
        val empty = ReadyChapter(ChapterPath("/2"), "Two", emptyList())
        assertNull(empty.minutesLeft())
    }

    @Test
    fun comicPageCount_countsOnePage() {
        val one = ReadyChapter(ChapterPath("/1"), "One", listOf(page))
        assertEquals(1, one.comicPageCount)
    }

    @Test
    fun comicPageCount_countsEveryPictureBlock() {
        val one = ReadyChapter(
            ChapterPath("/1"),
            "One",
            List(12) { page }
        )
        assertEquals(12, one.comicPageCount)
    }

    @Test
    fun comicPageCount_skipsTextAndInlinePictures() {
        val one = ReadyChapter(
            ChapterPath("/1"),
            "One",
            listOf(words(1), page, page.copy(isComic = false), page)
        )
        assertEquals(2, one.comicPageCount)
    }

    @Test
    fun comicPageCount_isUnknownWithoutComicPictures() {
        val one = ReadyChapter(ChapterPath("/1"), "One", emptyList())
        assertNull(one.comicPageCount)
        val mixed = listOf(words(1), page.copy(isComic = false))
        assertNull(one.copy(blocks = mixed).comicPageCount)
    }

    @Test
    fun spot_findsChapterAndItsOwnIndex() {
        val a = ReadyChapter(ChapterPath("/a"), "A", listOf(words(1)))
        val b = ReadyChapter(
            ChapterPath("/b"),
            "B",
            listOf(words(1), words(1))
        )
        val strip = Strip(listOf(a, b))
        assertEquals(Spot(a, 0, 2), strip.spot(2))
        assertEquals(Spot(b, 3, 0), strip.spot(3))
        assertEquals(Spot(b, 3, 4), strip.spot(7))
    }

    @Test
    fun progress_usesLengthOfEachChapter() {
        val a = ReadyChapter(ChapterPath("/a"), "A", listOf(words(1)))
        val b = ReadyChapter(
            ChapterPath("/b"),
            "B",
            List(3) { words(1) }
        )
        val strip = Strip(listOf(a, b))

        assertEquals(0.5f, strip.spot(1).progress, 0f)
        assertEquals(0.25f, strip.spot(a.itemCount + 1).progress, 0f)
    }

    @Test
    fun isComic_requiresAtLeastOneBlockAndOnlyComicPictures() {
        val path = ChapterPath("/1")
        val pic = ChapterBlock.Picture(picture, isComic = true)
        val comic = ReadyChapter(path, "One", listOf(pic))
        assertTrue(comic.isComic)
        assertFalse(comic.copy(blocks = emptyList()).isComic)
        assertFalse(comic.copy(blocks = listOf(words(1))).isComic)
        assertFalse(comic.copy(blocks = listOf(pic, words(1))).isComic)
        val inline = pic.copy(isComic = false)
        assertFalse(comic.copy(blocks = listOf(inline)).isComic)
        assertFalse(comic.copy(blocks = listOf(pic, inline)).isComic)
    }

    @Test
    fun comicEntries_preservesHeaderAndJoinSlots() {
        val pic = ChapterBlock.Picture(picture, isComic = true)
        val a = ReadyChapter(ChapterPath("/1"), "One", listOf(pic, pic))
        val b = ReadyChapter(ChapterPath("/2"), "Two", listOf(pic))
        val strip = Strip(listOf(a, b))
        val entries = strip.comicEntries()
        assertEquals(listOf(1, 2, 5), entries.map { it.listIndex })
        assertEquals(Spot(a, 0, 3), strip.spot(3))
        assertEquals(Spot(b, 4, 0), strip.spot(4))
        assertEquals(Spot(b, 4, 1), strip.spot(5))
        val title = strip.spot(4)
        assertEquals(0, restoreComicOffset(title, 38, emptyMap()))
        for ((idx, src) in entries) {
            assertEquals(src, strip.spot(idx).comicPicture)
        }
    }
}
