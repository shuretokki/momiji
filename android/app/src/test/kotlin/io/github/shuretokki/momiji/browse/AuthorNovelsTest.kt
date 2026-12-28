package io.github.shuretokki.momiji.browse

import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceFilter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthorNovelsTest {
    private val asked = mutableListOf<Pair<String, Int>>()

    @Test
    fun authorNames_splitsJoinedNames() {
        assertEquals(
            listOf(
                "Mira Vale, \uBBF8\uB77C",
                "Mira Vale",
                "\uBBF8\uB77C"
            ),
            authorNames("Mira Vale, \uBBF8\uB77C ")
        )
        assertEquals(listOf("Mira Vale"), authorNames("Mira Vale"))
        assertTrue(authorNames(" ").isEmpty())
    }

    @Test
    fun askingFor_fillsOnlyAnAuthorTextFilter() {
        val title = SourceFilter.Text("Title", "")
        val author = SourceFilter.Text("Author name", "")
        val filters = mapOf("a" to title, "b" to author)
        assertEquals(
            mapOf("a" to title, "b" to author.copy(value = "Mira")),
            filters.askingFor("Mira")
        )
        assertNull(mapOf("a" to title).askingFor("Mira"))
        val switch = SourceFilter.Switch("Same author", false)
        assertNull(mapOf("a" to switch).askingFor("Mira"))
    }

    @Test(timeout = 5000)
    fun links_keepsANameThatFoundNovels() = runBlocking {
        val novels = AuthorNovels("Mira Vale, Other")
        val novel = NovelLink("A", NovelPath("/a"))
        val ask: suspend (String, Int) -> List<NovelLink> = { n, p ->
            val _ = asked.add(n to p)
            if (n == "Mira Vale" && p == 1) {
                listOf(novel)
            } else {
                emptyList()
            }
        }
        assertEquals(listOf(novel), novels.links(1, ask))
        assertTrue(novels.links(2, ask).isEmpty())
        assertEquals(
            listOf(
                "Mira Vale, Other" to 1,
                "Mira Vale" to 1,
                "Mira Vale" to 2
            ),
            asked
        )
    }
}
