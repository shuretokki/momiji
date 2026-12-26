package io.github.shuretokki.sonnet.home

import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.SiteFailed
import io.github.shuretokki.sonnet.plugin.healthTestPlugin
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeViewModelTest {
    private val a = healthTestPlugin.copy(id = "a")
    private val b = healthTestPlugin.copy(id = "b")

    private fun links(name: String, count: Int) =
        List(count) { NovelLink("$name$it", "/$name$it") }

    @Test
    fun suggest_takesTurnsAndNeverRepeats() {
        val offers =
            listOf(Popular(a, links("a", 9)), Popular(b, links("b", 5)))
        val s = suggest(offers, NovelShelf())
        assertEquals(
            listOf("a0", "b0", "a1", "b1"),
            s.mixed.take(4).map { it.link.name }
        )
        val rail = s.rails.single()
        assertEquals("a", rail.plugin.id)
        assertTrue(
            rail.novels.none { n -> s.mixed.any { it.link == n } }
        )
    }

    @Test
    fun suggest_leavesOutKeptNovels() {
        val offers = listOf(Popular(a, links("a", 2)))
        val key = Offer(a, offers[0].novels[0]).key
        val shelf = NovelShelf(listOf(NovelRecord(key, "a0", "A")))
        assertEquals(
            listOf("a1"),
            suggest(offers, shelf).mixed.map { it.link.name }
        )
    }

    @Test
    fun suggest_prefersNovelsWithCovers() {
        val bare = links("a", 9)
        val covered = links("b", 9).map { it.copy(cover = "/c.jpg") }
        val s = suggest(
            listOf(Popular(a, bare), Popular(b, covered)),
            NovelShelf()
        )
        assertTrue(s.mixed.all { it.plugin.id == "b" })
        val alone = suggest(listOf(Popular(a, bare)), NovelShelf())
        assertEquals("a0", alone.mixed.first().link.name)
    }

    @Test(timeout = 5000)
    fun load_keepsGoingWhenOneSourceFails() = runBlocking {
        val vm = HomeViewModel(
            flowOf(listOf(a, b)),
            {
                if (it.id ==
                    "a"
                ) {
                    throw SiteFailed("Down")
                } else {
                    links("b", 1)
                }
            },
            {},
            this
        )
        val offers = vm.offers.first { it.size == 2 }
        assertEquals(listOf(0, 1), offers.map { it.novels.size })
        coroutineContext.cancelChildren()
    }
}
