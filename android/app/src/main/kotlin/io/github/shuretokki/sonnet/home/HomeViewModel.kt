package io.github.shuretokki.sonnet.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shuretokki.sonnet.content.novelText
import io.github.shuretokki.sonnet.library.NovelKey
import io.github.shuretokki.sonnet.plugin.ChallengeNeeded
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.source
import io.github.shuretokki.sonnet.source.LoadState
import io.github.shuretokki.sonnet.source.loadState
import io.github.shuretokki.sonnet.source.screenScope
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

/**
 * Load popular novels from chosen sources, and new chapter counts.
 *
 * @param plugins Stream of sources selected for Home.
 * @param popular Request for one source's popular list.
 * @param checkNovels Find new chapters and report failed checks.
 * @param scope Scope for work owned by this model.
 * @param feed Shelf, clock, and optional cache for recommendations.
 */
internal class HomeViewModel(
    plugins: Flow<List<InstalledPlugin>>,
    private val popular: suspend (InstalledPlugin) -> List<NovelLink>,
    private val checkNovels: suspend ((NovelKey) -> Unit) -> Unit,
    scope: CoroutineScope = screenScope(),
    private val feed: HomeFeed = HomeFeed()
) : ViewModel(scope) {
    private val mutableOffers = MutableStateFlow(Offers())
    val offers = mutableOffers.asStateFlow()
    private val phase = MutableStateFlow<HomeRefreshState>(
        HomeRefreshState.Idle
    )
    val refreshState = phase.asStateFlow()
    private var again: Job? = null
    private var genreJob: Job? = null
    private val ready = CompletableDeferred<Unit>()
    private val requests = Mutex()
    private var selected = emptyList<InstalledPlugin>()
    private var shown = false
    private var visit = 0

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

    /**
     * Check for chapters and reload stale lists on a return to Home.
     *
     * Initial loading starts when this model is created.
     */
    fun onOpen() {
        if (shown) {
            askAgain(manual = false, chapters = true) { old ->
                val now = feed.now()
                val fresh = old.cache.popular.filter { it.isFresh(now) }
                    .mapTo(mutableSetOf()) { it.source }
                selected.filterNot { it.source in fresh }
            }
        }
        shown = true
    }

    /**
     * Ask selected sites again, and look for new chapters.
     *
     * Ignore this request while another check is active.
     */
    fun refresh() {
        if (phase.value is HomeRefreshState.Checking) return
        askAgain(manual = true, chapters = true) { selected }
    }

    /** Clear a finished result and suppress results from this visit. */
    fun onClose() {
        visit++
        if (phase.value is HomeRefreshState.Finished) {
            phase.value = HomeRefreshState.Idle
        }
    }

    /**
     * Ask only those sources again that failed.
     *
     * Retry popular lists. Sources awaiting a visit are skipped.
     */
    fun retry() = askAgain(manual = false, chapters = false) {
        it.missing
    }

    private suspend fun load(plugins: List<InstalledPlugin>) {
        genreJob?.cancel()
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
        val first = ready.complete(Unit)
        val stale = plugins.filter {
            cached[it.source]?.isFresh(now) != true
        }
        runRefresh(stale, false, first, visit)
    }

    private fun askAgain(
        manual: Boolean,
        chapters: Boolean,
        pick: (Offers) -> List<InstalledPlugin>
    ) {
        if (again?.isActive == true) return
        val id = visit
        again = viewModelScope.launch {
            ready.await()
            requests.withLock {
                runRefresh(pick(offers.value), manual, chapters, id)
            }
        }
    }

    private suspend fun runRefresh(
        plugins: List<InstalledPlugin>,
        manual: Boolean,
        chapters: Boolean,
        visitId: Int
    ) = coroutineScope {
        phase.value = HomeRefreshState.Checking(manual)
        try {
            val prev = feed.shelf.first()
            val sites = prev.refreshSiteCount(
                plugins,
                chapters,
                feed.now()
            )
            val timer = showChecking(phase, sites, manual)
            val check = async {
                val fails = mutableSetOf<SourceKey>()
                if (chapters) checkNovels { fails += it.source }
                fails
            }
            val fails = ask(plugins) + check.await()
            timer?.cancel()
            if (!manual) return@coroutineScope
            val after = feed.shelf.first()
            if (visitId == visit) {
                val added = after.chaptersAddedSince(prev)
                viewModelScope.showResult(phase, added, fails.size)
            }
        } finally {
            if (phase.value is HomeRefreshState.Checking) {
                phase.value = HomeRefreshState.Idle
            }
        }
    }

    private suspend fun ask(
        plugins: List<InstalledPlugin>
    ): Set<SourceKey> {
        val now = feed.now()
        if (plugins.isEmpty()) {
            mutableOffers.update {
                it.copy(cache = it.cache.keepGenres(now, emptyList()))
            }
            return emptySet()
        }
        mutableOffers.update { it.copy(waiting = plugins.size) }
        return try {
            genreJob?.cancel()
            val rows = fetchPopular(plugins)
            publishPopular(rows, now)
            genreJob = viewModelScope.launch {
                val tags = feed.learnGenres(offers.value, rows, now)
                if (tags.isNotEmpty()) {
                    mutableOffers.update {
                        it.copy(cache = it.cache.keepGenres(now, tags))
                    }
                    feed.saveCacheIfAvailable {
                        it.keepGenres(now, tags)
                    }
                }
            }
            plugins.map { it.source }.toSet() -
                rows.map { it.plugin.source }.toSet()
        } finally {
            mutableOffers.update { it.copy(waiting = 0) }
        }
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

/**
 * Pair a Home recommendation with its source and display reason.
 *
 * @property plugin Source that can open this novel.
 * @property link Novel title, path, and cover from this source.
 * @property popularRank Position in this source's popular list, from 1.
 * @property reason Explanation to show when this offer becomes a pick.
 */
internal data class Offer(
    val plugin: InstalledPlugin,
    val link: NovelLink,
    val popularRank: Int = 1,
    val reason: PickReason = PickReason.Popular
) {
    val source get() = plugin.source
    val key get() = NovelKey(source, link.path)
}

/**
 * Group popular links by source for display or reuse from cache.
 *
 * @property plugin Source that returned these links.
 * @property novels Links in source order, empty if a reply had none.
 */
internal data class Popular(
    val plugin: InstalledPlugin,
    val novels: List<NovelLink>
)

internal data class Suggestions(
    val mixed: List<Offer> = emptyList(),
    val rails: List<Popular> = emptyList()
)

/**
 * Hold partial replies and loading status for Home.
 *
 * @property popular Lists available from live replies or earlier loads.
 * @property missing Sources that failed. Their older novels stay.
 * @property waiting Batch size, or zero when popular requests finish.
 * @property needsCheck Sources that ask for a visit before answering.
 * @property cache Stored lists, genre lookups, and hidden novels.
 */
internal data class Offers(
    val popular: List<Popular> = emptyList(),
    val missing: List<InstalledPlugin> = emptyList(),
    val waiting: Int = 0,
    val needsCheck: List<InstalledPlugin> = emptyList(),
    val cache: HomeCache = HomeCache()
)
