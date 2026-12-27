package io.github.shuretokki.sonnet.home

import io.github.shuretokki.sonnet.library.NovelKey
import io.github.shuretokki.sonnet.plugin.ChallengeNeeded
import io.github.shuretokki.sonnet.plugin.SiteFailed
import io.github.shuretokki.sonnet.plugin.source
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeFeedTest {
    @Test
    fun learnGenres_respectsRequestBudget() = runBlocking {
        val rows = List(6) { homePopular("site$it") }
        val blocked = rows.first().plugin
        val known = Offer(rows[1].plugin, rows[1].novels.first()).key
        val entry = LearnedGenres(known, emptyList(), 0)
        val cache = HomeCache(genres = listOf(entry))
        val offers = Offers(needsCheck = listOf(blocked), cache = cache)
        val asked = mutableListOf<NovelKey>()
        val active = mutableSetOf<String>()
        val feed = HomeFeed(shelf = flowOf(homeHistory())) { key ->
            assertTrue(active.add(key.source.id))
            asked += key
            yield()
            val _ = active.remove(key.source.id)
            if (key == known.copy(path = rows[1].novels[1].path)) {
                throw SiteFailed("Down")
            }
            listOf("Fantasy")
        }
        val tags = feed.learnGenres(offers, rows, 0)
        assertEquals(8, asked.size)
        assertEquals(8, asked.distinct().size)
        assertEquals(7, tags.size)
        val paths = asked.filter {
            it.source == known.source
        }.map { it.path.text }
        assertEquals(listOf("/book/1", "/book/2"), paths)
        assertTrue(asked.none { it.source == blocked.source })
        val tally = asked.groupingBy { it.source }.eachCount()
        assertTrue(tally.values.all { it <= 2 })
    }

    @Test
    fun learnGenres_stopsWithoutHistoryOrOnCheck() = runBlocking {
        val row = homePopular("site")
        var asked = 0
        val fetch: suspend (NovelKey) -> List<String> = {
            asked++
            val url = "https://example.org/".toHttpUrl()
            throw ChallengeNeeded("Check", url) {}
        }
        val rows = listOf(row)
        val empty = HomeFeed(fetchGenres = fetch)
            .learnGenres(Offers(), rows, 0)
        assertTrue(empty.isEmpty())
        assertEquals(0, asked)
        val feed = HomeFeed(
            shelf = flowOf(homeHistory()),
            fetchGenres = fetch
        )
        assertTrue(feed.learnGenres(Offers(), rows, 0).isEmpty())
        assertEquals(1, asked)
    }
}
