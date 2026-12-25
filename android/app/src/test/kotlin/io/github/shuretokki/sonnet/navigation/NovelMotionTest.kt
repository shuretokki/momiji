package io.github.shuretokki.sonnet.navigation

import io.github.shuretokki.sonnet.plugin.SourceKey
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NovelMotionTest {
    private val source = SourceKey("https://example.test", "source")
    private val sourcePage = SourcePage(source, "Source")
    private val novel = NovelPage(source, "/novel", "Novel", null)

    @Test
    fun isNovelMotion_opensNovelFromItsSourceList() {
        assertTrue(isNovelMotion(sourcePage, novel, pop = false))
    }

    @Test
    fun isNovelMotion_returnsToItsSourceList() {
        assertTrue(isNovelMotion(novel, sourcePage, pop = true))
    }

    @Test
    fun isNovelMotion_excludesAnotherSource() {
        val other = sourcePage.copy(source = source.copy(id = "other"))
        assertFalse(isNovelMotion(other, novel, pop = false))
        assertFalse(isNovelMotion(novel, other, pop = true))
    }

    @Test
    fun isNovelMotion_excludesTabs() {
        assertFalse(isNovelMotion(Home, Browse, pop = false))
        assertFalse(isNovelMotion(Browse, Home, pop = true))
    }

    @Test
    fun isNovelMotion_excludesReader() {
        val read = ReadPage(source, novel.path, "/ch", listPage = 1)
        assertFalse(isNovelMotion(novel, read, pop = false))
        assertFalse(isNovelMotion(read, novel, pop = true))
    }
}
