package io.github.shuretokki.momiji.browse.search

import io.github.shuretokki.momiji.plugin.HostRules
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.PluginSite
import io.github.shuretokki.momiji.plugin.Revision
import io.github.shuretokki.momiji.plugin.TitleKind
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchRowsTest {
    private val comic = TitleKind.Comic

    @Test
    fun shouldShowEmptyKind_needsAFormatAndNoLibraryMatches() {
        assertFalse(shouldShowEmptyKind(null, true, null))
        assertFalse(shouldShowEmptyKind(comic, false, null))
        assertTrue(shouldShowEmptyKind(comic, true, null))
    }

    @Test
    fun shouldShowEmptyKind_waitsForSourcesAndChecksTheirMatches() {
        val remote = SearchState(term = "comic")
        assertTrue(shouldShowEmptyKind(comic, true, remote))
        assertFalse(
            shouldShowEmptyKind(comic, true, remote.copy(waiting = 1))
        )

        val site = PluginSite("https://example.test")
        val src = InstalledPlugin(
            "src",
            "Source",
            site,
            "English",
            "",
            "https://example.test/list",
            current = Revision("1.0", "hash"),
            hosts = HostRules(site)
        )
        val link = NovelLink("Comic", NovelPath("/comic"), kind = comic)
        val hit =
            remote.copy(hits = listOf(SearchHit(src, listOf(link))))
        assertFalse(shouldShowEmptyKind(comic, true, hit))
    }
}
