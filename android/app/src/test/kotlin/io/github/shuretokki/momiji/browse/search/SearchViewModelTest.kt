package io.github.shuretokki.momiji.browse.search

import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SiteFailed
import io.github.shuretokki.momiji.plugin.healthTestPlugin
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchViewModelTest {
    private val good = healthTestPlugin.copy(id = "good")
    private val empty = healthTestPlugin.copy(id = "empty")
    private val down = healthTestPlugin.copy(id = "down")

    @Test(timeout = 5000)
    fun search_splitsHitsFromMisses() = runBlocking {
        val novel = NovelLink("Novel", NovelPath("/novel"))
        val vm = SearchViewModel(
            " novel ",
            { listOf(down, empty, good) },
            { p, term ->
                assertEquals("novel", term)
                when (p.id) {
                    "good" -> listOf(novel, novel)
                    "down" -> throw SiteFailed("Down")
                    else -> emptyList()
                }
            },
            this
        )
        val s = vm.done()
        assertEquals(listOf(SearchHit(good, listOf(novel))), s.hits)
        val errs = s.misses.associate { it.plugin.id to it.error }
        assertTrue(errs["down"] is SiteFailed)
        assertNull(errs.getValue("empty"))
    }

    @Test(timeout = 5000)
    fun search_blankTermAsksNoSource() = runBlocking {
        val vm = SearchViewModel(
            "  ",
            { error("No source expected") },
            { _, _ -> error("No search expected") },
            this
        )
        assertEquals(SearchState(), vm.state.value)
    }

    @Test(timeout = 5000)
    fun edit_clearCancelsRunningSearch() = runBlocking {
        val start = CompletableDeferred<Unit>()
        val stop = CompletableDeferred<Unit>()
        val vm = SearchViewModel(
            "novel",
            { listOf(good) },
            { _, _ ->
                val _ = start.complete(Unit)
                try {
                    awaitCancellation()
                } finally {
                    val _ = stop.complete(Unit)
                }
            },
            this
        )
        start.await()
        assertEquals(1, vm.state.value.waiting)
        vm.edit("")
        stop.await()
        assertEquals(SearchState(), vm.state.value)
    }

    private suspend fun SearchViewModel.done() = state.first {
        it.waiting == 0 && it.hits.size + it.misses.size > 0
    }
}
