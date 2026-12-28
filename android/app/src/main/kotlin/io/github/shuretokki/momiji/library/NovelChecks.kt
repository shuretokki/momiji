package io.github.shuretokki.momiji.library

import io.github.shuretokki.momiji.plugin.SourceNovel
import io.github.shuretokki.momiji.plugin.TitleKind

private const val MAX_CHECKS = 20

/**
 * Check which saved novels are due, most recently read first.
 *
 * Finished or less recently read novels may wait longer between checks.
 *
 * @param now Time in Unix milliseconds for measuring time since checks.
 * @return Up to [MAX_CHECKS] records, or none if checks are off or no
 *     novels are due.
 */
internal fun NovelShelf.due(now: Long): List<NovelRecord> {
    val rate = checks.intervalMs ?: return emptyList()
    return novels.filter { it.saved && it.due(now, rate) }
        .sortedByDescending { it.readAtMs }.take(MAX_CHECKS)
}

private const val RECENT_READ_MS = 14 * DAY_MS
private const val COMPLETED_WAIT_MS = 7 * DAY_MS

private fun NovelRecord.due(now: Long, rate: Long): Boolean {
    val wait = when {
        completed -> COMPLETED_WAIT_MS
        readAtMs != 0L && now - readAtMs <= RECENT_READ_MS -> rate
        else -> DAY_MS
    }
    return now - checkedAtMs !in 0..<maxOf(wait, rate)
}

private const val MAX_GENRES = 12

/**
 * Prepare chapter counts and source labels for a shelf update.
 *
 * @return Details with a distinct chapter count, or a null count for a
 *     list with multiple pages. Genres are empty if no labels arrive.
 */
internal fun SourceNovel.details() = NovelDetails(
    chapters.distinctBy { it.path }.size.takeIf {
        (totalPages ?: 1) <= 1
    },
    genres.orEmpty().split(',').map(String::trim)
        .filter(String::isNotEmpty).distinctBy { it.lowercase() }
        .take(MAX_GENRES),
    isCompletedStatus(status),
    kind
)

/**
 * Recognize common source labels for a finished novel.
 *
 * @param status Source status, or null when omitted.
 * @return True for `completed`, `complete`, or `finished`, ignoring
 *     case and surrounding space. False for any other label or null.
 */
internal fun isCompletedStatus(status: String?): Boolean = when (
    status?.trim()?.lowercase()
) {
    "completed", "complete", "finished" -> true
    else -> false
}

internal data class NovelDetails(
    val chapterCount: Int?,
    val genres: List<String>,
    val completed: Boolean,
    val kind: TitleKind? = null
)
