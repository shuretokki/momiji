package io.github.shuretokki.sonnet.browse.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shuretokki.sonnet.content.novelText
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.PluginException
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
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

private const val SOURCES_AT_ONCE = 4

internal data class SearchHit(
    val plugin: InstalledPlugin,
    val novels: List<NovelLink>
)

/** Source without results. [error] is null when it found nothing. */
internal data class SearchMiss(
    val plugin: InstalledPlugin,
    val error: PluginException? = null
)

internal data class SearchState(
    val term: String = "",
    val hits: List<SearchHit> = emptyList(),
    val misses: List<SearchMiss> = emptyList(),
    val waiting: Int = 0
)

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

    fun edit(text: String) {
        val term = state.value.term
        if (term.isNotEmpty() && term != text.trim()) search("")
    }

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
