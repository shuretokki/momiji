package io.github.shuretokki.sonnet.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.design.loadState
import io.github.shuretokki.sonnet.design.screenScope
import io.github.shuretokki.sonnet.novel.cleanNovel
import io.github.shuretokki.sonnet.novel.novelText
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.PluginSource
import io.github.shuretokki.sonnet.plugin.SourceFilter
import io.github.shuretokki.sonnet.plugin.SourceGateway
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.SourceNovel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class SourceQuery(
    val latest: Boolean = false,
    val term: String = "",
    val filters: FilterChoices? = null
)

internal data class FilterChoices(
    val entries: Map<String, SourceFilter>
)

internal data class QuickLook(
    val link: NovelLink,
    val load: LoadState<SourceNovel> = LoadState.Loading
)

internal data class SourceState(
    val sourceName: String,
    val sourceKey: SourceKey,
    val query: SourceQuery = SourceQuery(),
    val novels: List<NovelLink> = emptyList(),
    val page: Int = 1,
    val ended: Boolean = false,
    val load: LoadState<Unit> = LoadState.Loading,
    val filters: FilterChoices? = null,
    val quickLook: QuickLook? = null
)

internal interface SourceActions {
    fun show(query: SourceQuery)

    fun loadMore()

    fun retry()

    fun openQuickLook(link: NovelLink)

    fun closeQuickLook()

    fun answerHosts(request: HostApprovalNeeded, allowed: Boolean)
}

internal class SourceViewModel(
    sourceName: String,
    private val gateway: SourceGateway,
    private val fetch: suspend (SourceQuery, Int) -> List<NovelLink> =
        { query, page -> gateway.use { it.links(query, page) } },
    scope: CoroutineScope = screenScope(),
    first: SourceQuery = SourceQuery()
) : ViewModel(scope),
    SourceActions {
    private val mutableState = MutableStateFlow(
        SourceState(sourceName, gateway.key)
    )
    val state = mutableState.asStateFlow()
    private var listing: Job? = null
    private var looking: Job? = null

    init {
        show(first)
        loadFilters()
    }

    override fun show(query: SourceQuery) {
        mutableState.update {
            SourceState(
                it.sourceName,
                it.sourceKey,
                query,
                filters = it.filters
            )
        }
        loadPage()
    }

    override fun loadMore() {
        val s = state.value
        if (s.ended || s.load !is LoadState.Ready) return
        mutableState.update {
            it.copy(page = it.page + 1, load = LoadState.Loading)
        }
        loadPage()
    }

    override fun retry() {
        mutableState.update { it.copy(load = LoadState.Loading) }
        loadPage()
    }

    override fun openQuickLook(link: NovelLink) {
        looking?.cancel()
        mutableState.update { it.copy(quickLook = QuickLook(link)) }
        looking = viewModelScope.launch {
            val load = loadState {
                gateway.use { it.novel(link.path) }.cleanNovel()
            }
            mutableState.update {
                it.copy(quickLook = QuickLook(link, load))
            }
        }
    }

    override fun closeQuickLook() {
        looking?.cancel()
        mutableState.update { it.copy(quickLook = null) }
    }

    override fun answerHosts(
        request: HostApprovalNeeded,
        allowed: Boolean
    ) {
        val _ = viewModelScope.launch {
            for (host in request.hosts) gateway.saveHost(host, allowed)
            if (state.value.load is LoadState.Failed) retry()
            state.value.quickLook?.let { openQuickLook(it.link) }
            if (state.value.filters == null) loadFilters()
        }
    }

    private fun loadFilters() {
        val _ = viewModelScope.launch {
            val load = loadState { gateway.use { it.filters() } }
            if (load is LoadState.Ready) {
                val choices = FilterChoices(load.value)
                mutableState.update { it.copy(filters = choices) }
            }
        }
    }

    private fun loadPage() {
        listing?.cancel()
        val s = state.value
        listing = viewModelScope.launch {
            val load = loadState { fetch(s.query, s.page) }
            mutableState.update { it.withPage(load) }
        }
    }
}

private fun SourceState.withPage(
    load: LoadState<List<NovelLink>>
): SourceState = when (load) {
    LoadState.Loading -> this

    is LoadState.Failed -> copy(load = load)

    is LoadState.Ready -> {
        val known = novels.map { it.path }.toSet()
        val fresh = load.value.distinctBy { it.path }
            .filterNot { it.path in known }
            .map { it.copy(name = it.name.novelText()) }
        copy(
            novels = novels + fresh,
            ended = fresh.isEmpty(),
            load = LoadState.Ready(Unit)
        )
    }
}

internal val SourceQuery.plainPopular get() =
    !latest && term.isBlank() && filters == null

internal suspend fun PluginSource.links(query: SourceQuery, page: Int) =
    if (query.term.isBlank()) {
        popular(page, query.latest, query.filters?.entries)
    } else {
        search(query.term.trim(), page)
    }
