package io.github.shuretokki.momiji.library

import io.github.shuretokki.momiji.plugin.ChapterLink
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.storage.StoreRecovery
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ChapterHistoryTest {
    @get:Rule
    val dir = TemporaryFolder()
    private val novel = NovelRecord(
        NovelKey(
            SourceKey("https://list.example", "a"),
            NovelPath("/novel")
        ),
        "Novel",
        "Source"
    )
    private val place = ReadingPlace(ChapterPath("/3"), "Three", 1)
    private val chapters = listOf(
        ChapterLink("One", ChapterPath("/1")),
        ChapterLink("Two", ChapterPath("/2")),
        ChapterLink("Three", ChapterPath("/3")),
        ChapterLink("Four", ChapterPath("/4"))
    )

    @Test
    fun read_unionsFinishedPaths() {
        val old = novel.read(place, 1, 1, paths("/1", "/2"))
        val next = old.read(place, 2, 1, paths("/2", "/4"))
        assertEquals(paths("/1", "/2", "/4"), next.finished)
    }

    @Test
    fun forgotten_clearsFinishedAndPreventsBackfill() {
        val old = novel.copy(place = place, finished = paths("/1"))
        val reset = old.forgotten()
        assertNull(reset.place)
        assertTrue(reset.finished.isEmpty())
        val next = reset.read(place, 1, 1)
        assertEquals(next, next.withLegacyFinished(chapters))
    }

    @Test
    fun withLegacyFinished_usesOnlyEarlierChaptersOnce() {
        val next =
            novel.copy(place = place).withLegacyFinished(chapters)
        assertEquals(paths("/1", "/2"), next.finished)
        val at = place.copy(path = ChapterPath("/4"))
        val moved = next.copy(place = at)
        assertEquals(moved, moved.withLegacyFinished(chapters))
    }

    @Test
    fun withLegacyFinished_keepsChaptersReadSince() {
        val at = place.copy(path = ChapterPath("/4"))
        val old = novel.copy(place = place).read(at, 1, 1, paths("/3"))
        assertEquals(
            paths("/1", "/2", "/3"),
            old.withLegacyFinished(chapters).finished
        )
    }

    @Test
    fun withLegacyFinished_marksNothingAfterAFirstChapter() {
        val at = place.copy(path = ChapterPath("/1"))
        val first = novel.copy(place = at)
            .withLegacyFinished(chapters)
        assertTrue(first.finished.isEmpty())
        val jumped = first.read(place, 1, 1)
        assertEquals(jumped, jumped.withLegacyFinished(chapters))
    }

    @Test
    fun withLegacyFinished_skipsIneligiblePlaces() {
        val places = listOf(
            place.copy(sample = true),
            place.copy(path = ChapterPath("/missing"))
        )
        for (at in places) {
            val old = novel.copy(place = at)
            assertEquals(old, old.withLegacyFinished(chapters))
        }
        val fresh = novel.read(place, 1, 1)
        assertEquals(fresh, fresh.withLegacyFinished(chapters))
    }

    @Test
    fun readFrom_decodesOldShelfWithoutFinished() = runBlocking {
        val json = """
            {"checkedAtMs":5000,"checks":"Future","novels":[{
                "key":{
                    "source":{
                        "listUrl":"https://list.example",
                        "id":"a"
                    },
                    "path":"/novel"
                },
                "name":"Novel",
                "sourceName":"Source",
                "place":{"path":"/3","name":"Three","listPage":1}
            }]}
        """.trimIndent()
        val shelf =
            NovelShelfSerializer.readFrom(json.byteInputStream())
        val old = shelf.novels.single()
        assertEquals(
            NovelShelfSerializer.defaultValue.checks,
            shelf.checks
        )
        assertEquals(0L, old.checkedAtMs)
        assertTrue(old.genres.isEmpty())
        assertEquals(false, old.completed)
        assertEquals(place, old.place)
        assertTrue(old.finished.isEmpty())
        assertEquals(
            paths("/1", "/2"),
            old.withLegacyFinished(chapters).finished
        )
    }

    @Test
    fun recover_preservesDamageAndUsesReadableBackup() = runBlocking {
        val file = dir.newFile("novels.json")
        val flags = mutableListOf<Boolean>()
        val recovery = StoreRecovery(file, NovelShelfSerializer) {
            val _ = flags.add(it)
        }
        val good = NovelShelf(checks = CheckRate.Off)
        file.writeText("""{"checks":"Off"}""")
        assertEquals(good, recovery.migrate(good))
        assertEquals(false, recovery.shouldMigrate(good))
        file.writeText("{")
        assertEquals(good, recovery.recover())
        recovery.cleanUp()
        file.resolveSibling("novels.json.good").writeText("{")
        assertEquals(NovelShelf(), recovery.recover())
        recovery.cleanUp()
        assertEquals(listOf(true, false), flags)
        val damaged = file.resolveSibling("novels.json.damaged")
        assertEquals("{", damaged.readText())
    }

    private fun paths(vararg raw: String) =
        raw.map(::ChapterPath).toSet()
}
