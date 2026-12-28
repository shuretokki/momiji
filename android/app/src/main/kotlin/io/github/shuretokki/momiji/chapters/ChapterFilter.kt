package io.github.shuretokki.momiji.chapters

import io.github.shuretokki.momiji.plugin.ChapterLink

/**
 * Match chapters by name or exact chapter number.
 *
 * Match part of a name without regard to letter case.
 *
 * @param query Search text. A blank query keeps all chapters.
 * @param newestFirst Whether to reverse input order.
 * @return Matching chapters in display order, possibly empty.
 */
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
