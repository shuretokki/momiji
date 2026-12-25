package io.github.shuretokki.sonnet.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.design.loadState
import io.github.shuretokki.sonnet.design.screenScope
import io.github.shuretokki.sonnet.library.NovelKey
import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.novel.novelText
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.SourceKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MAX_SOURCES = 4
private const val MIXED_PER_SOURCE = 4
private const val MIXED_FROM_ONE_SOURCE = 8
private const val MIN_RAIL_NOVELS = 3
private const val MAX_RAIL_NOVELS = 15

/** Novel that a source offers, with that source. */
internal data class Offer(
    val plugin: InstalledPlugin,
    val link: NovelLink
) {
    val source get() = SourceKey(plugin.listUrl, plugin.id)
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

/** Load popular novels from installed sources, and new chapter counts. */
internal class HomeViewModel(
    plugins: Flow<List<InstalledPlugin>>,
    private val popular: suspend (InstalledPlugin) -> List<NovelLink>,
    private val checkNovels: suspend () -> Unit,
    scope: CoroutineScope = screenScope()
) : ViewModel(scope) {
    private val mutableOffers = MutableStateFlow(emptyList<Popular>())
    val offers = mutableOffers.asStateFlow()
    private var check: Job? = null

    init {
        val _ = viewModelScope.launch {
            plugins.map { it.take(MAX_SOURCES) }
                .distinctUntilChanged { a, b ->
                    a.map { it.id } == b.map { it.id }
                }.collectLatest { load(it) }
        }
    }

    fun refresh() {
        if (check?.isActive == true) return
        check = viewModelScope.launch { checkNovels() }
    }

    private suspend fun load(plugins: List<InstalledPlugin>) {
        mutableOffers.value = emptyList()
        for (p in plugins) {
            val load = loadState { popular(p) }
            val novels = (load as? LoadState.Ready)?.value.orEmpty()
                .distinctBy { it.path }
                .map { it.copy(name = it.name.novelText()) }
            mutableOffers.update { it + Popular(p, novels) }
        }
    }
}

/**
 * Pick novels that a person has not started or saved.
 *
 * @param offers Popular novels by source.
 * @param shelf Novels to leave out.
 * @return A mix that takes turns between sources, then what is left of
 *   each source. No novel appears twice. Novels without a cover appear
 *   only when no source has covers.
 */
internal fun suggest(
    offers: List<Popular>,
    shelf: NovelShelf
): Suggestions {
    val known = shelf.novels.mapTo(mutableSetOf()) { it.key }
    val open = offers.map { p ->
        p.novels.map { Offer(p.plugin, it) }.filter { it.key !in known }
    }.preferCovers()
    val share =
        if (open.size == 1) MIXED_FROM_ONE_SOURCE else MIXED_PER_SOURCE
    val mixed = (0 until share).flatMap { turn ->
        open.mapNotNull { it.getOrNull(turn) }
    }
    val rails = open.map { it.drop(share).take(MAX_RAIL_NOVELS) }
        .filter { it.size >= MIN_RAIL_NOVELS }
        .map { rail -> Popular(rail[0].plugin, rail.map { it.link }) }
    return Suggestions(mixed, rails)
}

private fun List<List<Offer>>.preferCovers(): List<List<Offer>> {
    val covered = map { row -> row.filter { it.link.hasCover } }
    return (if (covered.any { it.isNotEmpty() }) covered else this)
        .filter { it.isNotEmpty() }
}
