package io.github.shuretokki.momiji.plugin

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class SourceResultsTest {
    @Test
    fun decodeFromString_listedTitleKind() {
        val links = sourceResultJson.decodeFromString<List<NovelLink>>(
            """[{"name":"One","path":"/one","kind":"comic"},
                {"name":"Two","path":"/two"}]"""
        )
        assertEquals(TitleKind.Comic, links.first().kind)
        assertNull(links.last().kind)
    }

    @Test
    fun decodeFromString_optionalTitleKind() {
        for (kind in listOf("\"movie\"", "null")) {
            val meta = sourceResultJson.decodeFromString<PluginDetails>(
                """{"hasAccounts":true,"kind":$kind}"""
            )
            val tree = Json.parseToJsonElement(
                """{"name":"One","path":"/one","kind":$kind}"""
            )
            val novel: SourceNovel =
                sourceResultJson.decodeFromJsonElement(tree)
            assertEquals(true, meta.hasAccounts)
            assertNull(meta.kind)
            assertNull(novel.kind)
        }
        val meta = sourceResultJson.decodeFromString<PluginDetails>(
            """{"kind":"comic"}"""
        )
        val novel = sourceResultJson.decodeFromString<SourceNovel>(
            """{"name":"One","path":"/one","kind":"novel"}"""
        )
        assertEquals(TitleKind.Comic, meta.kind)
        assertEquals(TitleKind.Novel, novel.kind)
        assertEquals("""{"kind":"comic"}""", Json.encodeToString(meta))
    }

    @Test
    fun decodeFromString_looseNovelFields() {
        val novel = sourceResultJson.decodeFromString<SourceNovel>(
            """
            {"name":"Novel","path":"/novel","cover":null,"author":7,
             "totalPages":"2","unused":true,"chapters":[{"name":"One",
             "path":"/one","releaseTime":null,"chapterNumber":"1.5",
             "page":1}]}
            """.trimIndent()
        )
        assertNull(novel.cover)
        assertEquals("7", novel.author)
        assertEquals(2, novel.totalPages)
        val link = novel.chapters.single()
        assertEquals("1.5", link.chapterNumber.toString())
        assertEquals("1", link.page)
        assertNull(link.releaseTime)
    }

    @Test
    fun decodeFromString_chapterTypes() {
        val text = sourceResultJson.decodeFromString<ChapterContent>(
            """{"type":"text","html":"<p>Text</p>"}"""
        )
        val pics = sourceResultJson.decodeFromString<ChapterContent>(
            """{"type":"pictures","urls":["/page.png"]}"""
        )
        assertEquals(ChapterContent.Text("<p>Text</p>"), text)
        assertEquals(ChapterContent.Pictures(listOf("/page.png")), pics)
        val _ = assertThrows(SerializationException::class.java) {
            val _ = sourceResultJson.decodeFromString<ChapterContent>(
                """{"type":"text"}"""
            )
        }
    }
}
