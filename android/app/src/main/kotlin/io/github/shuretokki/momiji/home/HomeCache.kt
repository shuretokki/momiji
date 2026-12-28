package io.github.shuretokki.momiji.home

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import io.github.shuretokki.momiji.library.DAY_MS
import io.github.shuretokki.momiji.library.NovelKey
import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.storage.JsonSerializer
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.serialization.Serializable

private const val GENRE_AGE_MS = 30 * DAY_MS
private const val MAX_LEARNED_NOVELS = 500

@Serializable
internal data class HomeCache(
    val popular: List<CachedPopular> = emptyList(),
    val genres: List<LearnedGenres> = emptyList(),
    val hidden: List<HiddenNovel> = emptyList()
) {
    val hiddenKeys get() = hidden.mapTo(mutableSetOf()) { it.key }

    /**
     * Keep a bounded set of recent genre lookups for recommendations.
     *
     * New lookups take priority over stored ones for each novel.
     *
     * @param now Time in Unix milliseconds for checking lookup age.
     * @param learned New lookups, or an empty list to prune old ones.
     * @return Cache copy with up to [MAX_LEARNED_NOVELS] lookups
     *     younger than [GENRE_AGE_MS]. Future timestamps are skipped.
     */
    fun keepGenres(now: Long, learned: List<LearnedGenres>) = copy(
        genres = (learned + genres)
            .filter { now - it.atMs in 0..<GENRE_AGE_MS }
            .distinctBy { it.key }.take(MAX_LEARNED_NOVELS)
    )

    /**
     * Replace stored popular lists for sources that have new replies.
     *
     * @param rows New lists, with at most one used per source.
     * @return Cache copy that also keeps lists from other sources.
     */
    fun keepPopular(rows: List<CachedPopular>) = copy(
        popular = (rows + popular).distinctBy { it.source }
    )

    /**
     * Add a novel to Home's hidden list, newest first.
     *
     * @param novel Entry to add with its display names and hide time.
     * @return Updated cache, or this cache if that key is hidden.
     */
    fun hide(novel: HiddenNovel): HomeCache {
        if (hidden.any { it.key == novel.key }) return this
        return copy(
            hidden = (listOf(novel) + hidden)
                .sortedByDescending(HiddenNovel::hiddenAtMs)
        )
    }

    /**
     * Make a hidden novel eligible for Home suggestions again.
     *
     * @param novel Stored entry to remove. All fields must match.
     * @return Cache copy with that entry removed if present.
     */
    fun restore(novel: HiddenNovel) = copy(hidden = hidden - novel)
}

private const val POPULAR_AGE_MS = DAY_MS / 4

@Serializable
internal data class CachedPopular(
    val source: SourceKey,
    val novels: List<NovelLink>,
    val atMs: Long
) {
    /**
     * Check whether Home can reuse this list without asking its source.
     *
     * @param now Time in Unix milliseconds for checking list age.
     * @return True for a nonnegative age below [POPULAR_AGE_MS].
     */
    fun isFresh(now: Long) = now - atMs in 0..<POPULAR_AGE_MS
}

@Serializable
internal data class LearnedGenres(
    val key: NovelKey,
    val genres: List<String>,
    val atMs: Long
)

@Serializable
internal data class HiddenNovel(
    val key: NovelKey,
    val name: String,
    val sourceName: String,
    val hiddenAtMs: Long
)

internal val DataStore<HomeCache>.homeCacheState
    get() = data.catch { err ->
        if (err !is IOException) throw err
        emit(HomeCache())
    }

internal val Context.homeCache by dataStore(
    fileName = "home.json",
    serializer = HomeCacheSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler { HomeCache() }
)

internal object HomeCacheSerializer : Serializer<HomeCache> by
JsonSerializer(HomeCache(), HomeCache.serializer(), "home")
