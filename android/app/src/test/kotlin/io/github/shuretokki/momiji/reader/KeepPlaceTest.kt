package io.github.shuretokki.momiji.reader

import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.plugin.ChapterLink
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.source.LoadState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val PAGE_SIZE = 10

class KeepPlaceTest {
    private val kept = mutableListOf<ReadingPlace>()
    private var old: ReadingPlace? = null
    private var finished = emptySet<ChapterPath>()
    private val store = object : ReaderStore {
        override val settings: Flow<ReaderSettings> =
            flowOf(ReaderSettings())

        override suspend fun edit(
            change: (ReaderSettings) -> ReaderSettings
        ) = Unit

        override suspend fun progress() = ReaderProgress(old, finished)

        override suspend fun addDuration(elapsedMs: Long) = Unit

        override suspend fun keep(
            place: ReadingPlace,
            finished: Set<ChapterPath>,
            learned: TitleKind?
        ) {
            val _ = kept.add(place)
            this@KeepPlaceTest.finished += finished
        }
    }

    @Test(timeout = 5000)
    fun farChapter_keepsOldPlaceUntilFinished() = placeTest {
        old = at(6)
        val vm = reader(18)
        assertEquals(at(6), vm.ready(18).resume)
        vm.scroll(18)
        assertEquals(at(6), last())
        assertTrue(finished.isEmpty())
        vm.extend()
        val s = vm.state.first { it.later.isNotEmpty() }
        val strip = checkNotNull(s.strip)
        val spot = strip.spot(strip.chapters.first().itemCount)
        vm.keepPlace(spot, offsetPx = 0, finished = false)
        assertEquals("/19", last().path.text)
        assertEquals(setOf(ChapterPath("/18")), finished)
        assertEquals(finished, vm.state.value.finished)
        vm.keepPlace(spot, offsetPx = 0, finished = true)
        assertEquals("/19", last().path.text)
        assertEquals(setOf(at(18).path, at(19).path), finished)
        assertNull(vm.state.value.resume)
    }

    @Test(timeout = 5000)
    fun farChapter_staysTriedWhenSkippingOn() = placeTest {
        old = at(6)
        val vm = reader(18)
        val _ = vm.ready(18)
        vm.move(1)
        assertEquals(at(6), vm.ready(19).resume)
        vm.scroll(19)
        assertEquals(at(6), last())
        assertTrue(finished.isEmpty())
    }

    @Test(timeout = 5000)
    fun back_opensOldChapterWhereItStopped() = placeTest {
        old = at(6).copy(item = 1, offsetPx = 30)
        val vm = reader(18)
        val _ = vm.ready(18)
        vm.open(ChapterPath("/6"))
        val s = vm.ready(6)
        assertEquals(old, s.start)
        assertEquals(1, s.openPage.page)
        assertNull(s.resume)
        vm.scroll(6)
        assertEquals("/6", last().path.text)
    }

    @Test(timeout = 5000)
    fun nextChapter_movesPlaceAtOnce() = placeTest {
        old = at(6)
        val vm = reader(7)
        assertNull(vm.ready(7).resume)
        vm.scroll(7)
        assertEquals("/7", last().path.text)
    }

    @Test(timeout = 5000)
    fun nextChapter_countsAcrossListPages() = placeTest {
        old = at(10)
        assertNull(reader(11).ready(11).resume)
        old = at(11)
        assertNull(reader(10).ready(10).resume)
    }

    @Test(timeout = 5000)
    fun skippingFast_isNoFarJump() = placeTest {
        old = at(3)
        val vm = reader(3)
        val _ = vm.ready(3)
        repeat(4) {
            vm.move(1)
            val _ = vm.ready(4 + it)
        }
        assertNull(vm.state.value.resume)
        vm.scroll(7)
        assertEquals("/7", last().path.text)
        assertFalse(last().sample)
    }

    @Test(timeout = 5000)
    fun sampledChapter_givesWayToFirstChapter() = placeTest {
        val vm = reader(18)
        val _ = vm.ready(18)
        vm.scroll(18)
        assertTrue(last().sample)
        old = last()
        val again = reader(1)
        assertNull(again.ready(1).resume)
        again.scroll(1)
        assertEquals("/1", last().path.text)
        assertFalse(last().sample)
    }

    @Test(timeout = 5000)
    fun firstChapter_keepsRealProgress() = placeTest {
        old = at(16)
        val vm = reader(1)
        assertEquals(at(16), vm.ready(1).resume)
        vm.scroll(1)
        assertEquals(at(16), last())
    }

    @Test(timeout = 5000)
    fun droppedChapter_offersNoWayBack() = placeTest {
        old = ReadingPlace(ChapterPath("/gone"), "Gone", 1)
        val vm = reader(5)
        assertNull(vm.ready(5).resume)
        vm.scroll(5)
        assertEquals("/5", last().path.text)
    }

    @Test(timeout = 5000)
    fun closingChapter_cannotTakePlaceBack() = placeTest {
        old = at(6)
        val vm = reader(6)
        val _ = vm.ready(6)
        vm.open(ChapterPath("/9"))
        vm.scroll(6)
        assertEquals("/9", vm.state.value.path.text)
        assertTrue(kept.isEmpty())
    }

    private fun placeTest(body: suspend CoroutineScope.() -> Unit) =
        runBlocking {
            body()
            coroutineContext.cancelChildren()
        }

    private fun at(number: Int) = ReadingPlace(
        ChapterPath("/$number"),
        "Chapter $number",
        pageOf(number)
    )

    private fun pageOf(number: Int) = (number - 1) / PAGE_SIZE + 1

    private suspend fun last(): ReadingPlace {
        yield()
        return kept.last()
    }

    private fun CoroutineScope.reader(number: Int) = ReaderViewModel(
        ReaderState(
            "Source",
            ChapterPath("/$number"),
            ChapterList(pageOf(number))
        ),
        fetchBlocks = { listOf(ChapterBlock.Separator) },
        fetchList = { page ->
            val first = (page - 1) * PAGE_SIZE + 1
            val links = List(PAGE_SIZE) {
                val n = first + it
                ChapterLink("Chapter $n", ChapterPath("/$n"))
            }
            ChapterList(page, 2, links)
        },
        saveHost = { _, _ -> },
        store,
        this
    )

    private fun ReaderViewModel.scroll(
        number: Int,
        finished: Boolean = false
    ) {
        val path = ChapterPath("/$number")
        val chapter = ReadyChapter(path, "", emptyList())
        keepPlace(Spot(chapter, 0, 1), 0, finished)
    }

    private suspend fun ReaderViewModel.ready(number: Int) =
        state.first {
            it.path.text == "/$number" &&
                it.blocks is LoadState.Ready &&
                it.listLoad is LoadState.Ready && it.title.isNotEmpty()
        }
}
