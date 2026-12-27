package io.github.shuretokki.sonnet.library

import io.github.shuretokki.sonnet.plugin.ChapterPath
import io.github.shuretokki.sonnet.plugin.NovelPath
import io.github.shuretokki.sonnet.plugin.SourceKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val TODAY = 20_000L

class NovelShelfTest {
    private val place = ReadingPlace(ChapterPath("/1"), "One", 1)

    @Test
    fun edit_dropsNovelThatNothingKeeps() {
        val saved = NovelShelf().edit(novel("a")) {
            it.copy(saved = true)
        }
        assertEquals(listOf("a"), saved.saved.paths())
        val none = saved.edit(novel("a")) { it.copy(saved = false) }
        assertTrue(none.novels.isEmpty())
    }

    @Test
    fun edit_keepsReadingPlaceWhenUnsaved() {
        val start = shelf(novel("a").copy(saved = true, place = place))
        val next = start.edit(novel("a")) { it.copy(saved = false) }
        assertEquals(place, next.current?.place)
    }

    @Test
    fun edit_keepsCoverWhenSourceSendsNone() {
        val start = shelf(novel("a").copy(saved = true, cover = "c"))
        val next = start.edit(novel("a").copy(name = "New")) { it }
        assertEquals(
            "New" to "c",
            next.novels.single().run {
                name to cover
            }
        )
    }

    @Test
    fun withoutHistory_keepsOnlySavedNovels() {
        val start = shelf(
            novel("a").copy(saved = true).read(place, 9, TODAY),
            novel("b").read(place, 9, TODAY)
        )
        val next = start.withoutHistory()
        assertEquals(listOf("a"), next.novels.paths())
        assertNull(next.current)
        assertEquals(0L, next.novels.single().readAtMs)
    }

    @Test
    fun reading_ranksPinsThenRecentAndFrequentUse() {
        val once = novel("once").read(place, 9, TODAY)
        val often =
            (TODAY - 4..TODAY - 1).fold(novel("often")) { n, d ->
                n.read(place, 5, d)
            }
        val pinned = novel("pin").read(place, 1, TODAY - 60)
            .copy(pinned = true)
        val all = shelf(once, often, pinned)
        assertEquals(
            listOf("pin", "often", "once"),
            all.reading(TODAY).paths()
        )
        assertEquals("once", all.current?.key?.path?.text)
    }

    @Test
    fun read_countsEachDayOnce() {
        val twice = novel("a").read(place, 1, TODAY)
            .read(place, 2, TODAY)
        assertEquals(listOf(TODAY), twice.readDays)
    }

    @Test
    fun counted_reportsChaptersAddedSinceLastLook() {
        val first = novel("a").copy(saved = true).counted(10)
        assertEquals(0, first.newCount)
        val later = first.counted(12).counted(13)
        assertEquals(3, later.newCount)
        assertEquals(listOf("a"), shelf(later).fresh.paths())
        assertEquals(0, later.looked(13).newCount)
        assertEquals(0, first.counted(8).newCount)
    }

    @Test
    fun current_isNullBeforeReading() {
        assertNull(shelf(novel("a").copy(saved = true)).current)
    }

    @Test
    fun due_usesReadingAgeAndCompletion() {
        val now = 30 * DAY_MS
        val new = novel("new").copy(saved = true)
        val unread = new.copy(checkedAtMs = now - DAY_MS)
        val recent = unread.copy(readAtMs = now - 14 * DAY_MS)
        val old = recent.copy(readAtMs = recent.readAtMs - 2)
        for ((rec, wait) in listOf(
            recent to requireNotNull(CheckRate.Hourly.intervalMs),
            unread to DAY_MS,
            old to DAY_MS,
            recent.copy(completed = true) to 7 * DAY_MS
        )) {
            val s = shelf(rec.copy(checkedAtMs = now - wait))
            assertTrue(s.due(now - 1).isEmpty())
            assertEquals(1, s.due(now).size)
            assertTrue(
                s.copy(checks = CheckRate.Off).due(now).isEmpty()
            )
        }
        assertEquals(listOf(new), shelf(new).due(now))
    }

    @Test
    fun due_takesTwentyMostRecentlyRead() {
        val all = (1..21).map {
            novel("$it").copy(saved = true, readAtMs = it.toLong())
        }
        assertEquals(
            all.drop(1).reversed(),
            NovelShelf(all).due(DAY_MS)
        )
    }

    private fun novel(path: String) = NovelRecord(
        NovelKey(
            SourceKey("https://list.example", "a"),
            NovelPath(path)
        ),
        path,
        "Source"
    )

    private fun List<NovelRecord>.paths() = map { it.key.path.text }

    private fun shelf(vararg novels: NovelRecord) =
        NovelShelf(novels.toList())
}
