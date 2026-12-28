package io.github.shuretokki.momiji.home

import io.github.shuretokki.momiji.plugin.SiteFailed
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLoadingTest {
    @Test(timeout = 5000)
    fun load_reportsEarlyRowsAndFailures() = runBlocking {
        val fast = homePopular("fast")
        val slow = homePopular("slow")
        val failed = homePopular("failed").plugin
        val gate = CompletableDeferred<Unit>()
        val vm = HomeViewModel(
            flowOf(listOf(slow.plugin, fast.plugin, failed)),
            { p ->
                when (p) {
                    slow.plugin -> {
                        gate.await()
                        slow.novels
                    }

                    fast.plugin -> fast.novels

                    else -> throw SiteFailed("Down")
                }
            },
            {},
            this
        )
        val shown = vm.offers.first {
            it.popular.isNotEmpty() && it.missing.isNotEmpty()
        }
        assertEquals(listOf(fast), shown.popular)
        assertEquals(listOf(failed), shown.missing)
        assertTrue(shown.waiting > 0)
        val _ = gate.complete(Unit)
        val after = vm.offers.first { it.waiting == 0 }
        assertEquals(setOf(fast, slow), after.popular.toSet())
        coroutineContext.cancelChildren()
    }

    @Test(timeout = 5000)
    fun load_showsPopularRowsBeforeGenresAreReady() = runBlocking {
        val row = homePopular("site", count = 2)
        val gate = CompletableDeferred<Unit>()
        val began = CompletableDeferred<Unit>()
        val vm = HomeViewModel(
            flowOf(listOf(row.plugin)),
            { row.novels },
            {},
            this,
            HomeFeed(shelf = flowOf(homeHistory())) { key ->
                if (key.path == row.novels.last().path) {
                    val _ = began.complete(Unit)
                    gate.await()
                }
                listOf("Fantasy")
            }
        )
        began.await()
        val shown = vm.offers.value
        assertEquals(listOf(row), shown.popular)
        assertEquals(0, shown.waiting)
        assertTrue(shown.cache.genres.isEmpty())
        val _ = vm.refreshState.first { it == HomeRefreshState.Idle }
        val _ = gate.complete(Unit)
        val after = vm.offers.first { it.cache.genres.isNotEmpty() }
        assertEquals(2, after.cache.genres.size)
        coroutineContext.cancelChildren()
    }

    @Test(timeout = 5000)
    fun load_endsWaitingAfterCancellation() = runBlocking {
        val row = homePopular("site")
        val sites = MutableStateFlow(listOf(row.plugin))
        val started = CompletableDeferred<Unit>()
        val vm = HomeViewModel(
            sites,
            {
                val _ = started.complete(Unit)
                awaitCancellation()
            },
            {},
            this
        )
        started.await()
        assertTrue(vm.offers.value.waiting > 0)
        sites.value = emptyList()
        val after = vm.offers.first { it.waiting == 0 }
        assertTrue(after.missing.isEmpty())
        coroutineContext.cancelChildren()
    }
}
