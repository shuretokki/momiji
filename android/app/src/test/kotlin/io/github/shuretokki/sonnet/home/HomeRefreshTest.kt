package io.github.shuretokki.sonnet.home

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class HomeRefreshTest {
    private val row = homePopular("site")

    @Test
    fun refreshResult_prefersChaptersThenFailures() {
        val found = refreshResult(3, 2)
        assertEquals(RefreshResult.Found, found.result)
        assertEquals(3, found.count)
        val fail = refreshResult(0, 2)
        assertEquals(RefreshResult.Failed, fail.result)
        assertEquals(2, fail.count)
        assertEquals(RefreshResult.UpToDate, refreshResult(0, 0).result)
    }

    @Test(timeout = 5000)
    fun refresh_ignoresSecondPullUntilChaptersFinish() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val asked = CompletableDeferred<Unit>()
        var lists = 0
        var scans = 0
        val vm = HomeViewModel(
            flowOf(listOf(row.plugin)),
            {
                lists++
                if (lists > 1) {
                    val _ = asked.complete(Unit)
                }
                row.novels
            },
            { if (++scans > 1) gate.await() },
            this
        )
        vm.awaitInitialLoad()
        vm.refresh()
        asked.await()
        assertEquals(
            HomeRefreshState.Checking(manual = true, sites = 1),
            vm.refreshState.value
        )
        vm.refresh()
        val _ = gate.complete(Unit)
        val _ = vm.refreshState.first {
            it is HomeRefreshState.Finished
        }
        assertEquals(2, lists)
        assertEquals(2, scans)
        coroutineContext.cancelChildren()
    }

    @Test(timeout = 5000)
    fun refresh_clearsResultWhenHomeCloses() = runBlocking {
        val vm = HomeViewModel(
            flowOf(listOf(row.plugin)),
            { row.novels },
            {},
            this
        )
        vm.onOpen()
        vm.awaitInitialLoad()
        vm.refresh()
        val _ = vm.refreshState.first {
            it is HomeRefreshState.Finished
        }
        vm.onClose()
        vm.onOpen()
        assertFalse(vm.refreshState.value is HomeRefreshState.Finished)
        coroutineContext.cancelChildren()
    }

    @Test(timeout = 5000)
    fun load_showsDelayedCheckingAndEndsWithoutResult() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val vm = HomeViewModel(
            flowOf(listOf(row.plugin)),
            {
                gate.await()
                row.novels
            },
            {},
            this
        )
        val _ = vm.offers.first { it.waiting == 1 }
        assertEquals(
            HomeRefreshState.Checking(false),
            vm.refreshState.value
        )
        val _ = vm.refreshState.first {
            it == HomeRefreshState.Checking(manual = false, sites = 1)
        }
        val _ = gate.complete(Unit)
        val state = vm.refreshState.first {
            it !is HomeRefreshState.Checking
        }
        assertEquals(HomeRefreshState.Idle, state)
        coroutineContext.cancelChildren()
    }

    private suspend fun HomeViewModel.awaitInitialLoad() {
        val _ = offers.first { it.popular.isNotEmpty() }
        val _ = refreshState.first { it == HomeRefreshState.Idle }
    }
}
