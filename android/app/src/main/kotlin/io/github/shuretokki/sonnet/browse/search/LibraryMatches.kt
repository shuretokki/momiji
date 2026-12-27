package io.github.shuretokki.sonnet.browse.search

import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.library.NovelShelf

private const val MAX_LIBRARY_MATCHES = 5

internal fun NovelShelf.matches(query: String): List<NovelRecord> {
    val term = query.trim()
    if (term.isEmpty()) return emptyList()
    return novels.asSequence()
        .filter { it.name.contains(term, ignoreCase = true) }
        .take(MAX_LIBRARY_MATCHES).toList()
}
