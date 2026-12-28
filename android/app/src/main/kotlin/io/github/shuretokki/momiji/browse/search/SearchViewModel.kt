package io.github.shuretokki.momiji.browse.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shuretokki.momiji.content.novelText
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.PluginException
import io.github.shuretokki.momiji.source.LoadState
import io.github.shuretokki.momiji.source.loadState
import io.github.shuretokki.momiji.source.screenScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

private const val SOURCES_AT_ONCE = 4

internal class SearchViewModel(
    term: String,
    private val plugins: suspend () -> List<InstalledPlugin>,
    private val find: suspend (InstalledPlugin, String) ->
    List<NovelLink>,
    scope: CoroutineScope = screenScope()
) : ViewModel(scope) {
    private val mutableState = MutableStateFlow(SearchState())
    val state = mutableState.asStateFlow()
    private var job: Job? = null

    init {
        search(term)
    }

    /**
     * Clear source results when trimmed text differs from a submission.
     *
     * @param text Search field contents after an edit.
     */
    fun edit(text: String) {
        val term = state.value.term
        if (term.isNotEmpty() && term != text.trim()) search("")
    }

    /**
     * Replace source results and search installed plugins for new text.
     *
     * Cancels any prior search. Blank text only clears results.
     *
     * @param term Submitted query, trimmed before searching.
     */
    fun search(term: String) {
        val text = term.trim()
        job?.cancel()
        mutableState.value = SearchState(text)
        if (text.isEmpty()) return
        job = viewModelScope.launch {
            val all = plugins()
            ensureActive()
            mutableState.update { it.copy(waiting = all.size) }
            val slots = Semaphore(SOURCES_AT_ONCE)
            for (p in all) {
                val _ = launch {
                    val load = slots.withPermit {
                        loadState { find(p, text) }
                    }
                    ensureActive()
                    mutableState.update { it.withLoad(p, load) }
                }
            }
        }
    }
}

private fun SearchState.withLoad(
    plugin: InstalledPlugin,
    load: LoadState<List<NovelLink>>
): SearchState {
    val novels = (load as? LoadState.Ready)?.value.orEmpty()
        .distinctBy { it.path }
        .map { it.copy(name = it.name.novelText()) }
    val left = copy(waiting = waiting - 1)
    return if (novels.isEmpty()) {
        val err = (load as? LoadState.Failed)?.error
        left.copy(misses = misses + SearchMiss(plugin, err))
    } else {
        left.copy(hits = hits + SearchHit(plugin, novels))
    }
}

internal data class SearchState(
    val term: String = "",
    val hits: List<SearchHit> = emptyList(),
    val misses: List<SearchMiss> = emptyList(),
    val waiting: Int = 0
)

internal data class SearchHit(
    val plugin: InstalledPlugin,
    val novels: List<NovelLink>
)

/**
 * Represent a source that returned no matches or failed to search.
 *
 * @property plugin Source that responded without matches.
 * @property error Search failure, or null when a search found no
 *     novels.
 */
internal data class SearchMiss(
    val plugin: InstalledPlugin,
    val error: PluginException? = null
)
