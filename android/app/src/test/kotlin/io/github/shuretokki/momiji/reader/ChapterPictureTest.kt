package io.github.shuretokki.momiji.reader

import io.github.shuretokki.momiji.content.pictureAddress
import io.github.shuretokki.momiji.plugin.ChapterContent
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.PluginSite
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.SourcePicture
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Test

class ChapterPictureTest {
    @Test
    fun pictureAddress_usesLazyAttributesAndFirstSrcsetEntry() {
        val html = """
            <img data-src="a.png">
            <img data-lazy-src="b.png">
            <img data-original="c.png">
            <img srcset="d.png 1x, e.png 2x">
        """.trimIndent()
        assertEquals(
            listOf("a.png", "b.png", "c.png", "d.png"),
            Jsoup.parse(html).select("img").map { it.pictureAddress() }
        )
    }

    @Test
    fun pictureAddress_skipsPlaceholdersAndKeepsNormalSrc() {
        val html = """
            <img src="blank.gif" data-src="a.png">
            <img src="x.gif" width="1" height="1" data-src="b.png">
            <img src="data:image/gif;base64,AA==" data-src="c.png">
            <img src="d.png" data-src="ignored.png">
        """.trimIndent()
        assertEquals(
            listOf("a.png", "b.png", "c.png", "d.png"),
            Jsoup.parse(html).select("img").map { it.pictureAddress() }
        )
    }

    @Test
    fun chapterPictureAddress_resolvesRelativeAndKeepsAbsolute() {
        val site = PluginSite("https://example.org")
        val path = ChapterPath("/story/one")
        assertEquals(
            "${site.text}/story/a.png",
            chapterPictureAddress("a.png", path, site)
        )
        val blank = ChapterPath("about:blank")
        assertEquals(
            "${site.text}/a.png",
            chapterPictureAddress("a.png", blank, site)
        )
        val url = "https://example.net/a.png"
        assertEquals(url, chapterPictureAddress(url, path, site))
        val uri = "data:image/png;base64,AA=="
        assertEquals(uri, chapterPictureAddress(uri, path, site))
    }

    @Test
    fun blocks_carryPictureSourceAndAltText() {
        val site = PluginSite("https://example.org")
        val key = SourceKey("${site.text}/list", "source")
        val pic = SourcePicture("${site.text}/story/a.png", key)
        val text = ChapterContent.Text("<img src='a.png' alt='Map'>")
        val pages = ChapterContent.Pictures(listOf(pic.address))
        assertEquals(
            listOf(ChapterBlock.Picture(pic, "Map")),
            text.blocks(key, ChapterPath("/story/one"), site)
        )
        assertEquals(
            listOf(ChapterBlock.Picture(pic, isComic = true)),
            pages.blocks(key, ChapterPath("/story/one"), site)
        )
    }
}
