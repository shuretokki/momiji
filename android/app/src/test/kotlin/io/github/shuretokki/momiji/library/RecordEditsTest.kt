package io.github.shuretokki.momiji.library

import androidx.datastore.core.DataStore
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.Notices
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.SourceNovel
import io.github.shuretokki.momiji.plugin.TitleKind
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart.UNDISPATCHED
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecordEditsTest {
    private val novel = NovelRecord(
        NovelKey(
            SourceKey("https://example.test", "a"),
            NovelPath("/n")
        ),
        "Novel",
        "Source",
        saved = true
    )

    @Test(timeout = 5000)
    fun editAloud_undoesRemoval() = runBlocking {
        val library = NovelLibrary(Memory(NovelShelf(listOf(novel))))
        val notices = Notices()
        library.editAloud(novel, notices) { it.copy(saved = false) }
        assertNull(library.shelf.first().find(novel.key))
        val notice = notices.all.first()
        assertEquals(R.string.removed_saved, notice.text)
        notice.action?.run()
        assertEquals(novel, library.shelf.first().find(novel.key))
    }

    @Test
    fun clearHistoryAloud_keepsReadersOpenedAtCommit() = runBlocking {
        val base = novel.copy(saved = false)
        val disk = Memory(NovelShelf())
        val lib = NovelLibrary(disk)
        val old = lib.openReading(base)
        val at = ReadingPlace(ChapterPath("/1"), "One", 1)
        old.keep(at, setOf(at.path), null)
        old.addDuration(100)
        val seed = lib.shelf.first().history.single()
        lateinit var fresh: NovelLibrary.ReadingSession
        disk.afterWrite = { fresh = lib.openReading(seed) }
        lib.clearHistoryAloud(Notices())
        disk.afterWrite = {}

        fresh.addDuration(150)
        old.addDuration(200)
        val got = lib.shelf.first().novels.single()
        val want = seed.forgotten().copy(readingDurationMs = 150)
        assertEquals(want, got)
        fresh.keep(at, emptySet(), null)
        assertEquals(at, lib.shelf.first().current?.place)
    }

    @Test(timeout = 5000)
    fun editAloud_saysSaved() = runBlocking {
        val library = NovelLibrary(Memory(NovelShelf()))
        val notices = Notices()
        library.editAloud(novel, notices) { it.copy(saved = true) }
        val notice = notices.all.first()
        assertEquals(R.string.added_saved, notice.text)
        assertNull(notice.action)
    }

    @Test(timeout = 5000)
    fun clearHistoryAloud_undoesClearing() = runBlocking {
        val read = novel.copy(
            saved = false,
            place = ReadingPlace(ChapterPath("/1"), "Chapter 1", 1),
            readingDurationMs = 100
        )
        val key = read.key.copy(path = NovelPath("/other"))
        val other = read.copy(key = key)
        val shelf = NovelShelf(listOf(read, other))
        val store = Memory(shelf)
        val library = NovelLibrary(store)
        val notices = Notices()
        library.clearHistoryAloud(notices)
        assertNull(library.shelf.first().find(read.key))
        store.broken = true
        notices.all.first().action?.run()
        val fail = notices.all.first()
        assertEquals(R.string.save_failed, fail.text)
        assertEquals(shelf.withoutHistory(), store.data.first())
        store.broken = false
        fail.action?.run()
        fail.action?.run()
        assertEquals(read, library.shelf.first().find(read.key))
        assertEquals(shelf, store.data.first())
        assertEquals(2, store.writes)
    }

    @Test(timeout = 5000)
    fun editAloud_reportsFailedWrite() = runBlocking {
        val store = Memory(NovelShelf(listOf(novel)), broken = true)
        val library = NovelLibrary(store)
        val notices = Notices()
        library.editAloud(novel, notices) { it.copy(saved = false) }
        assertEquals(R.string.save_failed, notices.all.first().text)
        assertEquals(novel, library.shelf.first().find(novel.key))
    }

    @Test(timeout = 5000)
    fun editAloud_undoKeepsNewReading() = runBlocking {
        val lib = NovelLibrary(Memory(NovelShelf(listOf(novel))))
        val msgs = Notices()
        lib.editAloud(novel, msgs) { it.copy(saved = false) }
        val newer = novel.copy(saved = false, pinned = true).read(
            ReadingPlace(ChapterPath("/2"), "Two", 1),
            1,
            1,
            setOf(ChapterPath("/1"))
        )
        lib.edit(newer) { newer }
        msgs.all.first().action?.run()
        val got = lib.shelf.first().current
        assertEquals(newer.copy(saved = true), got)
    }

    @Test(timeout = 5000)
    fun clearHistoryAloud_undoJoinsOldAndNewReading() = runBlocking {
        val one = ChapterPath("/1")
        val start = ReadingPlace(one, "One", 1)
        val old = novel.read(start, 1, 1, setOf(one))
            .copy(readingDurationMs = 100)
        val disk = Memory(NovelShelf(listOf(old)))
        val lib = NovelLibrary(disk)
        val msgs = Notices()
        lib.clearHistoryAloud(msgs)
        val at = ReadingPlace(ChapterPath("/9"), "Nine", 1)
        lib.edit(novel) { it.read(at, 2, 2, setOf(at.path)) }
        lib.openReading(novel).addDuration(200)
        val undo = checkNotNull(msgs.all.first().action).run
        disk.beforeWrite = { yield() }
        val first = launch { undo() }
        val next = launch { undo() }
        first.join()
        next.join()
        undo()
        val got = lib.shelf.first().novels.single()
        assertEquals(at, got.place)
        assertEquals(setOf(one, at.path), got.finished)
        assertEquals(listOf(1L, 2L), got.readDays)
        assertEquals(300L, got.readingDurationMs)
    }

    @Test(timeout = 5000)
    fun check_keepsPartialCountsAndSkipsOverlap() = runBlocking {
        val key = novel.key.copy(path = NovelPath("/other"))
        val other = novel.copy(key = key)
        val shelf = NovelShelf(listOf(novel, other))
        val store = Memory(shelf)
        val lib = NovelLibrary(store)
        val job = launch(start = UNDISPATCHED) {
            lib.check {
                if (it == novel.key) {
                    NovelDetails(2, emptyList(), false, TitleKind.Comic)
                } else {
                    awaitCancellation()
                }
            }
        }
        lib.check { error("Overlapping request") }
        job.cancelAndJoin()
        val saved = store.data.first()
        assertEquals(2, saved.find(novel.key)?.seenCount)
        assertEquals(TitleKind.Comic, saved.find(novel.key)?.saidKind)
        assertEquals(other, saved.find(other.key))
        lib.check {
            assertEquals(other.key, it)
            null
        }
        lib.check { error("A failed answer was checked again") }
        assertEquals(2, store.writes)
    }

    @Test
    fun read_savesKindWithReadingPlace() = runBlocking {
        val store = Memory(NovelShelf(listOf(novel)))
        val lib = NovelLibrary(store)
        val at = ReadingPlace(ChapterPath("/1"), "One", 1)
        lib.openReading(novel).keep(
            at,
            emptySet(),
            TitleKind.Comic
        )
        val saved = store.data.first().novels.single()
        assertEquals(at, saved.place)
        assertEquals(TitleKind.Comic, saved.kind)
        assertEquals(TitleKind.Comic, saved.learnedKind)
        assertEquals(1, store.writes)
    }

    @Test(timeout = 5000)
    fun clearHistoryAloud_rejectsStaleWrites() = runBlocking {
        val disk = Memory(NovelShelf())
        val lib = NovelLibrary(disk)
        val old = lib.openReading(novel.copy(saved = false))
        val at = ReadingPlace(ChapterPath("/1"), "One", 1)
        old.keep(at, setOf(at.path), null)
        old.addDuration(100)
        val stale = lib.shelf.first().novels.single()
        val commit = CompletableDeferred<Unit>()
        disk.beforeWrite = { commit.await() }
        val _ = launch(start = UNDISPATCHED) {
            lib.clearHistoryAloud(Notices())
        }
        val fresh = lib.openReading(stale)
        val load = async(start = UNDISPATCHED) { fresh.progress() }
        val waits = !load.isCompleted
        val write = launch(start = UNDISPATCHED) {
            old.addDuration(200)
            old.keep(at, emptySet(), null)
        }
        val _ = commit.complete(Unit)
        write.join()
        assertEquals(true, waits)
        assertNull(load.await())
        disk.beforeWrite = {}
        lib.editAloud(stale, Notices()) { it.copy(saved = true) }
        val saved = lib.shelf.first().novels.single()
        assertNull(saved.place)
        assertEquals(0L, saved.readingDurationMs)
        val next = at.copy(path = ChapterPath("/2"))
        fresh.keep(next, setOf(next.path), null)
        fresh.addDuration(300)
        old.addDuration(400)
        old.keep(at, emptySet(), null)
        val got = checkNotNull(fresh.progress())
        assertEquals(next, got.place)
        assertEquals(setOf(next.path), got.finished)
        assertEquals(300L, got.readingDurationMs)
        assertNull(old.progress())
    }

    @Test
    fun editAloud_forgetsDurationOnlyForAffectedTitle() = runBlocking {
        val key = novel.key.copy(path = NovelPath("/other"))
        val other = novel.copy(key = key)
        val lib = NovelLibrary(Memory(NovelShelf(listOf(other))))
        val read = lib.openReading(novel.copy(saved = false))
        val peer = lib.openReading(other)
        read.addDuration(100)
        val prior = lib.shelf.first()
        val past = ShelfKind.History.pick(prior, 0).single()
        assertEquals(novel.key, past.key)
        assertNull(prior.current)
        assertEquals(emptyList<NovelRecord>(), prior.reading(0))
        val msgs = Notices()
        lib.editAloud(past, msgs) { it.forgotten() }
        read.addDuration(200)
        peer.addDuration(300)
        val shelf = lib.shelf.first()
        assertNull(shelf.find(novel.key))
        assertEquals(300L, shelf.find(other.key)?.readingDurationMs)
        val msg = msgs.all.first()
        assertEquals(R.string.removed_history, msg.text)
        checkNotNull(msg.action).run()
        assertEquals(past, lib.shelf.first().find(novel.key))
    }

    @Test
    fun novelsJson_defaultsMissingDurationToZero() = runBlocking {
        val json = """
            {"novels":[{
              "key":{
                "source":{"listUrl":"https://example.test","id":"a"},
                "path":"/n"
              },
              "name":"Novel","sourceName":"Source","saved":true
            }]}
        """.trimIndent()
        val shelf =
            NovelShelfSerializer.readFrom(json.byteInputStream())
        assertEquals(novel, shelf.novels.single())
        assertEquals(0L, shelf.novels.single().readingDurationMs)
    }

    @Test
    fun addDuration_roundTripsAndSurvivesEdit() = runBlocking {
        val lib = NovelLibrary(Memory(NovelShelf(listOf(novel))))
        lib.openReading(novel).addDuration(180)
        lib.editAloud(novel, Notices()) { it.copy(pinned = true) }
        val buf = ByteArrayOutputStream()
        NovelShelfSerializer.writeTo(lib.shelf.first(), buf)
        val got = NovelShelfSerializer.readFrom(
            buf.toByteArray().inputStream()
        )
        assertEquals(
            novel.copy(pinned = true, readingDurationMs = 180),
            got.novels.single()
        )
    }

    @Test
    fun look_storesCleanDetailsForKeptPagedNovels() = runBlocking {
        val store = Memory(NovelShelf(listOf(novel)))
        val lib = NovelLibrary(store)
        val genres = (1..12).joinToString(",") { "Genre $it" }
        val info = SourceNovel(
            "Novel",
            novel.key.path,
            genres = " , Genre 1 , genre 1, $genres, Extra",
            status = "FiNiShEd",
            totalPages = 2,
            kind = TitleKind.Comic
        )
        val other = novel.copy(
            key = novel.key.copy(path = NovelPath("/other")),
            saved = false
        )
        lib.look(other, info)
        lib.look(novel, info)
        val saved = store.data.first().novels.single()
        val want = novel.copy(
            genres = genres.split(','),
            completed = true,
            saidKind = TitleKind.Comic
        )
        assertEquals(want, saved)
        lib.look(novel, info.copy(kind = null))
        assertEquals(want, store.data.first().novels.single())
        lib.look(novel, info.copy(kind = TitleKind.Novel))
        assertEquals(
            TitleKind.Novel,
            store.data.first().novels.single().saidKind
        )
        assertEquals(false, isCompletedStatus("not completed"))
    }

    @Test
    fun shelf_emitsInferredKindWithOrWithoutCoverColors() =
        runBlocking {
            val seed = novel.copy(cover = "https://site.example/cover")
            val comic = novel.copy(
                key = novel.key.copy(path = NovelPath("/comic")),
                learnedKind = TitleKind.Comic
            )
            val store = Memory(NovelShelf(listOf(seed, comic)))
            val color = SavedCoverColor(requireNotNull(seed.cover), 123)
            val colors = Memory(
                CoverColors(
                    listOf(
                        CoverColorEntry(seed.key, color)
                    )
                )
            )
            for (local in listOf(null, colors)) {
                val lib = NovelLibrary(store, colorStore = local)
                val row = lib.shelf.first().novels.first()
                assertEquals(TitleKind.Comic, row.sourceKind)
                assertEquals(TitleKind.Comic, row.kind)
                assertEquals(
                    color.takeIf { local != null },
                    row.coverColor
                )
            }
            assertEquals(seed, store.data.first().novels.first())
        }

    private class Memory<T>(first: T, var broken: Boolean = false) :
        DataStore<T> {
        private val held = MutableStateFlow(first)
        override val data: Flow<T> = held
        var writes = 0
        var beforeWrite: suspend () -> Unit = {}
        var afterWrite: () -> Unit = {}

        override suspend fun updateData(
            transform: suspend (T) -> T
        ): T {
            if (broken) throw IOException("Disk is full")
            beforeWrite()
            held.value = transform(held.value)
            writes++
            afterWrite()
            return held.value
        }
    }
}
