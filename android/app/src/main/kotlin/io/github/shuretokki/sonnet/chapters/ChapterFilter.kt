package io.github.shuretokki.sonnet.chapters

import io.github.shuretokki.sonnet.plugin.ChapterLink

internal fun List<ChapterLink>.visibleChapters(
    query: String,
    newestFirst: Boolean
): List<ChapterLink> {
    val term = query.trim()
    val links = if (newestFirst) asReversed() else this
    if (term.isEmpty()) return links
    val num = term.toDoubleOrNull()
    return links.filter {
        it.name.contains(term, ignoreCase = true) ||
            (num != null && it.chapterNumber == num)
    }
}
