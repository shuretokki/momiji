package io.github.shuretokki.momiji.novel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shuretokki.momiji.content.FIRST_CHAPTER_PAGE
import io.github.shuretokki.momiji.content.cleanChapters
import io.github.shuretokki.momiji.content.cleanNovel
import io.github.shuretokki.momiji.content.novelText
import io.github.shuretokki.momiji.content.novelWebsite
import io.github.shuretokki.momiji.plugin.ChapterLink
import io.github.shuretokki.momiji.plugin.HostApprovalNeeded
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.PluginException
import io.github.shuretokki.momiji.plugin.SourceBroken
import io.github.shuretokki.momiji.plugin.SourceGateway
import io.github.shuretokki.momiji.plugin.SourceNovel
import io.github.shuretokki.momiji.routes.NovelPage
import io.github.shuretokki.momiji.source.LoadState
import io.github.shuretokki.momiji.source.screenScope
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class NovelViewModel(
    initial: NovelState,
    private val fetchNovel: suspend () -> SourceNovel,
    private val fetchPage: suspend (Int) -> List<ChapterLink>,
    private val saveHost: suspend (String, Boolean) -> Unit,
    private val compute: CoroutineDispatcher = Dispatchers.Default,
    scope: CoroutineScope = screenScope()
) : ViewModel(scope),
    NovelActions {
    private val mutableState = MutableStateFlow(initial)
    val state = mutableState.asStateFlow()
    private var request: Job? = null

    init {
        retry()
    }

    override fun retry() = requestPage(state.value.page)

    override fun selectPage(page: Int) {
        if (page != state.value.page) requestPage(page)
    }

    override fun answerHosts(allowed: Boolean) {
        val s = state.value
        val error = (s.load as? LoadState.Failed)?.error
        if (error is HostApprovalNeeded) {
            requestPage(s.page) {
                for (host in error.hosts) saveHost(host, allowed)
            }
        }
    }

    private fun requestPage(
        page: Int,
        beforeLoad: suspend () -> Unit = {}
    ) {
        val s = state.value
        if (page !in FIRST_CHAPTER_PAGE..s.totalPages) return
        request?.cancel()
        val pending = s.copy(
            page = page,
            chapters = emptyList(),
            load = LoadState.Loading
        )
        mutableState.value = pending
        request = viewModelScope.launch {
            val next = try {
                beforeLoad()
                loadPage(pending)
            } catch (e: PluginException) {
                pending.copy(load = LoadState.Failed(e))
            } catch (e: IOException) {
                pending.failed(e)
            } catch (e: NoSuchElementException) {
                pending.failed(e)
            }
            ensureActive()
            mutableState.value = next
        }
    }

    private suspend fun loadPage(s: NovelState): NovelState {
        val novel = s.novel ?: fetchNovel().let { raw ->
            withContext(compute) { raw.cleanNovel() }
        }
        val chapters = if (s.page == FIRST_CHAPTER_PAGE) {
            novel.chapters
        } else {
            val links = fetchPage(s.page)
            withContext(compute) { links.cleanChapters() }
        }
        return s.copy(
            novel = novel,
            chapters = chapters,
            load = LoadState.Ready(Unit)
        )
    }
}

private fun NovelState.failed(cause: Exception) = copy(
    load = LoadState.Failed(SourceBroken("Novel request failed", cause))
)

/**
 * Prepare a novel page and start loading its first chapter page.
 *
 * @param route Novel identity and details available before loading.
 * @param plugin Installed plugin for display details, or null to use
 *     its source ID and resolve only absolute website links.
 * @param gateway Source access for loading and saving host decisions.
 * @return View model that owns novel and chapter loading state.
 */
internal fun novelViewModel(
    route: NovelPage,
    plugin: InstalledPlugin?,
    gateway: SourceGateway
) = NovelViewModel(
    NovelState(
        route.copy(name = route.name.novelText()),
        (plugin?.name ?: route.source.id).novelText(),
        novelWebsite(plugin?.site, route.path)
    ),
    fetchNovel = { gateway.use { it.novel(route.path) } },
    fetchPage = { page ->
        gateway.use { it.chapters(route.path, page.toString()) }
    },
    saveHost = gateway::saveHost
)

internal interface NovelActions {
    /** Start loading this novel's selected chapter page again. */
    fun retry()

    /**
     * Load a different page and clear previously shown chapters.
     *
     * @param page One-based chapter page. Ignore values outside
     *     available pages, or a page already selected.
     */
    fun selectPage(page: Int)

    /**
     * Record a pending host decision and retry this chapter page.
     *
     * If no host approval is pending, do nothing.
     *
     * @param allowed Whether to grant each requested host access.
     */
    fun answerHosts(allowed: Boolean)
}
