package io.github.shuretokki.sonnet.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shuretokki.sonnet.content.novelText
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.PluginSource
import io.github.shuretokki.sonnet.plugin.SourceFilter
import io.github.shuretokki.sonnet.plugin.SourceGateway
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.sourceui.LoadState
import io.github.shuretokki.sonnet.sourceui.loadState
import io.github.shuretokki.sonnet.sourceui.screenScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What a source page lists.
 *
 * @property author Writer whose novels it lists, or empty for a page
 *   that a person can search.
 */
internal data class SourceQuery(
    val latest: Boolean = false,
    val term: String = "",
    val filters: FilterChoices? = null,
    val author: String = ""
)

internal data class FilterChoices(
    val entries: Map<String, SourceFilter>
)

/**
 * What a source page can offer.
 *
 * @property hasLatest Whether a source lists its latest novels.
 */
internal data class SourceOptions(
    val filters: FilterChoices,
    val hasLatest: Boolean
)

internal data class SourceState(
    val sourceName: String,
    val sourceKey: SourceKey,
    val query: SourceQuery = SourceQuery(),
    val novels: List<NovelLink> = emptyList(),
    val page: Int = 1,
    val ended: Boolean = false,
    val load: LoadState<Unit> = LoadState.Loading,
    val options: SourceOptions? = null
) {
    val filters get() = options?.filters
    val browsing get() = query.term.isBlank()
    val canFilter
        get() = browsing && !filters?.entries.isNullOrEmpty()

    /** Whether this source lists its latest novels, or null at first. */
    val hasLatest: Boolean?
        get() = when {
            query.latest -> true
            options != null -> options.hasLatest
            load is LoadState.Failed -> false
            else -> null
        }

    /** Filters that differ from what a source starts with. */
    val filterCount: Int
        get() {
            val picked = query.filters?.entries.orEmpty()
            return picked.count { (id, filter) ->
                filter != filters?.entries?.get(id)
            }
        }
}

internal interface SourceActions {
    fun show(query: SourceQuery)

    fun loadMore()

    fun retry()

    fun answerHosts(request: HostApprovalNeeded, allowed: Boolean)
}

internal class SourceViewModel(
    sourceName: String,
    private val gateway: SourceGateway,
    private val fetch: suspend (SourceQuery, Int) -> List<NovelLink> =
        { query, page -> gateway.use { it.links(query, page) } },
    private val ask: suspend () -> SourceOptions =
        { gateway.use { it.options() } },
    scope: CoroutineScope = screenScope(),
    first: SourceQuery = SourceQuery()
) : ViewModel(scope),
    SourceActions {
    private val mutableState = MutableStateFlow(
        SourceState(sourceName, gateway.key, first)
    )
    val state = mutableState.asStateFlow()
    private var listing: Job? = null
    private var left: SourceState? = null

    init {
        // options come first, because a plugin runs one call at a time
        loadOptions()
        loadPage()
    }

    override fun show(query: SourceQuery) {
        val old = state.value
        if (query == old.query) {
            if (old.load is LoadState.Failed) retry()
            return
        }
        listing?.cancel()
        val back = left?.takeIf { it.query == query }
        left = old.takeIf { it.load is LoadState.Ready }
        val fresh = SourceState(old.sourceName, old.sourceKey, query)
        mutableState.value =
            (back ?: fresh).copy(options = old.options)
        if (back == null) loadPage()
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
        if (state.value.options == null) loadOptions()
        loadPage()
    }

    override fun answerHosts(
        request: HostApprovalNeeded,
        allowed: Boolean
    ) {
        val _ = viewModelScope.launch {
            for (host in request.hosts) gateway.saveHost(host, allowed)
            if (state.value.load is LoadState.Failed) {
                retry()
            } else if (state.value.options == null) {
                loadOptions()
            }
        }
    }

    private fun loadOptions() {
        val _ = viewModelScope.launch {
            val load = loadState { ask() }
            if (load is LoadState.Ready) {
                mutableState.update { it.copy(options = load.value) }
            }
        }
    }

    private fun loadPage() {
        listing?.cancel()
        val s = state.value
        listing = viewModelScope.launch {
            val load = loadState { fetch(s.query, s.page) }
            // a late answer must not replace a newer list.
            ensureActive()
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
    this == SourceQuery()

private suspend fun PluginSource.options() =
    SourceOptions(FilterChoices(filters()), hasLatest)

internal suspend fun PluginSource.links(query: SourceQuery, page: Int) =
    if (query.term.isBlank()) {
        popular(page, query.latest, query.filters?.entries)
    } else {
        search(query.term.trim(), page)
    }
