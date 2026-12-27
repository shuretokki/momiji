package io.github.shuretokki.sonnet.home

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import io.github.shuretokki.sonnet.library.DAY_MS
import io.github.shuretokki.sonnet.library.NovelKey
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.storage.JsonSerializer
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

    fun keepGenres(now: Long, learned: List<LearnedGenres>) = copy(
        genres = (learned + genres)
            .filter { now - it.atMs in 0..<GENRE_AGE_MS }
            .distinctBy { it.key }.take(MAX_LEARNED_NOVELS)
    )

    fun keepPopular(rows: List<CachedPopular>) = copy(
        popular = (rows + popular).distinctBy { it.source }
    )

    fun hide(novel: HiddenNovel): HomeCache {
        if (hidden.any { it.key == novel.key }) return this
        return copy(
            hidden = (listOf(novel) + hidden)
                .sortedByDescending(HiddenNovel::hiddenAtMs)
        )
    }

    fun restore(novel: HiddenNovel) = copy(hidden = hidden - novel)
}

private const val POPULAR_AGE_MS = DAY_MS / 4

@Serializable
internal data class CachedPopular(
    val source: SourceKey,
    val novels: List<NovelLink>,
    val atMs: Long
) {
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
