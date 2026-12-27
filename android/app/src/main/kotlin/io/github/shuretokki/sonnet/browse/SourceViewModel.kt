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
import io.github.shuretokki.sonnet.source.LoadState
import io.github.shuretokki.sonnet.source.loadState
import io.github.shuretokki.sonnet.source.screenScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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

/**
 * Fetch a browse or search page from this source.
 *
 * A nonblank term takes precedence over browse order and filters.
 *
 * @param query Browse choices or a search term to trim.
 * @param page Page number, starting at one.
 * @return Links on that page, or an empty list when none are found.
 */
internal suspend fun PluginSource.links(query: SourceQuery, page: Int) =
    if (query.term.isBlank()) {
        popular(page, query.latest, query.filters?.entries)
    } else {
        search(query.term.trim(), page)
    }

private suspend fun PluginSource.options() =
    SourceOptions(FilterChoices(filters()), hasLatest)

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

internal interface SourceActions {
    /**
     * Load a changed query or reuse a previously loaded list.
     *
     * An unchanged query only retries a failed load.
     *
     * @param query Search or browse choices to show.
     */
    fun show(query: SourceQuery)

    /** Request another page if this list is ready and can continue. */
    fun loadMore()

    /** Reload this page and request source options if still absent. */
    fun retry()

    /**
     * Save a host decision and retry pending source work if needed.
     *
     * @param request Hosts waiting for a decision from this person.
     * @param allowed Whether requests to these hosts may proceed.
     */
    fun answerHosts(request: HostApprovalNeeded, allowed: Boolean)
}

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

    /**
     * Indicate whether to offer latest novels, or null while unknown.
     */
    val hasLatest: Boolean?
        get() = when {
            query.latest -> true
            options != null -> options.hasLatest
            load is LoadState.Failed -> false
            else -> null
        }

    /** Count filter choices that differ from their source defaults. */
    val filterCount: Int
        get() {
            val picked = query.filters?.entries.orEmpty()
            return picked.count { (id, filter) ->
                filter != filters?.entries?.get(id)
            }
        }
}

/**
 * Select what a source page lists.
 *
 * @property latest Whether to list latest novels when browsing.
 * @property term Search text, blank to use browse choices.
 * @property filters Chosen filters, or null to use source defaults.
 * @property author Writer whose novels to list, or empty for a page
 *     that a person can search.
 */
internal data class SourceQuery(
    val latest: Boolean = false,
    val term: String = "",
    val filters: FilterChoices? = null,
    val author: String = ""
)

internal val SourceQuery.plainPopular get() =
    this == SourceQuery()

/**
 * Describe browse controls available from a source.
 *
 * @property filters Default choices from this source's filter
 *     definitions.
 * @property hasLatest Whether this source can list its latest novels.
 */
internal data class SourceOptions(
    val filters: FilterChoices,
    val hasLatest: Boolean
)

internal data class FilterChoices(
    val entries: Map<String, SourceFilter>
)
