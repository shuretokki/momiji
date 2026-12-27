package io.github.shuretokki.sonnet.browse.search

import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.library.NovelShelf

private const val MAX_LIBRARY_MATCHES = 5

/**
 * Find a short list of library titles containing a query.
 *
 * @param query Search text to trim and match without regard to case.
 * @return Matches in shelf order, or an empty list for blank text
 *     or when no title matches.
 */
internal fun NovelShelf.matches(query: String): List<NovelRecord> {
    val term = query.trim()
    if (term.isEmpty()) return emptyList()
    return novels.asSequence()
        .filter { it.name.contains(term, ignoreCase = true) }
        .take(MAX_LIBRARY_MATCHES).toList()
}
