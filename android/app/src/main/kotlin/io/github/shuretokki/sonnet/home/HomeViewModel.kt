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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Novel that a source offers, with that source. */
internal data class Offer(
    val plugin: InstalledPlugin,
    val link: NovelLink,
    val popularRank: Int = 1,
    val reason: PickReason = PickReason.Popular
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
 * @property waiting Batch size, or zero when popular requests finish.
 */
internal data class Offers(
    val popular: List<Popular> = emptyList(),
    val missing: List<InstalledPlugin> = emptyList(),
    val waiting: Int = 0,
    val needsCheck: List<InstalledPlugin> = emptyList(),
    val cache: HomeCache = HomeCache()
)

/** Load popular novels from chosen sources, and new chapter counts. */
internal class HomeViewModel(
    plugins: Flow<List<InstalledPlugin>>,
    private val popular: suspend (InstalledPlugin) -> List<NovelLink>,
    private val checkNovels: suspend () -> Unit,
    scope: CoroutineScope = screenScope(),
    private val feed: HomeFeed = HomeFeed()
) : ViewModel(scope) {
    private val mutableOffers = MutableStateFlow(Offers())
    val offers = mutableOffers.asStateFlow()
    private var check: Job? = null
    private var again: Job? = null
    private val ready = CompletableDeferred<Unit>()
    private val requests = Mutex()
    private var selected = emptyList<InstalledPlugin>()
    private var shown = false

    init {
        val _ = viewModelScope.launch {
            val cache = feed.cacheState
            mutableOffers.value = Offers(cache = cache.first())
            val _ = launch {
                cache.map { it.hidden }.distinctUntilChanged()
                    .collect { rows ->
                        mutableOffers.update {
                            val next = it.cache.copy(hidden = rows)
                            it.copy(cache = next)
                        }
                    }
            }
            plugins.distinctUntilChanged { a, b ->
                a.mapTo(mutableSetOf()) { it.source } ==
                    b.mapTo(mutableSetOf()) { it.source }
            }.collectLatest { rows ->
                requests.withLock { load(rows) }
            }
        }
    }

    /** Reuse stored lists when returning to Home within six hours. */
    fun onOpen() {
        checkChapters()
        if (shown) {
            askAgain { old ->
                val now = feed.now()
                val fresh = old.cache.popular.filter { it.isFresh(now) }
                    .mapTo(mutableSetOf()) { it.source }
                selected.filterNot { it.source in fresh }
            }
        }
        shown = true
    }

    /** Ask selected sites again, and look for new chapters. */
    fun refresh() {
        checkChapters()
        askAgain { selected }
    }

    private fun checkChapters() {
        if (check?.isActive != true) {
            check = viewModelScope.launch { checkNovels() }
        }
    }

    /** Ask only those sources again that failed. */
    fun retry() = askAgain { it.missing }

    private fun askAgain(pick: (Offers) -> List<InstalledPlugin>) {
        if (again?.isActive == true) return
        again = viewModelScope.launch {
            ready.await()
            requests.withLock { ask(pick(offers.value)) }
        }
    }

    private suspend fun load(plugins: List<InstalledPlugin>) {
        selected = plugins
        val now = feed.now()
        val cached = offers.value.cache.popular.associateBy {
            it.source
        }
        mutableOffers.update { old ->
            old.copy(
                popular = plugins.mapNotNull { p ->
                    cached[p.source]?.let { Popular(p, it.novels) }
                },
                missing = old.missing.filter { it in plugins },
                needsCheck = old.needsCheck.filter { it in plugins },
                cache = old.cache.keepGenres(now, emptyList())
            )
        }
        val _ = ready.complete(Unit)
        ask(plugins.filter { cached[it.source]?.isFresh(now) != true })
    }

    private suspend fun ask(plugins: List<InstalledPlugin>) {
        val now = feed.now()
        if (plugins.isEmpty()) {
            mutableOffers.update {
                it.copy(cache = it.cache.keepGenres(now, emptyList()))
            }
            return
        }
        mutableOffers.update { it.copy(waiting = plugins.size) }
        try {
            val rows = fetchPopular(plugins)
            publishPopular(rows, now)
            val tags = feed.learnGenres(offers.value, rows, now)
            if (tags.isNotEmpty()) {
                mutableOffers.update {
                    it.copy(cache = it.cache.keepGenres(now, tags))
                }
                feed.saveCacheIfAvailable { it.keepGenres(now, tags) }
            }
        } finally {
            mutableOffers.update { it.copy(waiting = 0) }
        }
    }

    private suspend fun publishPopular(rows: List<Popular>, now: Long) {
        val bySrc = rows.associateBy { it.plugin.source }
        val batch = rows.map {
            CachedPopular(it.plugin.source, it.novels, now)
        }
        val edit: (HomeCache) -> HomeCache = {
            it.keepPopular(batch).keepGenres(now, emptyList())
        }
        mutableOffers.update { old ->
            val shown = old.popular.map { row ->
                bySrc[row.plugin.source] ?: row
            }
            old.copy(
                popular = shown,
                cache = edit(old.cache),
                waiting = 0
            )
        }
        feed.saveCacheIfAvailable(edit)
    }

    private suspend fun fetchPopular(plugins: List<InstalledPlugin>) =
        coroutineScope {
            plugins.map { p ->
                async {
                    val load = loadState { popular(p) }
                    val row = (load as? LoadState.Ready)?.let { reply ->
                        val links = reply.value.distinctBy { it.path }
                            .map { it.copy(name = it.name.novelText()) }
                        Popular(p, links)
                    }
                    mutableOffers.update { it.withReply(p, load, row) }
                    row
                }
            }.awaitAll().filterNotNull()
        }
}

private fun Offers.withReply(
    plugin: InstalledPlugin,
    load: LoadState<List<NovelLink>>,
    row: Popular?
): Offers {
    val left = copy(
        missing = missing.filterNot { it.source == plugin.source },
        needsCheck = needsCheck.filterNot { it.source == plugin.source }
    )
    if (row == null) {
        val err = (load as? LoadState.Failed)?.error
        return if (err is ChallengeNeeded) {
            left.copy(needsCheck = left.needsCheck + plugin)
        } else {
            left.copy(missing = left.missing + plugin)
        }
    }
    val shown = popular.find { it.plugin.source == plugin.source }
    return if (!shown?.novels.isNullOrEmpty()) {
        left
    } else {
        left.copy(popular = popular.filterNot { it == shown } + row)
    }
}
