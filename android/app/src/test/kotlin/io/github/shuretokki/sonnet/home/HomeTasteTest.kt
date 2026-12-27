package io.github.shuretokki.sonnet.home

import io.github.shuretokki.sonnet.library.NovelKey
import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.library.ReadingPlace
import io.github.shuretokki.sonnet.plugin.ChapterPath
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.NovelPath
import io.github.shuretokki.sonnet.plugin.healthTestPlugin
import io.github.shuretokki.sonnet.plugin.source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeTasteTest {
    @Test
    fun genreWeights_sharesFadesAndScalesGenres() {
        val a = homeRead()
        val b = a.copy(
            genres = listOf(" fantasy "),
            readDays = listOf(7)
        )
        val c = a.copy(place = null, genres = listOf("Unstarted"))
        val weights = genreWeights(NovelShelf(listOf(a, b, c)), 7)
        assertEquals(setOf("fantasy", "mystery"), weights.keys)
        assertEquals(1.0, weights.getValue("fantasy"), 0.0)
        assertEquals(0.2, weights.getValue("mystery"), 0.0)
    }

    @Test
    fun suggest_spreadsUnfamiliarPicksAndLimitsSourceStreaks() {
        val rows = listOf("a", "b", "c").map { homePopular(it) }
        val tags = rows.flatMap { row ->
            row.novels.mapIndexed { i, link ->
                val genre = if (i >= 4) "Poetry" else "Fantasy"
                val key = Offer(row.plugin, link).key
                LearnedGenres(key, listOf(genre), 0)
            }
        }
        val cache = HomeCache(genres = tags)
        val shelf = homeHistory()
        val picks = suggest(rows, shelf, 0, cache).mixed
        assertEquals(12, picks.size)
        val slots = picks.indices.filter {
            picks[it].reason == PickReason.Different
        }
        assertEquals(listOf(4, 9), slots)
        val clump = picks.windowed(3).any { row ->
            row.map { it.source }.distinct().size == 1
        }
        assertFalse(clump)
        val other = suggest(rows.reversed(), shelf, 0, cache)
        assertEquals(picks, other.mixed)
    }

    @Test
    fun suggest_fillsPicksWhenOneSourceIsLeft() {
        val one = suggest(
            listOf(homePopular("a", 15)),
            homeHistory(),
            0
        )
        assertEquals(8, one.mixed.size)

        val uneven = listOf(homePopular("a", 15), homePopular("b", 1))
        assertEquals(8, suggest(uneven, homeHistory(), 0).mixed.size)
    }

    @Test
    fun rankPicks_usesTwoBestMatchesAndExplainsActualGenres() {
        val a = homePopular("a", 3)
        val b = homePopular("b", 3)
        val one = Offer(a.plugin, a.novels[0], popularRank = 1)
        val two = Offer(b.plugin, b.novels[2], popularRank = 3)
        val unknown = Offer(a.plugin, a.novels[1], popularRank = 2)
        val tags = listOf(
            LearnedGenres(one.key, listOf("Fantasy", "Poetry"), 0),
            LearnedGenres(two.key, listOf(" Fantasy ", "Mystery"), 0)
        )
        val rows = listOf(listOf(one, unknown), listOf(two))
        val cache = HomeCache(genres = tags)
        val weights = mapOf("fantasy" to 1.0, "mystery" to 0.5)
        val picks = rankPicks(rows, weights, cache, 3)
        val order = listOf(two.key, one.key, unknown.key)
        assertEquals(order, picks.map { it.key })
        assertEquals(PickReason.Read("Fantasy"), picks.first().reason)
        assertEquals(PickReason.Popular, picks.last().reason)
        val empty = suggest(listOf(a), NovelShelf(), 0, cache)
        assertTrue(empty.mixed.all { it.reason == PickReason.Popular })
    }

    @Test
    fun suggest_excludesHiddenPicksAndPopularRowsUntilUndo() {
        val a = homePopular("a", 15)
        val b = homePopular("b", 5)
        val rows = listOf(a, b)
        val first = homeHidden(a)
        val last = homeHidden(a, a.novels.lastIndex)
        val cache = HomeCache().hide(first).hide(last)
        val picks = suggest(rows, NovelShelf(), 0, cache)
        assertFalse(picks.mixed.any { it.key == first.key })
        assertFalse(a.novels.last() in picks.rails.single().novels)
        val back = suggest(rows, NovelShelf(), 0, cache.restore(first))
        assertTrue(back.mixed.any { it.key == first.key })
    }
}

internal fun homeHistory() = NovelShelf(listOf(homeRead()))

private fun homeRead() = NovelRecord(
    NovelKey(healthTestPlugin.source, NovelPath("/read")),
    "Read",
    "Site",
    place = ReadingPlace(ChapterPath("/chapter"), "Chapter", 1),
    genres = listOf(" Fantasy ", "FANTASY", "Mystery"),
    readDays = listOf(0)
)

internal fun homePopular(id: String, count: Int = 6) = Popular(
    healthTestPlugin.copy(id = id),
    List(count) { i ->
        NovelLink("Book $i", NovelPath("/book/$i"), "/pic")
    }
)

internal fun homeHidden(
    row: Popular,
    index: Int = 0,
    hiddenAtMs: Long = 0
): HiddenNovel {
    val link = row.novels[index]
    val key = Offer(row.plugin, link).key
    return HiddenNovel(key, link.name, row.plugin.name, hiddenAtMs)
}
