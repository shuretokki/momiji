package io.github.shuretokki.momiji.reader

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import io.github.shuretokki.momiji.appearance.Appearance
import io.github.shuretokki.momiji.appearance.Style
import io.github.shuretokki.momiji.design.momijiColors
import io.github.shuretokki.momiji.plugin.ChapterContent
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.PluginSite
import io.github.shuretokki.momiji.plugin.SourceKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderTest {
    private val sourceKey = SourceKey("https://example.org/list", "src")
    private val path = ChapterPath("/chapter")
    private val site = PluginSite("https://example.org")

    @Test
    fun parsesBrokenHtml() {
        val blocks = ChapterContent.Text(
            "<p hidden>skip<p onclick='bad()'>A &amp; B<br>line<br> " +
                "<br><a href='/x'><b><i>next</i></b></a>"
        ).blocks(sourceKey, path, site)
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
        val empty = ChapterContent.Text("")
            .blocks(sourceKey, path, site)
        assertTrue(empty.isEmpty())
        val count = 5000
        val html = "<p>Word</p>".repeat(count)
        assertEquals(
            count,
            ChapterContent.Text(html).blocks(sourceKey, path, site).size
        )
    }

    @Test
    fun readerBackgroundsMeetWcagAa() {
        for (style in Style.entries) {
            for (dark in listOf(false, true)) {
                val app = momijiColors(Appearance(style = style), dark)
                for (background in ReaderBackground.entries) {
                    val colors = ReaderSettings(background).colors(app)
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
