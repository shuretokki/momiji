package io.github.shuretokki.sonnet.home

import androidx.datastore.core.DataStore
import io.github.shuretokki.sonnet.library.NovelKey
import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.plugin.ChallengeNeeded
import io.github.shuretokki.sonnet.plugin.source
import io.github.shuretokki.sonnet.source.LoadState
import io.github.shuretokki.sonnet.source.loadState
import java.io.IOException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf

internal class HomeFeed(
    val shelf: Flow<NovelShelf> = flowOf(NovelShelf()),
    val now: () -> Long = System::currentTimeMillis,
    private val store: DataStore<HomeCache>? = null,
    val fetchGenres: suspend (NovelKey) -> List<String> = {
        emptyList()
    }
) {
    val cacheState get() = store?.homeCacheState ?: flowOf(HomeCache())

    /**
     * Save Home data when this feed has a working cache store.
     *
     * A missing store or an I/O error leaves this call silent.
     *
     * @param edit Change to apply to stored data if a store is present.
     */
    suspend fun saveCacheIfAvailable(edit: (HomeCache) -> HomeCache) {
        try {
            val _ = store?.updateData { edit(it) }
        } catch (_: IOException) {
            // offers reach Home before this cache write.
        }
    }
}

private const val MAX_GENRE_REQUESTS = 8
private const val MAX_GENRE_REQUESTS_PER_SOURCE = 2

/**
 * Fetch genres for a limited batch of novels eligible for Home picks.
 *
 * Skip lookups without reading history or for sources awaiting a check.
 * If a source asks for a check, skip further requests to that source.
 *
 * @param offers Cached genres, hidden novels, and sources to skip.
 * @param rows Popular lists to look up, in request priority order.
 * @param now Time in Unix milliseconds to record for each lookup.
 * @return Successful lookups, or an empty list if none succeed or run.
 */
internal suspend fun HomeFeed.learnGenres(
    offers: Offers,
    rows: List<Popular>,
    now: Long
): List<LearnedGenres> = coroutineScope {
    val shelf = shelf.first()
    if (shelf.history.isEmpty()) return@coroutineScope emptyList()
    val skip = offers.cache.hiddenKeys + shelf.novels.map { it.key } +
        offers.cache.genres.map { it.key }
    val gated = offers.needsCheck.map { it.source }.toSet()
    val keys = rows.filter { it.plugin.source !in gated }
        .flatMap { row ->
            row.novels.map { Offer(row.plugin, it).key }.distinct()
                .filterNot { it in skip }
                .take(MAX_GENRE_REQUESTS_PER_SOURCE)
        }.take(MAX_GENRE_REQUESTS)
    keys.groupBy { it.source }.values.map { group ->
        async { learnSource(group, now) }
    }.awaitAll().flatten()
}

private suspend fun HomeFeed.learnSource(
    keys: List<NovelKey>,
    now: Long
): List<LearnedGenres> = buildList {
    for (key in keys) {
        val reply = loadState { fetchGenres(key) }
        if (reply is LoadState.Ready) {
            add(LearnedGenres(key, reply.value, now))
        }
        if (reply is LoadState.Failed &&
            reply.error is ChallengeNeeded
        ) {
            break
        }
    }
}
