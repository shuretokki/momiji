package io.github.shuretokki.sonnet.reader

import androidx.compose.ui.text.AnnotatedString
import io.github.shuretokki.sonnet.plugin.ChapterPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StripTest {
    private fun words(count: Int) = ChapterBlock.Paragraph(
        AnnotatedString(List(count) { "word" }.joinToString(" "))
    )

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
}
