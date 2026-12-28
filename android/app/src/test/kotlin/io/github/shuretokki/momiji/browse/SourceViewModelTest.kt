package io.github.shuretokki.momiji.browse

import io.github.shuretokki.momiji.plugin.HostApprovalNeeded
import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.PluginSource
import io.github.shuretokki.momiji.plugin.SiteFailed
import io.github.shuretokki.momiji.plugin.SourceFilter
import io.github.shuretokki.momiji.plugin.SourceGateway
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.source.LoadState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceViewModelTest {
    private val hosts = mutableListOf<Pair<String, Boolean>>()
    private val gateway = object : SourceGateway {
        override val key = SourceKey("https://example.org/list", "src")

        override suspend fun <T> use(
            block: suspend (PluginSource) -> T
        ): T = throw SiteFailed("No site in tests")

        override suspend fun saveHost(host: String, allowed: Boolean) {
            val _ = hosts.add(host to allowed)
        }
    }

    @Test(timeout = 5000)
    fun loadMore_stopsWhenPageRepeats() = runBlocking {
        val a = NovelLink("A", NovelPath("/a"))
        val b = NovelLink("B", NovelPath("/b"))
        val pages = listOf(listOf(a, a), listOf(a, b), listOf(b))
        val vm = SourceViewModel(
            "Source",
            gateway,
            { _, page -> pages[page - 1] },
            scope = this
        )
        assertEquals(listOf(a), vm.ready().novels)
        assertEquals(gateway.key, vm.state.value.sourceKey)
        vm.loadMore()
        assertEquals(listOf(a, b), vm.ready().novels)
        vm.loadMore()
        assertTrue(vm.ready().ended)
        vm.loadMore()
        assertEquals(3, vm.state.value.page)
    }

    @Test(timeout = 5000)
    fun loadMore_pausesAfterHiddenPages() = runBlocking {
        val comic = NovelLink(
            "Comic",
            NovelPath("/comic"),
            kind = TitleKind.Comic
        )
        val vm = SourceViewModel(
            "Source",
            gateway,
            { _, page ->
                if (page == 5) {
                    listOf(comic)
                } else {
                    listOf(
                        NovelLink("Title $page", NovelPath("/$page"))
                    )
                }
            },
            scope = this
        )
        repeat(3) { n ->
            val links = vm.ready().novels
            assertTrue(links.none { it.kind == comic.kind })
            assertTrue(mayLoadAhead(0, 0, comic.kind, n))
            vm.loadMore()
        }
        assertEquals(4, vm.ready().page)
        assertFalse(mayLoadAhead(0, 0, comic.kind, 3))
        vm.loadMore()
        assertEquals(comic, vm.ready().novels.last())
    }

    @Test(timeout = 5000)
    fun answerHosts_savesAnswerThenRetries() = runBlocking {
        val vm = SourceViewModel(
            "Source",
            gateway,
            { _, _ ->
                if (hosts.isEmpty()) {
                    throw HostApprovalNeeded(setOf("cdn.example"))
                }
                emptyList()
            },
            scope = this
        )
        val load = vm.state.first { it.load is LoadState.Failed }.load
        val error = (load as LoadState.Failed).error
        vm.answerHosts(error as HostApprovalNeeded, true)
        assertTrue(vm.ready().ended)
        assertEquals(listOf("cdn.example" to true), hosts)
    }

    @Test(timeout = 5000)
    fun show_ignoresLateAnswerOfOldOrder() = runBlocking {
        val slow = CompletableDeferred<Unit>()
        val vm = orders {
            if (!it.latest) withContext(NonCancellable) { slow.await() }
        }
        yield()
        vm.show(SourceQuery(latest = true))
        assertEquals(listOf("/latest"), vm.ready().paths())
        val _ = slow.complete(Unit)
        repeat(3) { yield() }
        assertEquals(listOf("/latest"), vm.ready().paths())
        assertTrue(vm.state.value.query.latest)
    }

    @Test(timeout = 5000)
    fun show_returnsToLastListWithoutAsking() = runBlocking {
        val vm = orders()
        val _ = vm.ready()
        vm.show(SourceQuery(latest = true))
        val _ = vm.ready()
        vm.show(SourceQuery())
        assertEquals(listOf("/popular"), vm.state.value.paths())
        assertEquals(listOf(false, true), asked.map { it.latest })
    }

    @Test(timeout = 5000)
    fun show_sameOrderAsksOnlyAfterFailure() = runBlocking {
        var broken = true
        val vm = orders { if (broken) throw SiteFailed("Down") }
        val _ = vm.state.first { it.load is LoadState.Failed }
        broken = false
        vm.show(SourceQuery())
        val _ = vm.ready()
        vm.show(SourceQuery())
        assertEquals(2, asked.size)
        assertTrue(vm.state.value.load is LoadState.Ready)
    }

    @Test(timeout = 5000)
    fun show_failedLatestLeavesPopularReady() = runBlocking {
        val vm = orders { if (it.latest) throw SiteFailed("Down") }
        val _ = vm.ready()
        vm.show(SourceQuery(latest = true))
        val _ = vm.state.first { it.load is LoadState.Failed }
        vm.show(SourceQuery())
        assertEquals(listOf("/popular"), vm.state.value.paths())
        assertEquals(2, asked.size)
    }

    @Test(timeout = 5000)
    fun show_newOrderKeepsFiltersAndStartsAtFirstPage() = runBlocking {
        val vm = orders()
        val _ = vm.state.first { it.options != null }
        val _ = vm.ready()
        vm.loadMore()
        val _ = vm.ready()
        val picked = FilterChoices(
            mapOf("name" to SourceFilter.Text("Name", "x"))
        )
        vm.show(vm.state.value.query.copy(filters = picked))
        vm.show(vm.state.value.query.copy(latest = true))
        val s = vm.ready()
        assertEquals(1, s.page)
        assertEquals(1, s.filterCount)
        assertEquals(SourceQuery(true, filters = picked), asked.last())
        assertFalse(checkNotNull(s.options).hasLatest)
    }

    @Test
    fun hasLatest_staysUnknownUntilOptionsLoad() {
        val s = SourceState("Source", gateway.key)
        assertNull(s.hasLatest)
        val none = SourceOptions(defaults, hasLatest = false)
        assertEquals(false, s.copy(options = none).hasLatest)
        val failed = LoadState.Failed(SiteFailed("Down"))
        assertEquals(false, s.copy(load = failed).hasLatest)
        assertEquals(
            true,
            s.copy(query = SourceQuery(latest = true)).hasLatest
        )
    }

    private val asked = mutableListOf<SourceQuery>()

    private fun CoroutineScope.orders(
        answer: suspend (SourceQuery) -> Unit = {}
    ) = SourceViewModel(
        "Source",
        gateway,
        { query, _ ->
            val _ = asked.add(query)
            answer(query)
            val name = if (query.latest) "latest" else "popular"
            listOf(NovelLink(name, NovelPath("/$name")))
        },
        { SourceOptions(defaults, hasLatest = false) },
        this
    )

    private val defaults =
        FilterChoices(mapOf("name" to SourceFilter.Text("Name", "")))

    private fun SourceState.paths() = novels.map { it.path.text }

    private suspend fun SourceViewModel.ready() =
        state.first { it.load is LoadState.Ready }
}
