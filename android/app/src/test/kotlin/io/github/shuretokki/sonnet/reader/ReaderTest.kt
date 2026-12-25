package io.github.shuretokki.sonnet.reader

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import io.github.shuretokki.sonnet.appearance.Scheme
import io.github.shuretokki.sonnet.appearance.Style
import io.github.shuretokki.sonnet.design.sonnetColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderTest {
    @Test
    fun parsesBrokenHtml() {
        val blocks = parseChapterText(
            "<p hidden>skip<p onclick='bad()'>A &amp; B<br>line<br> " +
                "<br><a href='/x'><b><i>next</i></b></a>"
        )
        assertEquals(2, blocks.size)
        val first = (blocks.first() as ChapterBlock.Paragraph).text
        assertEquals(AnnotatedString("A & B\nline"), first)
        val tail = (blocks.last() as ChapterBlock.Paragraph).text
        assertEquals("next", tail.text)
        val span = tail.spanStyles.single().item
        assertEquals(FontWeight.Bold, span.fontWeight)
        assertEquals(FontStyle.Italic, span.fontStyle)
    }

    @Test
    fun parsesEmptyAndLargeChapters() {
        assertTrue(parseChapterText("").isEmpty())
        val count = 5000
        val html = "<p>Word</p>".repeat(count)
        assertEquals(count, parseChapterText(html).size)
    }

    @Test
    fun readerBackgroundsMeetWcagAa() {
        for (style in Style.entries) {
            for (dark in listOf(false, true)) {
                val app = sonnetColors(style, Scheme.Green, dark)
                for (background in ReaderBackground.entries) {
                    val colors = background.colors(app)
                    val a = colors.page.luminance() + 0.05f
                    val b = colors.textSoft.luminance() + 0.05f
                    val ratio = maxOf(a, b) / minOf(a, b)
                    assertTrue(
                        "$background $style $dark",
                        ratio >= 4.5f
                    )
                }
            }
        }
    }
}
