package io.github.shuretokki.sonnet.browse.search

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import io.github.shuretokki.sonnet.storage.JsonSerializer
import kotlinx.serialization.Serializable

private const val MAX_RECENT_TERMS = 10

@Serializable
internal data class RecentSearches(
    val terms: List<String> = emptyList()
) {
    fun record(term: String): RecentSearches {
        val text = term.trim()
        if (text.isEmpty()) return this
        return RecentSearches(
            (listOf(text) + without(text).terms).take(MAX_RECENT_TERMS)
        )
    }

    fun without(term: String) = RecentSearches(
        terms.filterNot { it.equals(term, ignoreCase = true) }
    )

    fun clear() = RecentSearches()
}

internal val Context.recentSearches: DataStore<RecentSearches>
    by dataStore(
        fileName = "searches.json",
        serializer = RecentSearchesSerializer,
        corruptionHandler = ReplaceFileCorruptionHandler {
            RecentSearchesSerializer.defaultValue
        }
    )

internal object RecentSearchesSerializer : Serializer<RecentSearches> by
JsonSerializer(
    RecentSearches(),
    RecentSearches.serializer(),
    "searches"
)
