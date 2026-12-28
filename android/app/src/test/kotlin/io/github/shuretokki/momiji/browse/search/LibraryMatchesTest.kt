package io.github.shuretokki.momiji.browse.search

import io.github.shuretokki.momiji.library.NovelKey
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryMatchesTest {
    private val source = SourceKey("https://example.test", "source")

    @Test
    fun matches_ignoresCaseAndOuterWhitespace() {
        val shelf = shelf("Blue Moon", "Red Sun", "Moonrise")
        assertEquals(
            listOf("Blue Moon", "Moonrise"),
            shelf.matches("  mOoN ").map { it.name }
        )
        assertTrue(shelf.matches("  ").isEmpty())
    }

    @Test
    fun matches_limitsResultsToFive() {
        val shelf = shelf(*Array(7) { "Moon $it" })
        assertEquals(shelf.novels.take(5), shelf.matches("Moon"))
    }

    private fun shelf(vararg names: String) = NovelShelf(
        names.mapIndexed { i, name ->
            val key = NovelKey(source, NovelPath("/$i"))
            NovelRecord(key, name, "Source")
        }
    )
}
