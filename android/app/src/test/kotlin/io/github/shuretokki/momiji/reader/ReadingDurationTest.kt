package io.github.shuretokki.momiji.reader

import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.SourcePicture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadingDurationTest {
    private var now = 0L
    private val saved = mutableListOf<Long>()
    private val duration = ReadingDuration({ now }) { saved += it }
    private val surface = Any()
    private val chapter = ChapterPath("/1")

    @Test
    fun setVisibleChapter_countsEachResumedIntervalOnce() {
        duration.setVisibleChapter(surface, null)
        now = 50
        duration.setVisibleChapter(surface, chapter)
        now = 70
        duration.setVisibleChapter(surface, chapter)
        now = 120
        duration.setVisibleChapter(surface, null)
        now = 150
        duration.setVisibleChapter(surface, null)
        now = 250
        duration.setVisibleChapter(surface, chapter)
        now = 280
        duration.setVisibleChapter(surface, null)
        assertEquals(listOf(70L, 30L), saved)
    }

    @Test
    fun setVisibleChapter_splitsChapterAndSurfaceChanges() {
        duration.setVisibleChapter(surface, chapter)
        now = 80
        duration.setVisibleChapter(surface, ChapterPath("/2"))
        val next = Any()
        now = 110
        duration.setVisibleChapter(next, ChapterPath("/3"))
        now = 120
        duration.setVisibleChapter(surface, null)
        now = 160
        duration.setVisibleChapter(next, null)
        assertEquals(listOf(80L, 30L, 50L), saved)
    }

    @Test
    fun readableChapter_doesNotTimeDividers() {
        val body = listOf(ChapterBlock.Separator)
        val strip = Strip(listOf(ReadyChapter(chapter, "One", body)))
        val row = FIRST_CHAPTER_BLOCK_INDEX
        val path = strip.readableChapter(row) { true }
        assertNull(path)
        duration.setVisibleChapter(surface, path)
        now = 200
        duration.setVisibleChapter(surface, null)
        assertEquals(emptyList<Long>(), saved)
    }

    @Test
    fun readableChapter_skipsIllustrationPlaceholderAndRetry() {
        val key = SourceKey("https://example.test/list", "source")
        val pic = SourcePicture("https://example.test/image", key)
        val div = FIRST_CHAPTER_BLOCK_INDEX
        val row = div + 1
        val body = listOf(
            ChapterBlock.Separator,
            ChapterBlock.Picture(pic)
        )
        val strip = Strip(listOf(ReadyChapter(chapter, "One", body)))
        val pics = mutableMapOf<Int, Unit>()
        assertNull(strip.readableChapter(div, pics::containsKey))
        duration.setVisibleChapter(
            surface,
            strip.readableChapter(row, pics::containsKey)
        )
        now = 100
        pics[row] = Unit
        duration.setVisibleChapter(
            surface,
            strip.readableChapter(row, pics::containsKey)
        )
        now = 140
        pics.clear()
        assertNull(strip.readableChapter(div, pics::containsKey))
        duration.setVisibleChapter(
            surface,
            strip.readableChapter(row, pics::containsKey)
        )
        now = 200
        duration.setVisibleChapter(surface, null)
        assertEquals(listOf(40L), saved)
    }
}
