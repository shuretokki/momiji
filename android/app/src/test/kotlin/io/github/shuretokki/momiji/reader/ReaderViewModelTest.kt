package io.github.shuretokki.momiji.reader

import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.plugin.ChapterLink
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.SiteFailed
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.source.LoadState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderViewModelTest {
    private val opened = mutableListOf<String>()
    private val broken = mutableSetOf<String>()
    private var blocks: List<ChapterBlock> =
        listOf(ChapterBlock.Separator)
    private val pages = mapOf(
        1 to listOf(
            ChapterLink("One", ChapterPath("/1")),
            ChapterLink("Two", ChapterPath("/2"))
        ),
        2 to
            listOf(
                ChapterLink("Three", ChapterPath("/3")),
                ChapterLink("Four", ChapterPath("/4"))
            )
    )
    private val store = object : ReaderStore {
        override val settings = MutableStateFlow(ReaderSettings())
        var place: ReadingPlace? = null
        var visiblePosition: ReadingPlace? = null
        var finished = emptySet<ChapterPath>()

        override suspend fun edit(
            change: (ReaderSettings) -> ReaderSettings
        ) {
            settings.update(change)
        }

        override suspend fun progress() =
            ReaderProgress(place, finished)

        override suspend fun addDuration(elapsedMs: Long) = Unit

        override fun keepVisiblePosition(place: ReadingPlace) {
            visiblePosition = place
        }

        override suspend fun keep(
            place: ReadingPlace,
            finished: Set<ChapterPath>,
            learned: TitleKind?
        ) {
            yield()
            this.place = place
            this.finished += finished
        }
    }

    @Test(timeout = 5000)
    fun keepPlace_writesPendingPositionWhenReaderCloses() = readerTest {
        val vm = reader("/2")
        val part = checkNotNull(vm.ready("/2").strip).chapters.single()
        val spot = Spot(part, 0, FIRST_CHAPTER_BLOCK_INDEX)
        vm.keepPlace(spot, 20, finished = false)

        val jobs = checkNotNull(coroutineContext[Job]).children.toList()
        coroutineContext.cancelChildren()
        jobs.joinAll()

        assertEquals(spot.item, store.place?.item)
        assertEquals(20, store.place?.offsetPx)
    }

    @Test(timeout = 5000)
    fun resume_usesLatestChapterAndLongChapterPosition() = readerTest {
        val at = ReadingPlace(ChapterPath("/3"), "Three", 2, 450, 35)
        blocks = List(500) { ChapterBlock.Separator }
        store.place = at

        val vm = reader("/2", resumeFromShelf = true)
        val s = vm.ready("/3")

        assertEquals(listOf("/3"), opened)
        assertEquals(at, s.start)
        assertEquals(2, s.openPage.page)
    }

    @Test(timeout = 5000)
    fun keepPlace_reportsVisibleSampleForScreenRestore() = readerTest {
        val old = ReadingPlace(ChapterPath("/3"), "Three", 2, 1, 25)
        store.place = old
        val vm = reader("/1")
        val strip = checkNotNull(vm.ready("/1").strip)

        vm.keepPlace(strip.spot(1), 10, finished = false)
        yield()

        assertEquals(
            ReadingPlace(ChapterPath("/1"), "One", 1, 1, 10),
            store.visiblePosition
        )
        assertEquals(old, store.place)
    }

    @Test(timeout = 5000)
    fun move_continuesOnNextListPage() = readerTest {
        val vm = reader("/2")
        val _ = vm.ready("/2")
        vm.showListPage(2)
        assertEquals(2, vm.ready("/2").list.page)
        vm.move(-1)
        assertEquals("One", vm.ready("/1").title)
        vm.move(1)
        assertEquals("Two", vm.ready("/2").title)
        vm.move(1)
        val last = vm.ready("/3")
        assertEquals(2, last.list.page)
        assertTrue(last.canMove(1))
        vm.move(-1)
        assertEquals("Two", vm.ready("/2").title)
    }

    @Test(timeout = 5000)
    fun keepPlace_storesOpenChapterAndPosition() = readerTest {
        val vm = reader("/2")
        val _ = vm.ready("/2")
        assertTrue(vm.state.value.finished.isEmpty())
        assertTrue(store.place == null)
        val path = ChapterPath("/2")
        val chapter = ReadyChapter(path, "Two", emptyList())
        vm.keepPlace(Spot(chapter, 9, 4), 20, finished = false)
        while (store.place == null) yield()
        assertEquals(
            ReadingPlace(path, "Two", 1, 4, 20, sample = true),
            store.place
        )
        assertTrue(store.finished.isEmpty())
    }

    @Test(timeout = 5000)
    fun extend_addsNextChapterOnceAndKeepsReadingPlace() = readerTest {
        val one = ChapterPath("/1")
        val four = ChapterPath("/4")
        store.finished = setOf(four)
        val vm = reader("/1")
        assertEquals(setOf(four), vm.ready("/1").finished)
        vm.extend()
        vm.extend()
        val s = vm.state.first { it.later.isNotEmpty() }
        assertEquals(one, s.path)
        val strip = checkNotNull(s.strip)
        val paths = strip.chapters.map { it.path.text }
        assertEquals(listOf("/1", "/2"), paths)
        assertEquals("", s.ways.next)
        vm.keepPlace(strip.spot(3), offsetPx = 0, finished = false)
        assertEquals("Two", vm.state.value.title)
        assertEquals(one, vm.state.value.opened)
        assertEquals(listOf("/1", "/2"), opened)
        assertEquals(setOf(one, four), vm.state.value.finished)
    }

    @Test(timeout = 5000)
    fun open_switchesToBrowsedPage() = readerTest {
        val vm = reader("/1")
        val _ = vm.ready("/1")
        vm.showListPage(2)
        val _ = vm.ready("/1")
        vm.open(ChapterPath("/3"))
        assertEquals(2, vm.ready("/3").openPage.page)
        vm.move(-1)
        assertEquals("Two", vm.ready("/2").title)
    }

    @Test(timeout = 5000)
    fun loadAhead_isUsedOnceForNextChapter() = readerTest {
        val vm = reader("/1")
        val _ = vm.ready("/1")
        vm.loadAhead()
        vm.loadAhead()
        vm.move(1)
        val _ = vm.ready("/2")
        assertEquals(listOf("/1", "/2"), opened)
    }

    @Test(timeout = 5000)
    fun retry_reloadsBrokenChapter() = readerTest {
        val _ = broken.add("/1")
        val vm = reader("/1")
        val _ = vm.state.first { it.blocks is LoadState.Failed }
        val _ = broken.remove("/1")
        vm.retry()
        assertTrue(vm.ready("/1").canMove(1))
    }

    @Test(timeout = 5000)
    fun settings_followChangesFromAnotherPage() = readerTest {
        val vm = reader("/1")
        val _ = vm.state.first { it.settings != null }
        store.edit { it.copy(textSizeSp = 24) }
        val s = vm.state.first { it.settings?.textSizeSp == 24 }
        assertEquals("/1", s.path.text)
    }

    @Test
    fun clamped_keepsSettingsInRange() {
        val wild = ReaderSettings(
            textSizeSp = 99,
            paragraphSpacing = Float.NaN,
            letterSpacing = -3
        ).clamped()
        assertEquals(30, wild.textSizeSp)
        assertEquals(1f, wild.paragraphSpacing)
        assertEquals(0, wild.letterSpacing)
    }

    @Test
    fun wordStarts_coverHalfOfEachWord() {
        assertEquals(listOf(0..1, 5..5), wordStarts("The, a"))
        assertEquals(emptyList<IntRange>(), wordStarts("12 - 3"))
    }

    /** Run a test, then stop its reader from watching settings. */
    private fun readerTest(body: suspend CoroutineScope.() -> Unit) =
        runBlocking {
            body()
            coroutineContext.cancelChildren()
        }

    private fun CoroutineScope.reader(
        path: String,
        resumeFromShelf: Boolean = false
    ) = ReaderViewModel(
        ReaderState(
            "Source",
            ChapterPath(path),
            ChapterList(1),
            resumeFromShelf = resumeFromShelf
        ),
        fetchBlocks = {
            val _ = opened.add(it.text)
            if (it.text in broken) throw SiteFailed("Down")
            blocks
        },
        fetchList = { ChapterList(it, 2, pages.getValue(it)) },
        saveHost = { _, _ -> },
        store,
        scope = this
    )

    private suspend fun ReaderViewModel.ready(path: String) =
        state.first {
            it.path.text == path && it.blocks is LoadState.Ready &&
                it.listLoad is LoadState.Ready
        }
}
