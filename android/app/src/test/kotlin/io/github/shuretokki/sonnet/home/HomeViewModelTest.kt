package io.github.shuretokki.sonnet.home

import io.github.shuretokki.sonnet.library.NovelKey
import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.library.ReadingPlace
import io.github.shuretokki.sonnet.plugin.ChallengeNeeded
import io.github.shuretokki.sonnet.plugin.ChapterPath
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.NovelPath
import io.github.shuretokki.sonnet.plugin.SiteFailed
import io.github.shuretokki.sonnet.plugin.healthTestPlugin
import io.github.shuretokki.sonnet.plugin.source
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeViewModelTest {
    private val a = healthTestPlugin.copy(id = "a")
    private val b = healthTestPlugin.copy(id = "b")

    @Test
    fun suggest_takesTurnsAndNeverRepeats() {
        val offers =
            listOf(Popular(a, links("a", 9)), Popular(b, links("b", 5)))
        val s = suggest(offers, NovelShelf(), 0)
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
            suggest(offers, shelf, 0).mixed.map { it.link.name }
        )
    }

    @Test
    fun suggest_listsTitlesOfSourceWithoutCovers() {
        val bare = links("a", 9).map { it.copy(cover = null) }
        val offers =
            listOf(Popular(a, bare), Popular(b, links("b", 9)))
        val s = suggest(offers, NovelShelf(), 0)
        assertTrue(s.mixed.all { it.plugin.id == "b" })
        assertEquals(bare.take(5), s.rails.single().novels)
    }

    @Test
    fun suggest_startsWithSourceReadMost() {
        val offers =
            listOf(Popular(a, links("a", 3)), Popular(b, links("b", 3)))
        val s = suggest(offers, reader(b), 9)
        assertEquals("b0", s.mixed.first().link.name)
    }

    @Test
    fun homeSources_keepsReadOnesAndOneOther() {
        val all = List(7) { a.copy(id = "$it") }
        val first = homeSources(all, reader(all[5]), 8)
        assertEquals("5", first.first().id)
        assertEquals(4, first.size)
        val next = homeSources(all, reader(all[5]), 9)
        assertEquals(first.take(3), next.take(3))
        assertNotEquals(first.last(), next.last())
    }

    @Test
    fun suggest_showsOnePopularRowOncePersonReads() {
        val offers =
            listOf(Popular(a, links("a", 9)), Popular(b, links("b", 9)))
        assertEquals(2, suggest(offers, NovelShelf(), 8).rails.size)
        val first = suggest(offers, reader(a), 8).rails.single()
        val next = suggest(offers, reader(a), 9).rails.single()
        assertNotEquals(first.plugin.id, next.plugin.id)
    }

    @Test(timeout = 5000)
    fun refresh_asksSiteAgainAfterItsCheck() = runBlocking {
        var checked = false
        val vm = HomeViewModel(
            flowOf(listOf(a)),
            {
                if (!checked) {
                    val url = "https://example.org/".toHttpUrl()
                    throw ChallengeNeeded("Check", url) {}
                }
                links("a", 1)
            },
            {},
            this
        )
        val asked = vm.offers.first { it.needsCheck.isNotEmpty() }
        assertTrue(asked.missing.isEmpty())
        val _ = vm.refreshState.first { it == HomeRefreshState.Idle }
        checked = true
        vm.refresh()
        val done = vm.offers.first { it.popular.isNotEmpty() }
        assertTrue(done.needsCheck.isEmpty())
        coroutineContext.cancelChildren()
    }

    @Test
    fun newsCount_addsEveryKind() {
        val novel = reader(a).novels.single()
        val shelf = NovelShelf(
            listOf(novel.copy(saved = true, newCount = 3))
        )
        val state = HomeState(
            shelf,
            Suggestions(),
            0,
            null,
            Offers(needsCheck = listOf(a)),
            listOf(a, b)
        )
        assertEquals(4, state.newsCount)
    }

    @Test(timeout = 5000)
    fun retry_asksOnlyFailedSources() = runBlocking {
        val asked = mutableListOf<String>()
        val vm = HomeViewModel(
            flowOf(listOf(a, b)),
            {
                asked += it.id
                if (it.id == "a" &&
                    asked.count { id -> id == "a" } < 2
                ) {
                    throw SiteFailed("Down")
                }
                links(it.id, 1)
            },
            {},
            this
        )
        val failed = vm.offers.first { it.missing.isNotEmpty() }
        assertEquals(listOf("a"), failed.missing.map { it.id })
        vm.retry()
        val all = vm.offers.first { it.popular.size == 2 }
        assertTrue(all.missing.isEmpty())
        assertEquals(1, asked.count { it == "b" })
        coroutineContext.cancelChildren()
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
        val offers = vm.offers.first {
            it.waiting == 0 && it.popular.isNotEmpty()
        }
        assertEquals(listOf("b"), offers.popular.map { it.plugin.id })
        assertEquals(listOf("a"), offers.missing.map { it.id })
        coroutineContext.cancelChildren()
    }

    private fun links(name: String, count: Int) = List(count) {
        NovelLink("$name$it", NovelPath("/$name$it"), "/$it.jpg")
    }

    private fun reader(plugin: InstalledPlugin) = NovelShelf(
        listOf(
            NovelRecord(
                NovelKey(plugin.source, NovelPath("/kept")),
                "Kept",
                "S",
                place = ReadingPlace(ChapterPath("/c"), "", 1),
                readDays = listOf(7, 8)
            )
        )
    )
}
