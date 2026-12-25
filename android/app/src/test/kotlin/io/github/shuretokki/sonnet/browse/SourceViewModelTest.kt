package io.github.shuretokki.sonnet.browse

import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.PluginSource
import io.github.shuretokki.sonnet.plugin.SiteFailed
import io.github.shuretokki.sonnet.plugin.SourceGateway
import io.github.shuretokki.sonnet.plugin.SourceKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
        val a = NovelLink("A", "/a")
        val b = NovelLink("B", "/b")
        val pages = listOf(listOf(a, a), listOf(a, b), listOf(b))
        val vm = SourceViewModel(
            "Source",
            gateway,
            { _, page -> pages[page - 1] },
            this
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
            this
        )
        val load = vm.state.first { it.load is LoadState.Failed }.load
        val error = (load as LoadState.Failed).error
        vm.answerHosts(error as HostApprovalNeeded, true)
        assertTrue(vm.ready().ended)
        assertEquals(listOf("cdn.example" to true), hosts)
    }

    private suspend fun SourceViewModel.ready() =
        state.first { it.load is LoadState.Ready }
}
