package io.github.shuretokki.sonnet.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shuretokki.sonnet.content.novelText
import io.github.shuretokki.sonnet.library.NovelKey
import io.github.shuretokki.sonnet.plugin.ChallengeNeeded
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.source
import io.github.shuretokki.sonnet.sourceui.LoadState
import io.github.shuretokki.sonnet.sourceui.loadState
import io.github.shuretokki.sonnet.sourceui.screenScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Novel that a source offers, with that source. */
internal data class Offer(
    val plugin: InstalledPlugin,
    val link: NovelLink
) {
    val source get() = plugin.source
    val key get() = NovelKey(source, link.path)
}

/** Popular novels of one source. */
internal data class Popular(
    val plugin: InstalledPlugin,
    val novels: List<NovelLink>
)

internal data class Suggestions(
    val mixed: List<Offer> = emptyList(),
    val rails: List<Popular> = emptyList()
)

/**
 * What sources offered so far.
 *
 * @property missing Sources that failed. Their older novels stay.
 * @property waiting Number of sources that have not answered.
 */
internal data class Offers(
    val popular: List<Popular> = emptyList(),
    val missing: List<InstalledPlugin> = emptyList(),
    val waiting: Int = 0,
    val needsCheck: List<InstalledPlugin> = emptyList()
)

/** Load popular novels from chosen sources, and new chapter counts. */
internal class HomeViewModel(
    plugins: Flow<List<InstalledPlugin>>,
    private val popular: suspend (InstalledPlugin) -> List<NovelLink>,
    private val checkNovels: suspend () -> Unit,
    scope: CoroutineScope = screenScope()
) : ViewModel(scope) {
    private val mutableOffers = MutableStateFlow(Offers())
    val offers = mutableOffers.asStateFlow()
    private var check: Job? = null
    private var again: Job? = null

    init {
        val _ = viewModelScope.launch {
            plugins.distinctUntilChanged { a, b ->
                a.mapTo(mutableSetOf()) { it.source } ==
                    b.mapTo(mutableSetOf()) { it.source }
            }.collectLatest { load(it) }
        }
    }

    /** Look for new chapters, and ask checked sites again. */
    fun refresh() {
        if (check?.isActive != true) {
            check = viewModelScope.launch { checkNovels() }
        }
        if (offers.value.needsCheck.isNotEmpty()) {
            askAgain { it.needsCheck }
        }
    }

    /** Ask only those sources again that failed. */
    fun retry() = askAgain { it.missing }

    private fun askAgain(pick: (Offers) -> List<InstalledPlugin>) {
        if (again?.isActive == true) return
        again = viewModelScope.launch {
            // a request during a first load would reset its count.
            ask(pick(offers.first { it.waiting == 0 }))
        }
    }

    private suspend fun load(plugins: List<InstalledPlugin>) {
        again?.cancel()
        val keys = plugins.mapTo(mutableSetOf()) { it.source }
        mutableOffers.update { old ->
            Offers(
                old.popular.filter { it.plugin.source in keys },
                needsCheck = old.needsCheck.filter { it.source in keys }
            )
        }
        ask(plugins)
    }

    private suspend fun ask(plugins: List<InstalledPlugin>) =
        coroutineScope {
            mutableOffers.update {
                it.copy(
                    missing = it.missing - plugins.toSet(),
                    waiting = plugins.size
                )
            }
            for (p in plugins) {
                val _ = launch {
                    val load = loadState { popular(p) }
                    mutableOffers.update { it.withLoad(p, load) }
                }
            }
        }
}

private fun Offers.withLoad(
    plugin: InstalledPlugin,
    load: LoadState<List<NovelLink>>
): Offers {
    val left = copy(
        waiting = waiting - 1,
        needsCheck = needsCheck.filterNot { it.source == plugin.source }
    )
    if (load !is LoadState.Ready) {
        val err = (load as? LoadState.Failed)?.error
        return if (err is ChallengeNeeded) {
            left.copy(needsCheck = left.needsCheck + plugin)
        } else {
            left.copy(missing = missing + plugin)
        }
    }
    val novels = load.value.distinctBy { it.path }
        .map { it.copy(name = it.name.novelText()) }
    val rest = popular.filter { it.plugin.source != plugin.source }
    return left.copy(popular = rest + Popular(plugin, novels))
}
