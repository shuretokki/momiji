package io.github.shuretokki.sonnet.novel

import io.github.shuretokki.sonnet.chapters.visibleChapters
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.plugin.ChapterPath
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded
import io.github.shuretokki.sonnet.plugin.NovelPath
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.SourceNovel
import io.github.shuretokki.sonnet.routes.NovelPage
import io.github.shuretokki.sonnet.sourceui.LoadState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class NovelViewModelTest {
    private val route = NovelPage(
        SourceKey("https://plugins.example/list", "source"),
        NovelPath("/novel"),
        "Preview",
        "https://example.org/cover"
    )
    private val initial = NovelState(route, "Source", website = null)

    @Test(timeout = 5000)
    fun selectPage_loadsOnlyWhenSelected() = runBlocking {
        val calls = mutableListOf<Int>()
        val first = ChapterLink(
            "Arrival",
            ChapterPath("/one"),
            chapterNumber = 1.0
        )
        val next = ChapterLink(
            "Flight",
            ChapterPath("/two"),
            chapterNumber = 2.0
        )
        val last = ChapterLink("Return", ChapterPath("/last"))
        val vm = NovelViewModel(
            initial,
            fetchNovel = {
                SourceNovel(
                    "Novel",
                    route.path,
                    totalPages = 2,
                    chapters = listOf(next, first, first)
                )
            },
            fetchPage = { page ->
                val _ = calls.add(page)
                listOf(last)
            },
            saveHost = { _, _ -> },
            scope = this
        )
        assertEquals(route.name, vm.state.value.title)
        assertEquals(route.cover, vm.state.value.cover)
        val ready = vm.state.first { it.load is LoadState.Ready }
        assertEquals(emptyList<Int>(), calls)
        assertEquals(first, ready.firstChapter)
        assertEquals(listOf(first, next), ready.chapters)
        assertEquals(
            listOf(next),
            ready.chapters.visibleChapters("2", true)
        )
        vm.selectPage(2)
        val page = vm.state.first { it.load is LoadState.Ready }
        assertEquals(listOf(2), calls)
        assertEquals(first, page.firstChapter)
        assertEquals(listOf(last), page.chapters)
    }

    @Test(timeout = 5000)
    fun answerHosts_savesEveryDecisionBeforeRetry() = runBlocking {
        val hosts = setOf("example.org", "example.net")
        val decisions = mutableMapOf<String, Boolean>()
        val vm = NovelViewModel(
            initial,
            fetchNovel = {
                if (decisions.isEmpty()) throw HostApprovalNeeded(hosts)
                assertEquals(hosts.associateWith { false }, decisions)
                SourceNovel("Novel", route.path)
            },
            fetchPage = { error("Unexpected page request") },
            saveHost = { host, allow -> decisions[host] = allow },
            scope = this
        )
        val _ = vm.state.first { it.load is LoadState.Failed }
        vm.answerHosts(allowed = false)
        val ready = vm.state.first { it.load is LoadState.Ready }
        assertEquals("Novel", ready.title)
    }
}
