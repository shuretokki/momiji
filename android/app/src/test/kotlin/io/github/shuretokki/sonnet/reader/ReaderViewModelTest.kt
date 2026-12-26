package io.github.shuretokki.sonnet.reader

import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.library.ReadingPlace
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.plugin.SiteFailed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderViewModelTest {
    private val opened = mutableListOf<String>()
    private val broken = mutableSetOf<String>()
    private val pages = mapOf(
        1 to listOf(ChapterLink("One", "/1"), ChapterLink("Two", "/2")),
        2 to listOf(ChapterLink("Three", "/3"))
    )
    private val store = object : ReaderStore {
        var saved = ReaderSettings()
        var place: ReadingPlace? = null

        override suspend fun read() = saved

        override suspend fun edit(
            change: (ReaderSettings) -> ReaderSettings
        ) {
            saved = change(saved)
        }

        override suspend fun keep(place: ReadingPlace) {
            this.place = place
        }
    }

    @Test(timeout = 5000)
    fun move_continuesOnNextListPage() = runBlocking {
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
        assertFalse(last.canMove(1))
        vm.move(-1)
        assertEquals("Two", vm.ready("/2").title)
    }

    @Test(timeout = 5000)
    fun keepPlace_storesOpenChapterAndPosition() = runBlocking {
        val vm = reader("/2")
        val _ = vm.ready("/2")
        val chapter = ReadyChapter("/2", "Two", emptyList())
        vm.keepPlace(Spot(chapter, first = 9, item = 4), offsetPx = 20)
        while (store.place == null) yield()
        assertEquals(ReadingPlace("/2", "Two", 1, 4, 20), store.place)
    }

    @Test(timeout = 5000)
    fun extend_addsNextChapterOnceAndKeepsReadingPlace() = runBlocking {
        val vm = reader("/1")
        val _ = vm.ready("/1")
        vm.extend()
        vm.extend()
        val s = vm.state.first { it.later.isNotEmpty() }
        assertEquals("/1", s.path)
        val strip = checkNotNull(s.strip)
        assertEquals(listOf("/1", "/2"), strip.chapters.map { it.path })
        assertEquals("", s.ways.next)
        vm.keepPlace(strip.spot(3), offsetPx = 0)
        assertEquals("Two", vm.state.value.title)
        assertEquals("/1", vm.state.value.opened)
        assertEquals(listOf("/1", "/2"), opened)
    }

    @Test(timeout = 5000)
    fun open_switchesToBrowsedPage() = runBlocking {
        val vm = reader("/1")
        val _ = vm.ready("/1")
        vm.showListPage(2)
        val _ = vm.ready("/1")
        vm.open("/3")
        assertEquals(2, vm.ready("/3").openPage.page)
        vm.move(-1)
        assertEquals("Two", vm.ready("/2").title)
    }

    @Test(timeout = 5000)
    fun loadAhead_isUsedOnceForNextChapter() = runBlocking {
        val vm = reader("/1")
        val _ = vm.ready("/1")
        vm.loadAhead()
        vm.loadAhead()
        vm.move(1)
        val _ = vm.ready("/2")
        assertEquals(listOf("/1", "/2"), opened)
    }

    @Test(timeout = 5000)
    fun retry_reloadsBrokenChapter() = runBlocking {
        val _ = broken.add("/1")
        val vm = reader("/1")
        val _ = vm.state.first { it.blocks is LoadState.Failed }
        val _ = broken.remove("/1")
        vm.retry()
        assertTrue(vm.ready("/1").canMove(1))
    }

    @Test(timeout = 5000)
    fun edit_clampsShownSettings() = runBlocking {
        val vm = reader("/1")
        val _ = vm.state.first { it.settings != null }
        vm.edit { it.copy(textSizeSp = 99) }
        assertEquals(30, vm.state.value.settings?.textSizeSp)
    }

    @Test
    fun wordStarts_coverHalfOfEachWord() {
        assertEquals(listOf(0..1, 5..5), wordStarts("The, a"))
        assertEquals(emptyList<IntRange>(), wordStarts("12 - 3"))
    }

    private fun CoroutineScope.reader(path: String) = ReaderViewModel(
        ReaderState("Source", path, ChapterList(1)),
        fetchBlocks = {
            val _ = opened.add(it)
            if (it in broken) throw SiteFailed("Down")
            listOf(ChapterBlock.Separator)
        },
        fetchList = { ChapterList(it, 2, pages.getValue(it)) },
        saveHost = { _, _ -> },
        store,
        this
    )

    private suspend fun ReaderViewModel.ready(path: String) =
        state.first {
            it.path == path && it.blocks is LoadState.Ready &&
                it.listLoad is LoadState.Ready
        }
}
