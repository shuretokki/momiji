package io.github.shuretokki.sonnet.home

import androidx.datastore.core.DataStore
import io.github.shuretokki.sonnet.library.NovelKey
import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.plugin.ChallengeNeeded
import io.github.shuretokki.sonnet.plugin.source
import io.github.shuretokki.sonnet.sourceui.LoadState
import io.github.shuretokki.sonnet.sourceui.loadState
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

    suspend fun save(edit: (HomeCache) -> HomeCache) {
        val _ = store?.updateData { edit(it) }
    }

    suspend fun saveCacheIfAvailable(edit: (HomeCache) -> HomeCache) {
        try {
            save(edit)
        } catch (_: IOException) {
            // offers reach Home before this cache write.
        }
    }
}

private const val MAX_GENRE_REQUESTS = 8
private const val MAX_GENRE_REQUESTS_PER_SOURCE = 2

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
